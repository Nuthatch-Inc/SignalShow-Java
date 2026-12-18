package signals.core;

import com.sun.management.ThreadMXBean;
import java.awt.image.renderable.ParameterBlock;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import signals.gui.Colors;
import signals.operation.AutoCorrelateOp;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;

/** Bounded model probe. Compile separately from the application. */
public final class ImageCorrelationMemory {
    private static final int X = 17, Y = 11;
    // Two disjoint, axis-aligned apertures. Cyclic offsets exercise wrapping.
    private static final int[] cx = {-47, 55}, cy = {31, -63};
    private static final double[] re = {1, .25}, im = {.5, -.5};
    private static volatile long peak;
    private static volatile boolean running = true;

    private static int wrap(int x, int period) {
        int d = Math.abs(x) % period;
        return Math.min(d, period - d);
    }

    private static Function image(int w, int h) {
        double[] r = new double[w*h], j = new double[w*h];
        for (int p = 0; p < 2; p++) {
            for (int y = -Y/2; y <= Y/2; y++) for (int x = -X/2; x <= X/2; x++) {
                int k = w * (h - 1 - h/2 - cy[p] - y) + w/2 + cx[p] + x;
                r[k] = re[p];
                j[k] = im[p];
            }
        }
        return FunctionFactory.createFunction2D(r, j, true, "Two apertures", w, h);
    }

    private static OperatorSystem2D system(String mode, Function source) {
        boolean auto = mode.equals("auto");
        Operation op = switch (mode) {
            case "auto" -> new AutoCorrelateOp(new ParameterBlock());
            case "correlate" -> new CorrelateOp(new ParameterBlock());
            case "convolve" -> new ConvolveOp(new ParameterBlock());
            default -> throw new IllegalArgumentException("Expected auto, correlate or convolve");
        };
        int f = CombineOpsRule.FUNCTION, p = op.getPriority();
        var ops = new ArrayList<Operation>(List.of(op));
        var tokens = auto ? new int[]{p, f} : new int[]{f, p, f};
        return new OperatorSystem2D(new CombineOpsRule(tokens, ops),
            new ArrayList<>(auto ? List.of(source) : List.of(source, source)), ops);
    }

    // Direct counts of rectangular overlap predict every complex output.
    private static double verify(Function out, int w, int h, boolean correlate) {
        int sign = correlate ? -1 : 1;
        double[] r = out.getReal(), j = out.getImaginary();
        double error = 0;
        for (int k = 0; k < r.length; k++) {
            int x = k % w - w/2, y = h - 1 - k/w - h/2;
            double a = 0, b = 0;
            for (int p = 0; p < 2; p++) for (int q = 0; q < 2; q++) {
                int nx = Math.max(0, X - wrap(x - cx[p] - sign*cx[q], w));
                int ny = Math.max(0, Y - wrap(y - cy[p] - sign*cy[q], h));
                a += nx * ny * (re[p]*re[q] - sign*im[p]*im[q]);
                b += nx * ny * (im[p]*re[q] + sign*re[p]*im[q]);
            }
            error = Math.max(error, Math.max(Math.abs(r[k] - a), Math.abs(j[k] - b)));
        }
        if (r.length != w*h || j.length != w*h || !(error < 1e-9)) throw new AssertionError(error);
        return error;
    }

    public static void main(String[] args) throws InterruptedException {
        String mode = args[0];
        int w = Integer.parseInt(args[1]), h = Integer.parseInt(args[2]);
        if (w < 256 || h < 256 || w > 2048 || h > 1024) throw new IllegalArgumentException("Probe size");
        var bean = ManagementFactory.getMemoryMXBean();
        var threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        var sampler = Thread.ofPlatform().daemon(true).start(() -> {
            while (running) {
                peak = Math.max(peak, bean.getHeapMemoryUsage().getUsed());
                java.util.concurrent.locks.LockSupport.parkNanos(2_000_000);
            }
        });
        Core c = Core.get();
        c.functionCreationOptions = new FunctionCreationOptions();
        c.displayOptions = new DisplayOptions();
        c.colors = new Colors();
        Function input = image(w, h);
        int r = Arrays.hashCode(input.getReal()), j = Arrays.hashCode(input.getImaginary());
        var graph = system(mode, input);
        System.out.printf("mode=%s grid=%dx%d cap=%d start=%d%n", mode, w, h,
            Runtime.getRuntime().maxMemory(), bean.getHeapMemoryUsage().getUsed());
        // A larger image gets just one cold evaluation, limiting temporary arrays.
        boolean single = w * h > 1024 * 1024;
        for (int n = single ? 0 : -2; n < (single ? 1 : 5); n++) {
            graph.freeMemory();
            long bytes = threads.getCurrentThreadAllocatedBytes(), start = System.nanoTime();
            Function value = graph.getFunction();
            value.getReal();
            value.getImaginary();
            long elapsed = System.nanoTime() - start;
            bytes = threads.getCurrentThreadAllocatedBytes() - bytes;
            if (graph.getFunction() != value) throw new AssertionError("Cache miss");
            if (n >= 0) System.out.printf("run=%d ms=%.4f bytes=%d%n", n, elapsed*1e-6, bytes);
        }
        Function value = graph.getFunction();
        double error = verify(value, w, h, !mode.equals("convolve"));
        if (r != Arrays.hashCode(input.getReal()) || j != Arrays.hashCode(input.getImaginary()))
            throw new AssertionError("Input changed");
        running = false;
        sampler.join();
        System.out.printf("error=%g peak=%d end=%d%n", error, peak, bean.getHeapMemoryUsage().getUsed());
    }
}
