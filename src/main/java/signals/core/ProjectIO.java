package signals.core;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;
import java.util.concurrent.*;
import javax.swing.SwingUtilities;
import signals.functionterm.AnalyticFunctionTerm1D;
import signals.functionterm.SeparableFunctionTerm2D;
import signals.functionterm.XYFunctionTerm2D;
import signals.io.OutputFile;

import static signals.core.ProjectStream.require;

/** One editable calculation and the distinct signals and calculations it uses, inputs first. */
public final class ProjectIO {
    private static final int MAX_ITEMS = 256;
    private final ProjectStream io;
    private final ProjectGenerators generators;
    private final List<FunctionProducer> nodes = new ArrayList<>();
    private final IdentityHashMap<FunctionProducer, Integer> ids = new IdentityHashMap<>();
    private long pixelsLeft = 4L * ProjectStream.MAX_SAMPLES;
    private int tokensLeft = 8192;

    private ProjectIO(ProjectStream io) {
        this.io = io;
        this.generators = new ProjectGenerators(io);
    }

    /** The caller decides whether to replace an existing file. */
    public static OutputFile output(File file, FunctionProducer selected) {
        return new OutputFile(file, temporary -> {
            CRC32C crc = new CRC32C();
            try (var out = new DataOutputStream(new CheckedOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporary.toPath())), crc))) {
                var project = new ProjectIO(new ProjectStream(null, out, crc));
                project.collect(selected);
                project.transfer();
            } catch (RuntimeException e) {
                throw new IOException("Finish editing the selected signal or operation before saving.", e);
            }
        });
    }

    /** Return a detached graph only once the entire document has passed validation. */
    public static List<FunctionProducer> open(File file) throws IOException {
        require(Files.isRegularFile(file.toPath()), "Choose a project file on disk.");
        require(Files.size(file.toPath()) <= ProjectStream.MAX_BYTES, "The project file is too large.");
        CRC32C crc = new CRC32C();
        try (var in = new DataInputStream(new CheckedInputStream(
                new BufferedInputStream(Files.newInputStream(file.toPath())), crc))) {
            var project = new ProjectIO(new ProjectStream(in, null, crc));
            project.transfer();
            return List.copyOf(project.nodes);
        } catch (EOFException | RuntimeException e) {
            throw new IOException("The project is damaged or incomplete.", e);
        }
    }

    // Constructors use application-wide ID counters, icons and coordinate caches.
    // Keep them on Swing's thread while the worker owns the file and sample arrays.
    static <T> T model(Callable<T> create) throws IOException {
        var task = new FutureTask<>(create);
        if (java.awt.GraphicsEnvironment.isHeadless() || SwingUtilities.isEventDispatchThread()) task.run();
        else SwingUtilities.invokeLater(task);
        try {
            return task.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Opening the project was interrupted.");
        } catch (ExecutionException failed) {
            throw new IOException("Cannot restore the project definition.", failed.getCause());
        }
    }

    private void collect(FunctionProducer item) throws IOException {
        require(item instanceof Function || item instanceof OperatorSystem, "Select a complete signal or calculation.");
        Integer known = ids.get(item);
        if (known != null) {
            require(known >= 0, "A calculation refers back to itself.");
            return;
        }
        require(ids.size() < MAX_ITEMS, "Too many linked calculations in this project.");
        ids.put(item, -1);
        if (item instanceof OperatorSystem system) {
            for (var input : system.getInputList()) collect(input);
        }
        ids.put(item, nodes.size());
        nodes.add(item);
    }

    private void transfer() throws IOException {
        io.header();
        int count = io.count(nodes.size(), MAX_ITEMS);
        require(count > 0, "The project is empty.");
        BitSet used = new BitSet(count);
        for (int i = 0; i < count; i++) {
            FunctionProducer src = io.reading() ? null : nodes.get(i);
            boolean image = io.flag(isImage(src));
            FunctionProducer item = io.flag(src instanceof OperatorSystem)
                    ? calculation((OperatorSystem) src, image, i, used)
                    : signal((Function) src, image);
            if (io.reading()) nodes.add(item);
        }
        require(used.cardinality() == count - 1, "The project contains unlinked signals.");
        io.finish();
    }

    private static boolean isImage(FunctionProducer x) {
        return x instanceof Function2D || x instanceof OperatorSystem2D;
    }

    private Function signal(Function src, boolean image) throws IOException {
        String name = io.text(src == null ? "" : src.getDescriptor());
        boolean polar = io.flag(src instanceof MagPhaseFunction1D || src instanceof MagPhaseFunction2D);
        boolean centered = io.flag(src != null && src.isZeroCentered());
        var type = Constants.FunctionType.valueOf(io.text(src == null ? "" : src.getType().name()));
        String equation = io.flag(src != null && src.hasCustomEquation)
                ? io.text(src == null ? "" : src.customEquation) : null;
        Function result;
        if (image) {
            Function2D f = (Function2D) src;
            int w = io.count(f == null ? 0 : f.getDimensionX(), ProjectStream.MAX_SAMPLES);
            int h = io.count(f == null ? 0 : f.getDimensionY(), ProjectStream.MAX_SAMPLES);
            size(w, h);
            var a = part(f == null ? null : f.getPartA());
            var b = part(f == null ? null : f.getPartB());
            if (type != Constants.FunctionType.NOT_COMPLEX) {
                boolean basis = type == Constants.FunctionType.FOURIER_BASIS;
                for (var p : List.of(a,b)) {
                    require(!polar && p.getTermsList().size() == (basis ? 2 : 1)
                            && p.getTermsList().stream().allMatch(t -> basis ? t instanceof XYFunctionTerm2D
                                    : t instanceof SeparableFunctionTerm2D), "Invalid complex image definition.");
                }
            }
            if (!io.reading()) return src;
            result = model(() -> polar ? new MagPhaseFunction2D(a, b, name, w, h, centered)
                    : new RealImagFunction2D(a, b, name, w, h, centered));
        } else {
            Function1D f = (Function1D) src;
            int length = io.count(f == null ? 0 : f.getDimension(), ProjectStream.MAX_SAMPLES);
            size(length, 1);
            var a = part(f == null ? null : f.getPartA());
            var b = part(f == null ? null : f.getPartB());
            if (type != Constants.FunctionType.NOT_COMPLEX) {
                for (var p : List.of(a,b)) {
                    require(!polar && type == Constants.FunctionType.COMPLEX && p.getTermsList().size() == 1
                            && p.getTermsList().getFirst() instanceof AnalyticFunctionTerm1D,
                            "Invalid complex signal definition.");
                }
            }
            if (!io.reading()) return src;
            result = model(() -> polar ? new MagPhaseFunction1D(a, b, name, length, centered)
                    : new RealImagFunction1D(a, b, name, length, centered));
        }
        result.setType(type);
        result.newState = false;
        if (equation != null) result.setEquation(equation);
        return result;
    }

    private void size(int width, int height) throws IOException {
        long pixels = (long) width * height;
        require(pixels > 0 && pixels <= ProjectStream.MAX_SAMPLES && (pixelsLeft -= pixels) >= 0,
                "Unsupported signal dimensions or total project size.");
    }

    private FunctionPart1D part(FunctionPart1D part) throws IOException {
        var terms = list(part == null ? null : part.getTermsList(), FunctionTerm1D.class, false);
        int[] rule = rule(part == null ? null : part.getCombineTermsRule().getInfix(), terms.size(), null);
        return io.reading() ? new FunctionPart1D(terms, new CombineTermsRule(rule)) : part;
    }

    private FunctionPart2D part(FunctionPart2D part) throws IOException {
        var terms = list(part == null ? null : part.getTermsList(), FunctionTerm2D.class, true);
        int[] rule = rule(part == null ? null : part.getCombineTermsRule().getInfix(), terms.size(), null);
        return io.reading() ? new FunctionPart2D(terms, new CombineTermsRule(rule)) : part;
    }

    private <T extends DataGenerator> ArrayList<T> list(List<T> src, Class<T> type, boolean image)
            throws IOException {
        int n = io.count(src == null ? 0 : src.size(), 1024);
        var items = new ArrayList<T>(n);
        for (int i = 0; i < n; i++) {
            items.add(generators.item(src == null ? null : src.get(i), type, image));
        }
        return items;
    }

    private OperatorSystem calculation(OperatorSystem src, boolean image, int index, BitSet used)
            throws IOException {
        int n = io.count(src == null ? 0 : src.getInputList().size(), 1024);
        require(n > 0 && index > 0, "Add a source before saving the operation.");
        var inputs = new ArrayList<FunctionProducer>(n);
        for (int i = 0; i < n; i++) {
            int id = io.count(src == null ? 0 : ids.get(src.getInputList().get(i)), index - 1);
            used.set(id);
            require(isImage(nodes.get(id)) == image, "The inputs have incompatible dimensions.");
            inputs.add(nodes.get(id));
        }
        var ops = list(src == null ? null : src.getOpList(), Operation.class, image);
        int[] rule = rule(src == null ? null : src.getCombineOpsRule().getInfix(), n, ops);
        if (!io.reading()) return src;
        // Construct without calculating any operands until after checksum verification.
        OperatorSystem result = model(() -> image ? new OperatorSystem2D() : new OperatorSystem1D());
        result.inputList = inputs;
        result.setOpList(ops);
        result.setCombineOpsRule(new CombineOpsRule(rule, ops));
        return result;
    }

    /** Check editor grammar before handing infix data to the stack-based evaluators. */
    private int[] rule(int[] source, int inputs, List<Operation> ops) throws IOException {
        int n = io.count(source == null ? 0 : source.length, 2048);
        require((tokensLeft -= n) >= 0, "This calculation is too long.");
        int[] tokens = io.reading() ? new int[n] : source;
        int left = ops == null ? CombineTermsRule.LEFT_PAREN : CombineOpsRule.LEFT_PAREN;
        int depth = 0, op = 0;
        boolean operand = false;
        String problem = "Complete the expression and check its parentheses.";
        for (int i = 0; i < n; i++) {
            int t = io.count(tokens[i], left + 1);
            if (io.reading()) tokens[i] = t;
            if (t == 1) {
                require(!operand && --inputs >= 0, problem);
                operand = true;
            } else if (t == left) {
                require(!operand, problem);
                depth++;
            } else if (t == left + 1) {
                require(operand && --depth >= 0, problem);
            } else {
                require(t >= 2, problem);
                boolean unary = t >= CombineOpsRule.UNARY_OP_TIER_1;
                if (ops != null) {
                    require(op < ops.size() && (ops.get(op++) instanceof UnaryOperation) == unary, problem);
                }
                if (!unary) {
                    require(operand, problem);
                    operand = false;
                }
            }
        }
        require((operand || (ops == null && n == 0)) && inputs == 0 && depth == 0
                && (ops == null || op == ops.size()), problem);
        return tokens;
    }
}
