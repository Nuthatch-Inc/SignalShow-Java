import java.awt.Toolkit;
import java.awt.Window;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.*;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.plot.Function2DOverviewPanel;
import signals.io.ComplexIO;
import signals.operation.FourierTransformOp;

/** A constant must stay constant all the way to an enlarged image's perimeter. */
public class ResizeDesktopCheck extends ImageDesktopCheck {
    private static Function2D importField(boolean centered) throws Exception {
        Path path = home.resolve("uniform.txt");
        String plane = ("3 ".repeat(31) + "3\n").repeat(16);
        Files.writeString(path, "2D 32 16\n" + centered + "\nUniform field\n\n" +
                plane + "\n" + plane.replace("3", "4"));
        var menu = action("Import Complex Samples…");
        check(menu != null && menu.isEnabled(), "import available");
        var approve = new Timer(25, event -> {
            for (var w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                var chooser = find(d, JFileChooser.class);
                if (chooser == null) continue;
                ((Timer) event.getSource()).stop();
                chooser.setSelectedFile(path.toFile());
                chooser.approveSelection();
            }
        });
        var old = Core.getFunctionList().getSelectedItem();
        approve.start();
        try { menu.doClick(0); } finally { approve.stop(); }
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long end = System.nanoTime() + 6_000_000_000L;
        var timer = new Timer(20, e -> {
            if (menu.isEnabled() || failure != null || System.nanoTime() > end) loop.exit();
        });
        if (!menu.isEnabled()) {
            timer.start();
            try { loop.enter(); } finally { timer.stop(); }
        }
        var loaded = (Function2D) Core.getFunctionList().getSelectedItem();
        check(loaded != null && loaded != old && loaded.isZeroCentered() == centered, "origin");
        check(loaded.getDimensionX() == 32 && loaded.getDimensionY() == 16, "imported size");
        return loaded;
    }

    private static <T> T input(String name, Class<T> type) {
        Core.getFrame().validate();
        var label = WaveDesktopCheck.visible(Core.getFrame(), JLabel.class, l ->
                (name + ":").equals(String.valueOf(l.getText()).trim()) && type.isInstance(l.getLabelFor()));
        check(label != null && label.getLabelFor().isShowing(), "missing " + name);
        return type.cast(label.getLabelFor());
    }

    private static void set(String name, int value) throws Exception {
        var editor = input(name, ParameterEditor.class);
        editor.setText(Integer.toString(value));
        editor.commitEdit();
        check(((Number) editor.getValue()).doubleValue() == value, "committed " + name);
    }

    private static void verify(Function2D source, Function fft, boolean centered) {
        int n = 64 * 32, dc = centered ? 15 * 64 + 32 : 31 * 64;
        check(source.getDimensionX() == 64 && source.getDimensionY() == 32, "fitted size");
        check(source.isZeroCentered() == centered && fft.isZeroCentered() == centered, "grid");
        for (int k = 0; k < n; k++) {
            double scale = k == dc ? Math.sqrt(n) : 0;
            near(source.getReal()[k], 3, "real");
            near(source.getImaginary()[k], 4, "imaginary");
            near(fft.getReal()[k], 3 * scale, "real spectrum");
            near(fft.getImaginary()[k], 4 * scale, "imaginary spectrum");
        }
    }

    private static void fit(boolean centered) throws Exception {
        var source = importField(centered);
        for (String channel : new String[]{"Real","Imaginary"}) {
            click("Edit " + channel + " Part");
            if (channel.equals("Real")) {
                input("Width", JComboBox.class).setSelectedItem(64);
                input("Height", JComboBox.class).setSelectedItem(32);
            }
            set("Width", 64);
            set("Height", 32);
            if (!centered) {
                set("X-Center", 32);
                set("Y-Center", 16);
            }
        }
        click("Plot");
        click("FFT");
        var view = (Function2DOverviewPanel) Core.getGUI().getContent();
        verify(source, field(view, "function"), centered);
        var linked = expression(new FourierTransformOp(new ParameterBlock()), source);
        verify(source, linked.getFunction(), centered);
        var name = centered ? "centered" : "corner";
        choose(true, name, -1);
        choose(false, name + ".ssproj", -1);
        var copy = (OperatorSystem2D) Core.getFunctionList().getSelectedItem();
        check(copy != linked, "reopened calculation");
        var reopened = (Function2D) copy.getInputList().getFirst();
        verify(reopened, copy.getFunction(), centered);
        var text = home.resolve(name + ".txt").toFile();
        ComplexIO.write(text, reopened);
        verify((Function2D) ComplexIO.read(text), copy.getFunction(), centered);
        System.out.println("PASS " + name + " 32 × 16 to 64 × 32, Plot, toolbar and linked FFT, reopen and text");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            Core.getFrame().setSize(940, 740);
            fit(true);
            fit(false);
        });
    }
}
