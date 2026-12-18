package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import signals.functionterm.*;
import signals.operation.*;

class ProjectIOTest extends MathAuditSupport {
    @TempDir Path dir;

    private List<FunctionProducer> reopen(FunctionProducer root) throws IOException {
        File file = dir.resolve("lesson.ssproj").toFile();
        ProjectIO.output(file, root).save();
        return ProjectIO.open(file);
    }

    private static OperatorSystem system(boolean image, int[] tokens, List<FunctionProducer> inputs, Operation... op) {
        var ops = new ArrayList<>(List.of(op));
        var rule = new CombineOpsRule(tokens, ops);
        return image ? new OperatorSystem2D(rule, new ArrayList<>(inputs), ops)
                : new OperatorSystem1D(rule, new ArrayList<>(inputs), ops);
    }

    @Test void editOneSharedSourceAfterReopeningANestedCalculation() throws Exception {
        var source = image(new double[]{0,2,3,1,4,5}, new double[]{-1,0,1,-2,0,2}, 3, 2, false);
        source.setDescriptor("Δ • première");
        var real = system(true, new int[]{6,1}, List.of(source), new RealOp(null));
        var threshold = new ThresholdOp(null);
        threshold.setValue(0, 7);
        threshold.setValue(2, 2.5);
        var root = system(true, new int[]{6,8,1,2,1,9}, List.of(real, source), threshold, new PlusOp(null));
        var graph = reopen(root);
        assertEquals(3, graph.size());
        Function2D f = (Function2D)graph.getFirst();
        assertNotSame(source, f);
        assertEquals(source.getDescriptor(), f.getDescriptor());
        assertFalse(f.newState);
        OperatorSystem calc = (OperatorSystem)graph.getLast();
        assertSame(f, calc.getInputList().get(1));
        assertSame(f, ((OperatorSystem)calc.getInputList().getFirst()).getInputList().getFirst());
        assertImage(calc.getFunction(), new double[]{0,7,7,0,7,7}, new double[6], 3,2,false);
        var data = (DataFunctionTerm2D)f.getPartA().getTermsList().getFirst();
        data.getOriginalData()[0] = 8;
        f.freeMemory();
        f.modifyID();
        assertArrayEquals(new double[]{7,7,7,0,7,7}, calc.getFunction().getReal());
        assertEquals(0, source.getReal()[0]);
        var again = reopen(calc);
        assertArrayEquals(new double[]{7,7,7,0,7,7}, again.getLast().getFunction().getReal());
    }

    @Test void onlyTheRootOpensWhenAppendingToANonemptyLibrary() throws Exception {
        var existing = image(new double[16], new double[16],4,4,true);
        var input = image(new double[16], new double[16],4,4,true);
        var calc = system(true, new int[]{6,1}, List.of(input), new RealOp(null));
        var graph = reopen(calc);
        var before = Core.getBorders();
        try {
            Core.get().borders = new signals.gui.Borders();
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                var selections = new ArrayList<Integer>();
                var list = new signals.gui.VerticalThumbnailList() {
                    @Override public void select(int index) { selections.add(index); }
                };
                list.addItem(existing);
                list.addProject(graph);
                assertSame(existing, list.getItemAt(0));
                assertSame(graph.getFirst(), list.getItemAt(1));
                assertSame(graph.getLast(), list.getSelectedItem());
                assertEquals(List.of(0, 2), selections);
            });
        } finally {
            Core.get().borders = before;
        }
    }

    @Test void importedSamplesAndModeSurviveWithoutTheOriginalFile() throws Exception {
        var f = (Function1D)FunctionFactory.createFunction1D(new double[]{-3,4,1,2},
                new double[]{2,-7,-1,0}, true, "experiment");
        f.setEquation("f(x)");
        var data = (DataFunctionTerm1D)f.getPartA().getTermsList().getFirst();
        data.setMode(Constants.SCALE_AND_PAD_MODE);
        data.setDescriptor("red trace");
        Function1D g = (Function1D)reopen(f).getFirst();
        assertTrue(g.isZeroCentered());
        assertEquals("f(x)", g.customEquation);
        var copy = (DataFunctionTerm1D)g.getPartA().getTermsList().getFirst();
        assertEquals(Constants.SCALE_AND_PAD_MODE, copy.getMode());
        assertEquals("red trace", copy.getDescriptor());
        assertArrayEquals(f.getReal(), g.getReal());
        assertArrayEquals(f.getImaginary(), g.getImaginary());
        assertNotSame(data.getOriginalData(), copy.getOriginalData());
    }

    @Test void liveSeparableChildrenAndMagnitudePhaseAreKept() throws Exception {
        var first = (FunctionTerm1D)new GaussianFunctionTerm1D(null).getDefaultInstance();
        var live = (FunctionTerm1D)new ConstantFunctionTerm1D(null).getDefaultInstance();
        live.setParameter(3.0, 0);
        var block = new ParameterBlock().addSource(first).addSource(live);
        var xy = new XYFunctionTerm2D(block);
        xy.setFunctionTerm1DA(live);
        var radial = new PolarFunctionTerm2D(block);
        var a = new FunctionPart2D(new ArrayList<>(List.of(xy)), CombineTermsRule.getDefaultRule());
        var b = new FunctionPart2D(new ArrayList<>(List.of(radial)), CombineTermsRule.getDefaultRule());
        var f = new MagPhaseFunction2D(a, b, "polar", 16, 8, true);
        var g = assertInstanceOf(MagPhaseFunction2D.class, reopen(f).getFirst());
        var copy = (XYFunctionTerm2D)g.getPartA().getTermsList().getFirst();
        var polar = (PolarFunctionTerm2D)g.getPartB().getTermsList().getFirst();
        assertSame(copy.getFunctionTerm1DA(), copy.getFunctionTerm1DB());
        assertSame(copy.getFunctionTerm1DA(), polar.getFunctionTerm1DB());
        assertArrayEquals(f.getReal(), g.getReal());
        assertArrayEquals(f.getImaginary(), g.getImaginary());
    }

    static Stream<Class<? extends DataGenerator>> generators() {
        var m = new DataGeneratorCollections();
        return Stream.of(m.getFunctionTerm1DList(), m.getAnalytic2DList(), m.getImage2DList(), m.getNoise2DList(),
                m.getUnary1DList(), m.getBinary1DList(), m.getUnary2DList(), m.getBinary2DList(),
                List.<Class<? extends DataGenerator>>of(SineChirpFunctionTerm1D.class))
                .flatMap(List::stream).distinct().filter(c -> c != DataFunctionTerm1D.class && c != DataFunctionTerm2D.class);
    }

    @ParameterizedTest @MethodSource("generators")
    void roundTripMenuDefinitions(Class<? extends DataGenerator> type) throws Exception {
        var item = type.getConstructor(ParameterBlock.class).newInstance((Object)null).getDefaultInstance();
        if (item instanceof FunctionTerm1D term) {
            var f = FunctionFactory.createFunction1D(term, 32, true, "one");
            var g = (Function1D)reopen(f).getFirst();
            assertEquals(type, g.getPartA().getTermsList().getFirst().getClass());
            assertArrayEquals(f.getReal(), g.getReal());
        } else if (item instanceof FunctionTerm2D term) {
            var a = new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
            var f = new RealImagFunction2D(a, a, "two", 16, 16, true);
            if (term instanceof ImageFunctionTerm2D pic) pic.setMode(Constants.SCALE_AND_PAD_MODE);
            if (term instanceof NoiseFunctionTerm2D noise) noise.getFunctionTerm1D().setSeed(123);
            var g = (Function2D)reopen(f).getFirst();
            var restored = g.getPartA().getTermsList().getFirst();
            assertSame(restored, g.getPartB().getTermsList().getFirst());
            assertEquals(type, restored.getClass());
            assertArrayEquals(f.getReal(), g.getReal());
        } else {
            var op = (Operation)item;
            var menu = new DataGeneratorCollections();
            boolean two = !(menu.getUnary1DList().contains(type) || menu.getBinary1DList().contains(type));
            Function input = two ? image(new double[16], new double[16],4,4,true)
                    : FunctionFactory.createFunction1D(new double[8], new double[8], true, "trace");
            if (op instanceof ParametricOperation params) {
                for (int i = 0; i < params.getNumParams(); i++) params.setValue(i, 3 + i);
            }
            if (op instanceof Directional2DOperation d) d.setXDirection(!d.isXDirection());
            if (op instanceof NormalizationOperation norm) norm.setNormalization(2);
            if (op instanceof InterpolationUser interp) interp.setInterpolation(0);
            if (op instanceof BooleanOperation b) b.setSelected(!b.isSelected());
            var root = op instanceof UnaryOperation ? system(two, new int[]{op.getPriority(),1}, List.of(input), op)
                    : system(two, new int[]{1,op.getPriority(),1}, List.of(input,input), op);
            var restored = (OperatorSystem)reopen(root).getLast();
            var copy = restored.getOpList().getFirst();
            assertEquals(type, copy.getClass());
            for (var field : type.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || !field.getType().isPrimitive()) continue;
                field.setAccessible(true);
                assertEquals(field.get(op), field.get(copy), field.toString());
            }
        }
    }

    @Test void invalidWindowGeometryCannotReplaceAGoodProject() throws Exception {
        var path = dir.resolve("lesson.ssproj");
        reopen(image(new double[16], new double[16],4,4,true));
        var original = Files.readAllBytes(path);
        for (var template : List.of(new HanningWindowFunctionTerm1D(null),
                new BesselFunctionTerm1D(null),new SignedBesselFunctionTerm1D(null))) {
            var term = (AnalyticFunctionTerm1D)template.getDefaultInstance();
            var source = FunctionFactory.createFunction1D(term,32,true,"shape");
            if (term instanceof BesselFunctionTerm1D bessel) {
                bessel.getParamBlock().set(100001,3);
                assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(),source).save());
                assertArrayEquals(original, Files.readAllBytes(path));
                bessel.setOrder(2);
            }
            term.setWidth(0);
            assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(),source).save());
            assertArrayEquals(original, Files.readAllBytes(path));
        }
    }

    @Test void corruptTruncatedAndAppendedDataNeverOpen() throws Exception {
        Path path = dir.resolve("lesson.ssproj");
        reopen(image(new double[16], new double[16],4,4,true));
        byte[] bytes = Files.readAllBytes(path);
        for (int n : new int[]{0,7,10,bytes.length/2,bytes.length-1,bytes.length+1}) {
            Files.write(path, Arrays.copyOf(bytes, n));
            assertThrows(IOException.class, () -> ProjectIO.open(path.toFile()));
        }
        for (int offset : new int[]{0,7,8,16,bytes.length-20,bytes.length-1}) {
            byte[] corrupt = bytes.clone();
            corrupt[offset] ^= 0x40;
            Files.write(path, corrupt);
            assertThrows(IOException.class, () -> ProjectIO.open(path.toFile()));
        }
    }

    @Test void onlyEditorModesCanReplaceAnExistingProject() throws Exception {
        var valid = image(new double[4], new double[4], 2, 2, true);
        reopen(valid);
        Path path = dir.resolve("lesson.ssproj");
        byte[] good = Files.readAllBytes(path);
        var picture = (DataFunctionTerm2D)valid.getPartA().getTermsList().getFirst();
        var f = (Function1D)FunctionFactory.createFunction1D(new double[4], new double[4], true, "data");
        var trace = (DataFunctionTerm1D)f.getPartA().getTermsList().getFirst();
        for (int mode : new int[]{Constants.SCALE_AND_MIRROR_MODE, Constants.SCALE_AND_WRAP_MODE}) {
            trace.setMode(mode);
            picture.setMode(mode);
            assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(), f).save());
            assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(), valid).save());
            assertArrayEquals(good, Files.readAllBytes(path));
        }
    }

    @Test void aCycleOrIncompleteOperationCannotReplaceTheLastGoodSave() throws Exception {
        Path path = dir.resolve("lesson.ssproj");
        var source = image(new double[16], new double[16], 4, 4, true);
        reopen(source);
        byte[] good = Files.readAllBytes(path);
        var calc = new OperatorSystem2D();
        assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(), calc).save());
        calc.getInputList().add(calc);
        assertThrows(IOException.class, () -> ProjectIO.output(path.toFile(), calc).save());
        assertArrayEquals(good, Files.readAllBytes(path));
    }

    static Stream<Arguments> operations() {
        var menu = new DataGeneratorCollections();
        return Stream.of(false, true).flatMap(image -> Stream.concat(
                (image ? menu.getUnary2DList() : menu.getUnary1DList()).stream(),
                (image ? menu.getBinary2DList() : menu.getBinary1DList()).stream())
                .map(type -> Arguments.of(type, image)));
    }

    private static Function wave(int w, int h, boolean centered, double phase) {
        double[] real = new double[w*h], imaginary = new double[w*h];
        for (int i = 0; i < w*h; i++) {
            real[i] = 1.25 + Math.cos(i*.031 + phase);
            imaginary[i] = .55 * Math.sin(i*.17 + phase);
        }
        return h == 1 ? FunctionFactory.createFunction1D(real, imaginary, centered, "signal")
                : image(real, imaginary, w, h, centered);
    }

    @ParameterizedTest(name = "{0} image={1}") @MethodSource("operations")
    void everyRegisteredOperationCanRecomputeAfterOpening(Class<? extends DataGenerator> type, boolean image)
            throws Exception {
        for (int width : new int[]{64, 95}) {
            int height = image ? (width == 64 ? 32 : 63) : 1;
            for (boolean centered : new boolean[]{false, true}) {
                var op = (Operation) type.getConstructor(ParameterBlock.class)
                        .newInstance((Object) null).getDefaultInstance();
                if (op instanceof HologramEncoderOp h) h.setRandomPhase(false);
                if (op instanceof PhaseDetourHologramOp h) h.setRandomPhase(false);
                var a = wave(width, height, centered, .2);
                var calc = op instanceof BinaryOperation
                        ? system(image, new int[]{1, op.getPriority(), 1},
                                List.of(a, wave(width, height, centered, .7)), op)
                        : system(image, new int[]{op.getPriority(), 1}, List.of(a), op);
                var expected = calc.getFunction();
                var actual = reopen(calc).getLast().getFunction();
                assertNotNull(expected);
                assertNotNull(actual);
                assertEquals(expected.isZeroCentered(), actual.isZeroCentered());
                assertArrayEquals(expected.getReal(), actual.getReal());
                assertArrayEquals(expected.getImaginary(), actual.getImaginary());
                assertEquals(expected.getCompactDescriptor(), actual.getCompactDescriptor());
            }
        }
    }
}
