import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.*;
import signals.core.*;
import signals.gui.plot.*;

/** Find a peak in a painted spectrum, then inspect a neighbor sharing that pixel. */
public class SpectrumDesktopCheck extends ImageDesktopCheck {
    static final int WIDTH = 1024, HEIGHT = 512, FX = -3, FY = 7;
    static final double SCALE = Math.sqrt(WIDTH * HEIGHT);

    private static Function2D pair() {
        double[] re = new double[WIDTH * HEIGHT], im = new double[re.length];
        for (int i = 0; i < re.length; i++) {
            double x = 2 * Math.PI * (i % WIDTH - WIDTH / 2) / WIDTH;
            double y = 2 * Math.PI * (HEIGHT / 2 - 1 - i / WIDTH) / HEIGHT;
            double phase = FX * x + FY * y + Math.PI / 4;
            re[i] = Math.cos(phase) + .25 * Math.cos(phase + x);
            im[i] = Math.sin(phase) + .25 * Math.sin(phase + x);
        }
        return (Function2D)FunctionFactory.createFunction2D(re, im, true, "nearby tones", WIDTH, HEIGHT);
    }

    private static Point peak(ImageCursorPanel plot) throws Exception {
        JPanel axes = field(field(plot, "graphic"), "imageAxesPanel");
        int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        int px = (int)((WIDTH / 2 + FX + .5) * side / WIDTH);
        int py = (side - side / 2) / 2 + (int)((HEIGHT / 2 - FY - .5) * (side / 2) / HEIGHT);
        var canvas = new BufferedImage(axes.getWidth(), axes.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = canvas.createGraphics();
        try { axes.paint(g); } finally { g.dispose(); }
        for (int row = py - 1; row <= py + 1; row++) {
            for (int col = px - 1; col <= px + 1; col++) {
                if ((canvas.getRGB(col, row) & 0xfefefe) == 0xfefefe) return new Point(col, row);
            }
        }
        throw new AssertionError("missing painted peak on " + side + " px preview");
    }

    private static void exactBin(ImageCursorPanel panel, int x, double value, boolean phase) throws Exception {
        int origin = WIDTH / 2;
        check((int)field(panel, "cursorIndexX") == x + origin, "spectrum x bin");
        check((int)field(panel, "cursorIndexY") == FY + origin, "spectrum y bin");
        double[] raw = field(field(panel, "graphic"), "data");
        check(raw.length == WIDTH * HEIGHT, "full resolution");
        int n = (HEIGHT / 2 - 1 - FY) * WIDTH + x + WIDTH / 2;
        check(Math.abs(raw[n] - value) < 1e-8, "sample " + raw[n] + " expected " + value);
        JLabel label = field(panel, "label");
        check(label.getToolTipText().endsWith("(" + (double)x + ", " + (double)FY + " ): "
            + StringConversions.parameter(phase ? raw[n] / Math.PI : raw[n]) + (phase ? "π" : "")), "readout " + label.getToolTipText());
    }

    private static void clickPixel(JPanel axes, Point pixel) {
        for (int event : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
            axes.dispatchEvent(new MouseEvent(axes, event, System.currentTimeMillis(), 0,
                    pixel.x, pixel.y, 1, false, MouseEvent.BUTTON1));
        }
    }

    private static void exercise() throws Exception {
        Core.get().launchMainGUI();
        Core.getIOOptions().setCurrentDirectory(home.toFile());
        Core.getFrame().setSize(800, 600);
        var source = pair();
        Core.addToMainList(source);
        click("FFT");
        var overview = (Function2DOverviewPanel)Core.getGUI().getContent();
        DisplayCursorPanel[] plots = field(overview, "plots");
        for (var plot : plots) {
            JComponent key = field(field(plot, "graphic"), "key");
            check(key.isShowing() && key.getVisibleRect().height == key.getHeight() && key.getHeight() > 0,
                "visible grayscale key");
        }
        var thumb = (ImageCursorPanel)plots[2];
        peak(thumb);
        thumb.getActionMap().get("expand").actionPerformed(new java.awt.event.ActionEvent(thumb, 0, ""));
        Core.getFrame().validate();
        ImageCursorPanel expanded = field(overview, "largePlotPanel");
        Core.getFrame().setSize(1200, 900);
        Core.getFrame().validate();
        overview.sizeChanged();
        Core.getFrame().validate();
        Point pixel = peak(expanded);
        JPanel axes = field(field(expanded, "graphic"), "imageAxesPanel");
        int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        check(pixel.x == (int)((WIDTH / 2 + FX + 1.5) * side / WIDTH), "two bins share a pixel at " + side);
        JPanel toolbar = field(expanded, "toolBar");
        ((JButton)toolbar.getComponent(0)).doClick(0);
        clickPixel(axes, pixel);
        exactBin(expanded, FX, SCALE, false);
        ((JButton)toolbar.getComponent(2)).doClick(0);
        exactBin(expanded, FX + 1, .25 * SCALE, false);
        click("Squared");
        click("Logarithm");
        click("FFT");
        check(Core.getGUI().getContent() == overview, "same FFT view");
        check(expanded.isSquaredMagnitude() && expanded.isLogMagnitude(), "keep magnitude options");
        exactBin(expanded, FX + 1, Math.log10(WIDTH * HEIGHT / 16.0), false);
        for (int part : new int[]{0, 1, 3}) {
            click("Return to four plots");
            plots[part].getActionMap().get("expand").actionPerformed(new java.awt.event.ActionEvent(plots[part], 0, ""));
            Core.getFrame().validate();
            var view = (ImageCursorPanel)field(overview, "largePlotPanel");
            JPanel actions = field(view, "toolBar");
            ((JButton)actions.getComponent(0)).doClick(0);
            clickPixel(field(field(view, "graphic"), "imageAxesPanel"), pixel);
            exactBin(view, FX, part == 3 ? Math.PI / 4 : SCALE / Math.sqrt(2), part == 3);
        }
        click("Plot");
        check(Core.getGUI().getContent() != overview, "return to the ordinary image");
        System.out.println("PASS four keys, painted FFT peak, click, one-bin step, repeat, all channels and Plot");
    }

    public static void main(String... args) throws Exception {
        runIsolated(SpectrumDesktopCheck::exercise);
    }
}
