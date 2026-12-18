import java.awt.*;
import java.util.Arrays;
import java.util.function.Predicate;
import javax.swing.*;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;
import signals.operation.FourierTransformOp;

/** Exercises the example in Square Wave help in a single disposable SignalShow window. */
public class WaveDesktopCheck extends ProjectDesktopCheck {
    static <T> T visible(Component c, Class<T> type, Predicate<T> wanted) {
        if (!c.isShowing()) return null;
        if (type.isInstance(c) && wanted.test(type.cast(c))) return type.cast(c);
        if (c instanceof Container p) for (Component child : p.getComponents()) {
            T found = visible(child, type, wanted);
            if (found != null) return found;
        }
        return null;
    }

    static void click(String title) {
        Core.getFrame().validate();
        var b = visible(Core.getFrame(), AbstractButton.class,
                c -> title.equals(c.getToolTipText()) || title.equals(c.getText()));
        check(b != null && b.isEnabled(), "missing " + title);
        b.doClick(0);
    }

    static void enter(String name, String text) throws Exception {
        Core.getFrame().validate();
        var field = visible(Core.getFrame(), ParameterEditor.class,
                c -> String.valueOf(c.getAccessibleContext().getAccessibleName()).startsWith(name));
        check(field != null, "missing " + name);
        field.setText(text);
        field.commitEdit();
    }

    static void square(String degrees) throws Exception {
        Core.getFrame().validate();
        var selector = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, c -> true);
        check(selector != null, "function list");
        selector.displayExactMatch("Square Wave");
        selector.selectFirst();
        enter("X₀", "4");
        enter("ϕ₀", degrees);
        checkLesson(selector, "frequency index 8");
    }

    // JEditorPane.getText() serializes the entire HTML structure. Inspect the
    // displayed words under the document read lock while the page is arriving.
    private static boolean containsLesson(JEditorPane pane, String expected) {
        var doc = pane.getDocument();
        var words = new StringBuilder();
        doc.render(() -> {
            try { words.append(doc.getText(0,doc.getLength())); }
            catch (javax.swing.text.BadLocationException e) { throw new AssertionError(e); }
        });
        return words.toString().replaceAll("\\s+", " ").contains(expected);
    }

    static void checkLesson(Container selector, String expected) {
        var doc = visible(selector, JEditorPane.class, c -> true);
        check(doc != null, "help visible");
        // JEditorPane loads the local resource asynchronously on selection.
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long end = System.nanoTime() + 4_000_000_000L;
        var timer = new Timer(25, e -> {
            try {
                if (failure!=null || System.nanoTime()>end || containsLesson(doc,expected)) loop.exit();
            } catch (Throwable t) {
                failure=t;
                loop.exit();
            }
        });
        timer.start();
        try { loop.enter(); } finally { timer.stop(); }
        if (failure!=null) throw new AssertionError(failure);
        check(containsLesson(doc,expected), "missing in Help: " + expected);
    }

    static void verify(Function1D f) {
        check(f.getDimension() == 32 && f.isZeroCentered(), "centered 32 samples");
        double[] a = {1,0,-1,0}, b = {0,1,0,-1};
        var spectrum = new FourierTransformOp(null).create(f);
        for (int i = 0; i < 32; ++i) {
            check(f.getReal()[i] == a[i%4] && f.getImaginary()[i] == b[i%4], "input " + i);
            check(Math.abs(spectrum.getReal()[i] - (i==24 ? Math.sqrt(32) : 0)) < 1e-12
                    && Math.abs(spectrum.getImaginary()[i]) < 1e-12, "frequency " + (i-16));
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(32));
            action("New 1D Function from Real and Imaginary Parts").doClick(0);
            var f = (Function1D) Core.getFunctionList().getSelectedItem();
            square("0");
            click("Edit Imaginary Part");
            square("-90");
            verify(f);
            click("Plot");
            Core.getFrame().validate();
            var equation = visible(Core.getFrame(), JTextArea.class, t -> t.getText().contains("SGN"));
            check(equation != null && equation.getText().contains("π/2"), "exact displayed phase");
            click("FFT");
            check(f.getShowState().equals("FFT"), "FFT view");
            choose(true, "square", -1);
            choose(false, "square.ssproj", -1);
            var reopened = (Function1D) Core.getFunctionList().getSelectedItem();
            check(reopened != f, "new definition");
            verify(reopened);
            System.out.println("PASS Square Wave picker and help, phase, Plot equation, FFT, 32 complex samples and project reopen");
        });
    }
}
