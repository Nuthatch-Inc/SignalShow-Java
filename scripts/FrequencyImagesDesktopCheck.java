import java.awt.*;
import javax.swing.*;
import signals.core.*;
import signals.demo.*;
import signals.gui.ParameterEditor;
import signals.gui.VerticalThumbnailList;
import signals.gui.plot.ImageDisplayPanel;

/** Exercise the frequency dialogs with only generated samples and this process's windows. */
public class FrequencyImagesDesktopCheck extends ConvolutionDesktopCheck {
    private static <T extends JPanel> T open(String name, Class<T> view, Function input) {
        Throwable[] problem = {null};
        long deadline = System.nanoTime() + 4_000_000_000L;
        var timer = new Timer(30, event -> {
            for (var w : Window.getWindows()) if (w instanceof DemoSetup dialog && dialog.isShowing()) {
                ((Timer)event.getSource()).stop();
                try {
                    pick(visible(dialog, VerticalThumbnailList.class, c -> true), input);
                    button(dialog, "OK").doClick(0);
                } catch (Throwable failed) {
                    problem[0] = failed;
                    dialog.dispose();
                }
                return;
            }
            if (System.nanoTime() > deadline) {
                ((Timer)event.getSource()).stop();
                problem[0] = new AssertionError("No input dialog for " + name);
                for (var w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) d.dispose();
            }
        });
        timer.start();
        try { action(name).doClick(0); }
        finally { timer.stop(); }
        if (problem[0] != null) throw new AssertionError(problem[0]);
        Core.getFrame().validate();
        T panel = visible(Core.getFrame(), view, c -> true);
        check(panel != null, "Missing " + name);
        return panel;
    }

    private static void checkVisible(Component child) {
        if (!child.isShowing()) return;
        if (child instanceof JComponent c && (c instanceof JRadioButton || c instanceof JCheckBox ||
                c instanceof JLabel || c instanceof ParameterEditor || c instanceof ImageDisplayPanel ||
                c instanceof signals.gui.plot.Function1DTabPanel || c instanceof ImageDisplayPanel.ImageAxesPanel)) {
            var visible = c.getVisibleRect();
            String what = c.getClass().getSimpleName() + " " + c.getAccessibleContext().getAccessibleName();
            check(visible.equals(new Rectangle(c.getSize())) && visible.height > 0 && visible.width > 0,
                    "Clipped " + what + " " + c.getBounds() + " visible " + visible);
            if (c instanceof AbstractButton || c instanceof JLabel) {
                check(c.getWidth() >= c.getPreferredSize().width, "Short text area " + what + " " + c.getWidth()
                        + " of " + c.getPreferredSize().width);
            }
        }
        if (child instanceof Container container) for (var c : container.getComponents()) checkVisible(c);
    }

    private static void resizeDemo(JPanel panel) {
        for (int width : new int[]{800, 1230, 800}) {
            resize(Core.getFrame(), width, width == 800 ? 600 : 810);
            checkVisible(panel);
            System.out.printf("%s %d: visible at %d x %d%n", panel.getClass().getSimpleName(), width,
                    panel.getWidth(), panel.getHeight());
        }
    }

    private static Function sample(boolean centered) {
        double[] r = new double[63], i = new double[63];
        for (int k = 0; k < r.length; k++) {
            double x = (k % 9 - (centered ? 4 : 0)) * 2 * Math.PI / 9;
            double y = (6 - k / 9 - (centered ? 3 : 0)) * 2 * Math.PI / 7;
            r[k] = 2 + Math.cos(y) + .5 * Math.cos(4*x);
            i[k] = -.25 + Math.sin(y) + .5 * Math.sin(4*x);
        }
        return FunctionFactory.createFunction2D(r, i, centered, centered ? "Centered" : "Corner", 9, 7);
    }

    private static void checkBlue(FrequencyLocation2D demo, boolean centered, boolean dcOnly) throws Exception {
        var field = FrequencyLocation2D.class.getDeclaredField("lpfiltered");
        field.setAccessible(true);
        double[][] channels = (double[][]) field.get(demo);
        for (int k = 0; k < 63; k++) {
            double y = (6 - k / 9 - (centered ? 3 : 0)) * 2 * Math.PI / 7;
            double r = dcOnly ? 2 : Math.cos(y), i = dcOnly ? -.25 : Math.sin(y);
            check(Math.abs(channels[0][k] - r) < 1e-10 && Math.abs(channels[1][k] - i) < 1e-10,
                    "Blue reconstruction at " + k + ", DC only " + dcOnly);
        }
    }

    private static void example(boolean centered) throws Exception {
        var frame = Core.getFrame();
        resize(frame, 800, 600);
        Function source = sample(centered);
        Core.addToMainList(source);
        var loc = open("2D Frequency Locations", FrequencyLocation2D.class, source);
        enter("Low cutoff", "1");
        enter("Mid cutoff", "3");
        checkBlue(loc, centered, false);
        for (String name : new String[]{"DC Component (blue)", "Low except DC (blue)", "Mid (green)",
                "High (red)", "Show Imaginary", "Absolute value"}) choice(loc, name).doClick(0);
        checkBlue(loc, centered, true);
        resizeDemo(loc);
        var library = Core.getFunctionList();
        int index = library.getSelectedIndex();
        pick(library, source);
        library.setSelectedIndex(index);
        frame.validate();
        loc = visible(frame, FrequencyLocation2D.class, c -> true);
        check(loc != null && choice(loc, "Show Imaginary").isSelected(), "Reopened choices");
        checkBlue(loc, centered, true);

        var filter = open("2D Frequency Filtering Demo", FilteringDemo2D.class, source);
        choice(filter, "Ideal").doClick(0);
        choice(filter, "Low Pass").doClick(0);
        enter("Half-width", "2");
        var output = FilteringDemo.class.getDeclaredField("reconstructed");
        output.setAccessible(true);
        Function result = (Function)output.get(filter);
        for (int k = 0; k < 63; k++) {
            double y = (6 - k / 9 - (centered ? 3 : 0)) * 2 * Math.PI / 7;
            check(Math.abs(result.getReal()[k] - (2 + Math.cos(y))) < 1e-10 &&
                    Math.abs(result.getImaginary()[k] - (-.25 + Math.sin(y))) < 1e-10,
                    "Low pass at " + k);
        }
        choice(filter, "Gaussian").doClick(0);
        choice(filter, "Band Reject").doClick(0);
        enter("Peak offset", "3");
        enter("Band scale", "2");
        enter("Exponent", "4");
        for (String name : new String[]{"Imaginary", "Magnitude", "Phase", "Real"}) {
            choice(filter, name).doClick(0);
            frame.validate();
            checkVisible(filter);
        }
        resizeDemo(filter);
        System.out.println("PASS 9x7 centered=" + centered + " DC, signed mode, reopen, filter and all output controls");
    }

    // Use the live menu and editors, then paint the actual spectrum component.
    // A single spectral line must light a pixel at both window sizes.
    private static void peak(JPanel demo, Color expected) {
        Core.getFrame().validate();
        var spectrum = visible(demo, signals.gui.plot.FrequencySpectrumPanel.class, c -> true);
        check(spectrum != null, "No spectrum panel");
        var axes = spectrum.getComponent(0);
        int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        var raster = new java.awt.image.BufferedImage(side, side, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var graphics = raster.createGraphics();
        try { axes.paint(graphics); } finally { graphics.dispose(); }
        for (int y = 0; y < side; y++) for (int x = 0; x < side; x++) {
            if (raster.getRGB(x, y) == expected.getRGB()) return;
        }
        throw new AssertionError("No " + expected + " peak in " + demo.getClass().getSimpleName() + " at " + side);
    }

    private static void narrowPeak(int cycles, boolean centered) throws Exception {
        int w = cycles == 0 ? 1024 : 512, h = 64;
        double[] real = new double[w*h], imaginary = new double[w*h];
        for (int k = 0; k < real.length; k++) {
            double phase = 2 * Math.PI * cycles * (k % w - (centered ? w / 2 : 0)) / w;
            real[k] = Math.cos(phase);
            imaginary[k] = Math.sin(phase);
        }
        var source = FunctionFactory.createFunction2D(real, imaginary, centered, "Tone " + cycles, w, h);
        Core.addToMainList(source);
        var loc = open("2D Frequency Locations", FrequencyLocation2D.class, source);
        enter("Low cutoff", "8");
        for (int width : new int[]{800, 1230}) {
            resize(Core.getFrame(), width, width == 800 ? 600 : 810);
            peak(loc, new Color(205, 205, 255));
        }
        if (cycles == 8) {
            enter("Low cutoff", "7.5");
            peak(loc, new Color(205, 255, 205));
        }

        var filter = open("2D Frequency Filtering Demo", FilteringDemo2D.class, source);
        choice(filter, "Ideal").doClick(0);
        choice(filter, "Low Pass").doClick(0);
        enter("Half-width", "9");
        choice(filter, "High Pass").doClick(0);
        for (int width : new int[]{800, 1230}) {
            resize(Core.getFrame(), width, width == 800 ? 600 : 810);
            peak(filter, Color.CYAN);
        }
        choice(filter, "Gaussian").doClick(0);
        enter("Scale", "3.5");
        for (String type : new String[]{"Low Pass", "Low Pass", "High Pass"}) {
            choice(filter, type).doClick(0);
            var scale = visible(filter, ParameterEditor.class,
                    c -> String.valueOf(c.getAccessibleContext().getAccessibleName()).startsWith("Scale"));
            check(scale != null && ((Number)scale.getValue()).doubleValue() == 3.5, "Scale lost on " + type);
        }
        System.out.printf("PASS %dx%d centered=%s, %d cycles, spectral peak, filter and retained scale%n",
                w, h, centered, cycles);
    }

    private static void curve() throws Exception {
        var real = new double[95];
        for (int k = 0; k < real.length; k++) real[k] = Math.cos(2 * Math.PI * 47 * k / real.length);
        var source = FunctionFactory.createFunction1D(real, new double[real.length], false, "Cosine");
        Core.addToMainList(source);
        var demo = open("1D Frequency Filtering Demo", FilteringDemo1D.class, source);
        choice(demo, "Ideal").doClick(0);
        choice(demo, "Low Pass").doClick(0);
        enter("Half-width", "47.5");
        var field = FilteringDemo.class.getDeclaredField("reconstructed");
        field.setAccessible(true);
        var result = (Function)field.get(demo);
        for (int k = 0; k < real.length; k++) {
            check(Math.abs(result.getReal()[k] - real[k]) < 1e-10 && Math.abs(result.getImaginary()[k]) < 1e-10,
                    "last pair at sample " + k);
        }
        resizeDemo(demo);
        choice(demo, "Band Pass").doClick(0);
        enter("Peak offset", "3");
        enter("Band width", "2");
        choice(demo, "Gaussian").doClick(0);
        enter("Band scale", "1");
        resizeDemo(demo);
        System.out.println("PASS last pair on 95 points, ideal and Gaussian labels, both layouts");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            curve();
            example(true);
            example(false);
            narrowPeak(0, true);
            narrowPeak(0, false);
            narrowPeak(8, true);
        });
    }
}
