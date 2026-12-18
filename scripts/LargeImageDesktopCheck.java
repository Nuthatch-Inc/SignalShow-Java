import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.renderable.ParameterBlock;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;
import signals.core.*;
import signals.operation.AutoCorrelateOp;

/** One 2048 × 1024 desktop workload. Run only with an isolated home and an explicit heap cap. */
public class LargeImageDesktopCheck extends ImageDesktopCheck {
    private static final int WIDTH = 2048, HEIGHT = 1024;
    private static final Runtime vm = Runtime.getRuntime();
    private static final AtomicLong peak = new AtomicLong();

    public static void main(String[] args) throws Exception {
        check(vm.maxMemory() <= 2048L*1024*1024, "Set a bounded heap (-Xmx1536m)");
        runIsolated(() -> {
            Thread.ofPlatform().daemon().start(()->{
                try {
                    while (true) {
                        peak.accumulateAndGet(vm.totalMemory()-vm.freeMemory(), Math::max);
                        Thread.sleep(5);
                    }
                } catch (InterruptedException end) { Thread.currentThread().interrupt(); }
            });
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            exercise();
        });
    }

    static int paintLibrary() {
        Core.getFrame().validate();
        var list = Core.getFunctionList();
        check(list.isShowing() && list.getWidth()>0 && list.getHeight()>0,"library visible");
        var target = new BufferedImage(list.getWidth(),list.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g = target.createGraphics();
        try { list.paint(g); } finally { g.dispose(); }
        return Arrays.hashCode(((DataBufferInt)target.getRaster().getDataBuffer()).getData());
    }

    static void exercise() throws Exception {
        Function source = ImageCorrelationMemory.image(WIDTH,HEIGHT);
        long start = System.nanoTime();
        Core.addToMainList(source);
        var list = Core.getFunctionList();
        var auto = expression(new AutoCorrelateOp(new ParameterBlock()), source);
        int original = paintLibrary();
        long published = System.nanoTime();
        double error = ImageCorrelationMemory.verify(auto.getFunction(),WIDTH,HEIGHT,true);
        for (int i=0; i<3; i++) check(paintLibrary()==original, "repaint "+i);
        long plot = System.nanoTime();
        click("Plot of Result");
        check(auto.getShowState().equals("PLOT"),"plot of result");
        long plotted = System.nanoTime();
        list.setSelectedIndex(0);
        check(list.getSelectedItem()==source,"source still editable");
        list.setSelectedIndex(1);
        check(list.getSelectedItem()==auto && auto.getShowState().equals("PLOT"),"return to result");
        long restored = System.nanoTime();
        double returned = ImageCorrelationMemory.verify(auto.getFunction(),WIDTH,HEIGHT,true);
        System.out.printf("PASS %d x %d initial and restored result, max error %.4g and %.4g%n",
                WIDTH,HEIGHT,error,returned);
        System.out.printf("Editor and first paint %.1f ms, plot %.1f ms, source and return %.1f ms, sampled heap peak %.1f MiB%n",
                (published-start)/1e6,(plotted-plot)/1e6,(restored-plotted)/1e6,peak.get()/1048576.0);
    }
}
