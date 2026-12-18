import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import javax.swing.*;
import signals.core.*;
import signals.demo.*;
import signals.gui.ParameterEditor;
import signals.gui.VerticalThumbnailList;
import signals.gui.plot.Function1DTabPanel;

public class SamplingDesktopCheck extends WaveDesktopCheck {
    static void pick(VerticalThumbnailList list, Function value) {
        for (int k=0;k<list.getListSize();k++) {
            if (list.getItemAt(k)==value) {
                list.setSelectedIndex(k);
                return;
            }
        }
        throw new AssertionError("missing signal "+value.getCompactDescriptor());
    }
    private static Sampling1D open(Function input) {
        Core.addToMainList(input);
        Throwable[] problem = {null};
        long deadline = System.nanoTime() + 4_000_000_000L;
        var timer = new Timer(30, event -> {
            for (var w : Window.getWindows()) if (w instanceof Sampling1DSetup dialog && dialog.isShowing()) {
                ((Timer)event.getSource()).stop();
                try {
                    pick(visible(dialog, VerticalThumbnailList.class, c -> true), input);
                    button(dialog, "OK").doClick(0);
                } catch (Throwable error) { problem[0] = error; dialog.dispose(); }
                return;
            }
            if (System.nanoTime() > deadline) throw new AssertionError("No sampling dialog");
        });
        timer.start();
        try { action("1D Sampling/Aliasing Demo").doClick(0); }
        finally { timer.stop(); }
        if (problem[0] != null) throw new AssertionError(problem[0]);
        Core.getFrame().validate();
        return visible(Core.getFrame(), Sampling1D.class, c -> true);
    }

    static void resize(JFrame frame,int width,int height) {
        frame.setSize(width,height);
        var loop=java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long deadline=System.nanoTime()+2_000_000_000L;
        var timer=new Timer(20,event->{
            if (frame.getWidth()==width && frame.getHeight()==height || System.nanoTime()>deadline) loop.exit();
        });
        timer.start();
        try { loop.enter(); } finally { timer.stop(); }
        frame.validate();
        check(frame.getWidth()==width && frame.getHeight()==height,"requested window size");
    }
    private static ParameterEditor control(String name) {
        var spinner = visible(Core.getFrame(), ParameterEditor.class,
                c -> name.equals(c.getAccessibleContext().getAccessibleName()));
        check(spinner != null && spinner.getVisibleRect().equals(new java.awt.Rectangle(spinner.getSize())),
                "visible " + name);
        return spinner;
    }

    private static Function1DTabPanel plot(String name, int count) {
        var panel = visible(Core.getFrame(), Function1DTabPanel.class,
                c -> name.equals(c.getAccessibleContext().getAccessibleName()));
        check(panel != null && panel.getVisibleRect().equals(new java.awt.Rectangle(panel.getSize())),
                "unclipped " + name);
        check(panel.getNumberPlots() == count, "curves in " + name);
        return panel;
    }

    private static void example(int length, boolean centered) throws Exception {
        var frame = Core.getFrame();
        resize(frame, 800, 600);
        double[] real = new double[length];
        for (int k = 0; k < length; k++) real[k] = Math.cos(2 * Math.PI * (length / 2) * k / length);
        var input = FunctionFactory.createFunction1D(real, new double[length], centered, "Cosine");
        var demo = open(input);
        check(demo != null, "sampling view");
        var library = Core.getFunctionList();
        int index = library.getSelectedIndex();
        String width = "Filter width (bins)";
        check(!control(width).isEnabled(), "filter waits for reconstruction");
        click("Reconstruct Signal");
        frame.validate();
        check(control(width).isEnabled() && control(width).getValue().equals((double)length), "full width");
        plot("Input and samples", 3).setSelectedIndex(Function1DTabPanel.IMAG);
        plot("Spectrum and filter", 2).setSelectedIndex(Function1DTabPanel.MAG);
        enter("Sampling period", "3");
        double bins = length == 32 ? 11 : 31;
        check(control(width).getValue().equals(bins), "committed width in bins");
        var spinner = control(width);
        spinner.setValue(spinner.getNextValue());
        check(spinner.getValue().equals(bins + 1), "one spinner step");
        enter(width, "7");
        resize(frame, 1230, 810);
        plot("Input and samples", 3);
        plot("Spectrum and filter", 2);
        library.setSelectedIndex(index - 1);
        library.setSelectedIndex(index);
        resize(frame, 800, 600);
        check(plot("Input and samples", 3).getSelectedIndex() == Function1DTabPanel.IMAG, "imaginary tab");
        check(plot("Spectrum and filter", 2).getSelectedIndex() == Function1DTabPanel.MAG, "magnitude tab");
        check(control("Sampling period").getValue().equals(3) && control(width).getValue().equals(7.),
                "manual filter and period retained");
        enter("Sampling period", "1");
        check(control(width).getValue().equals((double)length), "return to full bandwidth");
        click("Reconstruct Signal");
        plot("Input and samples", 2);
        plot("Spectrum and filter", 1);
        System.out.println("PASS sampling " + length + ", width " + bins + ", step, tabs, resize and return");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            example(32, true);
            example(95, false);
        });
    }
}
