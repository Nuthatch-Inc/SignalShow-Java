import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import signals.core.*;
import signals.functionterm.DataFunctionTerm2D;
import signals.gui.plot.Function2DOverviewPanel;
import signals.operation.ConvolveOp;
import signals.operation.FourierTransformOp;

/** Follow one grating through the toolbar, the linked system and a project round trip. */
public class RectangularDesktopCheck extends ImageDesktopCheck {
    private static final int WIDTH = 320, HEIGHT = 192, DX = 7, DY = -4, FX = 3, FY = -5;

    private static int index(int x, int y) {
        return (HEIGHT / 2 - 1 - y) * WIDTH + WIDTH / 2 + x;
    }

    private static double phase(int x, int y) {
        return 2 * Math.PI * ((double) FX * x / WIDTH + (double) FY * y / HEIGHT);
    }

    private static Function2D view(String action) throws Exception {
        click(action + " of Result");
        var overview = (Function2DOverviewPanel) Core.getGUI().getContent();
        Function2D displayed = field(overview, "function");
        check(displayed.isZeroCentered() && displayed.getDimensionX() == WIDTH &&
                displayed.getDimensionY() == HEIGHT, action + " grid");
        return displayed;
    }

    private static void verify(String action, double weight, boolean spectrum) throws Exception {
        var displayed = view(action);
        var real = displayed.getReal();
        var imag = displayed.getImaginary();
        for (int y = -HEIGHT / 2; y < HEIGHT / 2; y++) for (int x = -WIDTH / 2; x < WIDTH / 2; x++) {
            double angle = spectrum ? phase(-DX, -DY) : phase(x - DX, y - DY);
            double scale = spectrum ? (x == FX && y == FY ? Math.sqrt(WIDTH * HEIGHT) : 0) : 1;
            double re = scale * (weight * Math.cos(angle) + .75 * Math.sin(angle));
            double im = scale * (weight * Math.sin(angle) - .75 * Math.cos(angle));
            int k = index(x, y);
            if (!(Math.hypot(real[k] - re, imag[k] - im) < 1e-9)) {
                throw new AssertionError(action + " (" + x + ", " + y + ") " + real[k] + " + " + imag[k] + "i");
            }
        }
    }

    private static void exercise() throws Exception {
        Core.get().launchMainGUI();
        Core.getIOOptions().setCurrentDirectory(home.toFile());
        Core.getFrame().setSize(800, 600);
        int n = WIDTH * HEIGHT, f = CombineOpsRule.FUNCTION;
        double[] a = new double[n], b = new double[n], u = new double[n], v = new double[n];
        for (int k = 0; k < n; k++) {
            double angle = phase(k % WIDTH - WIDTH / 2, HEIGHT / 2 - 1 - k / WIDTH);
            a[k] = Math.cos(angle);
            b[k] = Math.sin(angle);
        }
        u[index(DX, DY)] = .5;
        v[index(DX, DY)] = -.75;
        var grating = FunctionFactory.createFunction2D(a, b, true, "grating", WIDTH, HEIGHT);
        var impulse = FunctionFactory.createFunction2D(u, v, true, "impulse", WIDTH, HEIGHT);
        Core.addToMainList(grating);
        Core.addToMainList(impulse);
        var convolution = new ConvolveOp(new ParameterBlock());
        var ops = new ArrayList<Operation>(List.of(convolution));
        var shift = new OperatorSystem2D(new CombineOpsRule(new int[]{f, convolution.getPriority(), f}, ops),
                new ArrayList<>(List.of(grating, impulse)), ops);
        Core.addToMainList(shift);
        verify("Plot", .5, false);
        verify("FFT", .5, true);
        var fft = new FourierTransformOp(new ParameterBlock());
        var transforms = new ArrayList<Operation>(List.of(fft));
        var linked = new OperatorSystem2D(new CombineOpsRule(new int[]{fft.getPriority(), f}, transforms),
                new ArrayList<>(List.of(shift)), transforms);
        Core.addToMainList(linked);
        verify("Plot", .5, true);
        choose(true, "rectangular", -1);
        choose(false, "rectangular.ssproj", -1);
        var list = Core.getFunctionList();
        var restored = (OperatorSystem2D) list.getSelectedItem();
        check(restored != linked && list.getListSize() == 8, "reopened linked graph");
        verify("Plot", .5, true);
        var system = (OperatorSystem2D) restored.getInputList().getFirst();
        var input = (Function2D) system.getInputList().getLast();
        check(input != impulse && input == list.getItemAt(5), "reopened input");
        list.setSelectedIndex(5);
        ((DataFunctionTerm2D) input.getPartA().getTermsList().getFirst()).getOriginalData()[index(DX, DY)] = -1;
        input.freeMemory();
        input.modifyID();
        list.setSelectedIndex(7);
        verify("Plot", -1, true);
        list.setSelectedIndex(3);
        verify("Plot", .5, true);
        System.out.println("PASS 320 × 192, Convolve, toolbar and linked FFT, save, reopen, update and original");
    }

    public static void main(String... args) throws Exception {
        runIsolated(RectangularDesktopCheck::exercise);
    }
}
