import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import javax.swing.*;
import signals.core.*;
import signals.gui.plot.*;

/** Edit a centered image profile, export it, then inspect a reopened project. */
public class ProfileDesktopCheck extends ImageDesktopCheck {
    static final int WIDTH = 128, HEIGHT = 64;

    private static void verify(Function1D cut) {
        check(cut.isZeroCentered() && cut.getReal().length == HEIGHT, "vertical sample axis");
        check(cut.getCompactDescriptor().endsWith(" [x = 1y-2]"), "vertical cut label");
        for (int i = 0; i < HEIGHT; i++) {
            int y = i - HEIGHT / 2;
            int x = y - 2;
            near(cut.getReal()[i], 1000 * y + x, "cut real " + y);
            near(cut.getImaginary()[i], 2 * x - 3 * y + 7, "cut imaginary " + y);
        }
    }

    private static void exercise() throws Exception {
        Core.get().launchMainGUI();
        Core.getIOOptions().setCurrentDirectory(home.toFile());
        double[] a = new double[WIDTH * HEIGHT], b = new double[a.length];
        for (int n = 0; n < a.length; n++) {
            int x = n % WIDTH - WIDTH / 2, y = HEIGHT / 2 - 1 - n / WIDTH;
            a[n] = 1000 * y + x;
            b[n] = 2 * x - 3 * y + 7;
        }
        Core.getFrame().setSize(800, 600);
        Core.addToMainList(FunctionFactory.createFunction2D(a, b, true, "tilted planes", WIDTH, HEIGHT));
        click("Plot");
        click("Profiles");
        var profile = (ProfilePlot)Core.getGUI().getContent();
        Object graphic = field(profile, "graphic");
        PlotCursorPanel graph = field(profile, "plotPanel");
        click(" y = ");
        WaveDesktopCheck.enter("y intercept", "32");
        check(field(graphic, "line") == null, "no guide outside the grid");
        var curves = graph.getGraphic().getDataSequences();
        check(curves.size() == 1 && curves.getFirst().getYData().length == WIDTH, "one complete curve");
        for (double y : curves.getFirst().getYData()) near(y, 0, "zero outside");
        WaveDesktopCheck.enter("y intercept", "3");
        for (int width : new int[]{800, 1140, 800}) {
            Core.getFrame().setSize(width, width * 3 / 4);
            Core.getFrame().validate();
            profile.sizeChanged();
            var export = require("Export as 1D");
            check(export.getVisibleRect().equals(new java.awt.Rectangle(export.getSize())), "visible export");
            check(export.getText().equals(export.getAccessibleContext().getAccessibleName()), "named export");
            Line2D line = field(graphic, "line");
            JPanel axes = field(graphic, "imageAxesPanel");
            JComponent key = field(graphic, "key");
            check(key.isShowing() && key.getVisibleRect().equals(new java.awt.Rectangle(key.getSize())),
                "grayscale key at " + width);
            int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
            var painted = new BufferedImage(axes.getWidth(), axes.getHeight(), BufferedImage.TYPE_INT_RGB);
            var g = painted.createGraphics();
            try { axes.paint(g); } finally { g.dispose(); }
            var samples = graph.getGraphic().getDataSequences().getFirst().getYData();
            for (int i = 0; i < WIDTH; i++) {
                double px = (i + .5) * side / WIDTH - .5;
                double py = (HEIGHT / 2 - 3.5) * side / WIDTH + side * .25 - .5;
                check(line.ptSegDist(px, py) <= 1, "scaled row " + width + " sample " + i);
                int ink = painted.getRGB((int)Math.round(px), (int)Math.round(py)) & 0xffffff;
                check(ink == 0x00bbff, "painted guide " + width + " sample " + i + " color " + ink);
                near(samples[i], 3000 + i - WIDTH / 2, "recovered row");
            }
        }
        click("Magnitude");
        control(graph, "Squared").doClick(0);
        WaveDesktopCheck.enter("y intercept", "2");
        click("Magnitude");
        check(graph.isSquaredMagnitude() && control(graph, "Squared").isSelected(), "keep square");
        click(" x = ");
        WaveDesktopCheck.enter("x change per y sample", "1");
        WaveDesktopCheck.enter("x intercept", "-2");
        click("Export as 1D");
        var list = Core.getFunctionList();
        var cut = (Function1D)list.getSelectedItem();
        verify(cut);
        choose(true, "slice", -1);
        choose(false, "slice.ssproj", -1);
        var reopened = (Function1D)list.getSelectedItem();
        check(reopened != cut, "new project");
        verify(reopened);
        System.out.println("PASS profile outside, recovery, guide on resize, squared view, complex cut and reopen");
    }

    public static void main(String... args) throws Exception {
        runIsolated(ProfileDesktopCheck::exercise);
    }
}
