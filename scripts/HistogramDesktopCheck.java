import java.util.Random;
import javax.swing.*;
import signals.core.*;
import signals.gui.plot.HistogramCursorPanel;
import signals.operation.Histogram;

/** Read both channels of a histogram in a compact window, before and after rebinning. */
public class HistogramDesktopCheck extends WaveDesktopCheck {
    private static void expect(String name, double value) {
        var frame = Core.getFrame();
        String full = name + " " + StringConversions.parameter(value);
        var label = visible(frame, JLabel.class, c -> full.equals(c.getAccessibleContext().getAccessibleName()));
        check(label != null && full.equals(label.getToolTipText()), "missing " + full);
        var content = frame.getContentPane();
        var bounds = SwingUtilities.convertRectangle(label.getParent(), label.getBounds(), content);
        check(bounds.x >= 0 && bounds.y >= 0 && bounds.getMaxX() <= content.getWidth()
                && bounds.getMaxY() <= content.getHeight() && bounds.width >= label.getPreferredSize().width
                && bounds.height >= label.getPreferredSize().height, "clipped " + full + " " + bounds);
    }

    private static void inspect(int n) throws Exception {
        double[] r = new double[n], i = new double[n];
        var random = new Random(42);
        for (int k = 0; k < n; k++) {
            r[k] = n <= 32 ? (k % 2 == 0 ? 1 : 3) : random.nextGaussian() * 1e-7;
            i[k] = n <= 32 ? (k % 2 == 0 ? -2 : 2) : random.nextGaussian() * 1e9;
        }
        var input = n > 32 ? FunctionFactory.createFunction2D(r, i, true, "Gaussian", 512, n / 512)
                : FunctionFactory.createFunction1D(r, i, true, "Levels");
        Core.addToMainList(input);
        click("Histogram");
        var frame = Core.getFrame();
        frame.validate();
        var panel = visible(frame, HistogramCursorPanel.class, c -> true);
        check(panel != null, "histogram missing");
        var real = Histogram.statistics(r);
        var imaginary = Histogram.statistics(i);
        for (int bins : new int[]{30, 10}) {
            if (bins == 10) {
                panel.cursorActionCode();
                panel.setCursorLocation(r[0]);
                enter("Number of Bins", "10");
                frame.validate();
                panel.moveRight();
                panel.moveLeft();
            }
            var channels = panel.getGraphic().getDataSequences();
            check(channels.size() == 2, "expected two histograms");
            for (var channel : channels) {
                double[] counts = channel.getYData();
                check(counts.length == bins && java.util.Arrays.stream(counts).sum() == n, "wrong bin counts");
            }
            expect("Real mean", n == 32 ? 2 : real.mean());
            expect("Real population standard deviation", n == 32 ? 1 : real.deviation());
            expect("Imaginary mean", n == 32 ? 0 : imaginary.mean());
            expect("Imaginary population standard deviation", n == 32 ? 2 : imaginary.deviation());
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getFrame().setSize(800, 600);
            for (int n : new int[]{32, 512 * 256, 1}) inspect(n);
        });
    }
}
