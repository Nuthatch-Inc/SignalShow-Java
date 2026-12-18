import java.awt.Toolkit;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.DataFunctionTerm2D;
import signals.gui.TextListItem;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Cancel and retry a real file chooser in the empty Data editor. */
public class DataTermDesktopCheck extends WaveDesktopCheck {
    private static final String HINT = "Real Part — Load samples for Data term 1 or remove it.";

    private static void pick(boolean image) {
        Core.getFrame().validate();
        var panel = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, p -> true);
        check(panel != null, "missing term list");
        var palette = panel.getList();
        Class<?> type = image ? DataFunctionTerm2D.class : DataFunctionTerm1D.class;
        for (int i = 0; i < palette.getModel().getSize(); i++) {
            if (((TextListItem) palette.getModel().getElementAt(i)).getValue() == type) {
                palette.setSelectedIndex(i);
                Core.getFrame().validate();
                return;
            }
        }
        throw new AssertionError("No Data term");
    }

    private static void samples(Path path) {
        boolean[] seen = {false};
        var timer = new Timer(25, e -> {
            for (var window : Window.getWindows()) if (window instanceof JDialog d && d.isShowing()) {
                var chooser = find(d, JFileChooser.class);
                if (chooser == null || seen[0]) continue;
                seen[0] = true;
                if (path == null) chooser.cancelSelection();
                else {
                    chooser.setSelectedFile(path.toFile());
                    chooser.approveSelection();
                }
            }
        });
        timer.start();
        try { click("Load Text File"); } finally { timer.stop(); }
        check(seen[0], "sample chooser");
    }

    private static void verify(boolean ready) {
        Core.getFrame().validate();
        for (var name : new String[]{"Plot", "FFT"}) {
            var button = visible(Core.getFrame(), AbstractButton.class, control ->
                    name.equals(control.getText()) || name.equals(control.getToolTipText()));
            check(button != null && button.isEnabled() == ready, name + " enabled = " + ready);
        }
        var hint = visible(Core.getFrame(), JLabel.class, label ->
                HINT.equals(label.getAccessibleContext().getAccessibleName()) || HINT.equals(label.getText()));
        check((hint == null) == ready, "Data repair hint");
        if (hint != null) check(hint.getVisibleRect().height > 0 && hint.getVisibleRect().width > 0,
                "repair hint outside editor");
    }

    private static void test(boolean image) throws Exception {
        String kind = image ? "2D" : "1D";
        action("New " + kind + " Function from Real and Imaginary Parts").doClick(0);
        var list = Core.getFunctionList();
        var input = (Function) list.getSelectedItem();
        if (image) click("Image");
        pick(image);
        samples(null);
        verify(false);
        check(input.getFunction() == null, "cancelled input returned samples");
        var file = home.resolve("original.ssproj");
        byte[] before = Files.readAllBytes(file);
        String warning = choose(true, "original.ssproj", JOptionPane.YES_OPTION, true);
        check(warning.contains(HINT), "incomplete save should name the channel");
        check(Arrays.equals(before, Files.readAllBytes(file)), "changed the existing file");
        checkBlockedExports();
        verify(false);

        var zeros = Files.writeString(home.resolve("zeros-" + kind + ".txt"),
                image ? "2 2 0 0 0 0" : "0 0 0 0");
        samples(zeros);
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long end = System.nanoTime() + 5_000_000_000L;
        var timer = new Timer(20, e -> {
            if (input.getFunction() != null || System.nanoTime() > end) loop.exit();
        });
        timer.start();
        try { loop.enter(); } finally { timer.stop(); }
        verify(true);
        click("Plot");
        click("FFT");
        choose(true, kind, -1);
        choose(false, kind + ".ssproj", -1);
        var copy = (Function) list.getSelectedItem();
        check(copy != input && copy.getFunction() != null, "reopened Data");
        Object term = copy.getPartA().getTermsList().getFirst();
        check(image ? ((DataFunctionTerm2D) term).hasData() : ((DataFunctionTerm1D) term).hasData(),
                "reopened placeholder");
        for (double sample : copy.getReal()) check(sample == 0, "zero samples");
        System.out.println("PASS " + kind + " Data, cancel, blocked replacement and exports, zeros, Plot, FFT, reopen");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            Core.getFrame().setSize(800, 600);
            action("New 1D Complex Exponential").doClick(0);
            choose(true, "original", -1);
            test(false);
            test(true);
        });
    }
}
