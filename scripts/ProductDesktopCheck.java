import java.awt.*;
import java.awt.event.*;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.gui.HorizontalThumbnailList;
import signals.gui.datagenerator.CreateSeparableFunctionTerm2DPanel;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Drive the installed Swing bindings inside a disposable SignalShow window. */
public class ProductDesktopCheck extends WaveDesktopCheck {
    private static JFormattedTextField reach(String label) {
        var frame = Core.getFrame();
        frame.validate();
        var field = visible(frame, JFormattedTextField.class, f ->
                String.valueOf(f.getAccessibleContext().getAccessibleName()).startsWith(label));
        check(field != null, "No editor for " + label);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, FocusEvent.FOCUS_GAINED));
        frame.validate();
        check(field.getWidth() > 0 && field.getHeight() > 0 &&
                field.getVisibleRect().equals(new Rectangle(field.getSize())),
                "Clipped " + label + " " + field.getVisibleRect() + " of " + field.getSize());
        return field;
    }

    private static void page(JFormattedTextField field, String key, JTabbedPane tabs, int expected) {
        KeyStroke stroke = KeyStroke.getKeyStroke("ctrl PAGE_" + key);
        var event = new KeyEvent(field, KeyEvent.KEY_PRESSED, 0, stroke.getModifiers(),
                stroke.getKeyCode(), KeyEvent.CHAR_UNDEFINED);
        for (Component c = field; c instanceof JComponent view; c = c.getParent()) {
            int scope = c == field ? JComponent.WHEN_FOCUSED : JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT;
            var binding = view.getInputMap(scope).get(stroke);
            if (binding != null && SwingUtilities.notifyAction(view.getActionMap().get(binding),
                    stroke, event, view, stroke.getModifiers())) break;
        }
        Core.getFrame().validate();
        check(tabs.getSelectedIndex() == expected, "Did not reach tab " + expected);
    }

    private static void select(String name) {
        var frame = Core.getFrame();
        frame.validate();
        var selector = visible(frame, DataGeneratorSelectorPanel.class, c -> true);
        check(selector != null, "Missing list when choosing " + name);
        selector.displayExactMatch(name);
        selector.selectFirst();
        frame.validate();
    }

    private static void exercise(boolean polar) throws Exception {
        var frame = Core.getFrame();
        frame.setSize(800, 600);
        if (polar) {
            action("New 2D Complex Chirp").doClick(0);
            click("Edit Real Part");
        } else {
            action("New 2D Function from Real and Imaginary Parts").doClick(0);
            click("Multiply a function of x by a function of y");
            select("Gaussian");
        }
        var source = (Function2D) Core.getFunctionList().getSelectedItem();
        frame.validate();
        var tabs = visible(frame, CreateSeparableFunctionTerm2DPanel.class, p -> true);
        check(tabs != null, "Product tabs");
        var names = polar ? new String[]{"f(r)", "f(θ)", "product preview"}
                : new String[]{"f(x)", "f(y)", "product preview"};
        for (int i = 0; i < names.length; i++) {
            var a = tabs.getAccessibleContext().getAccessibleChild(i).getAccessibleContext().getAccessibleName();
            check(a != null && a.contains(names[i]) && a.equals(tabs.getToolTipTextAt(i)), "Tab " + i + " " + a);
        }
        var help = visible(tabs, JEditorPane.class, p -> true);
        check(help != null && "Function help".equals(help.getAccessibleContext().getAccessibleName()), "Help");
        var width = reach(polar ? "α" : "b");
        width.setText("4");
        width.commitEdit();
        page(width, "DOWN", tabs, 1);
        for (var size : new Dimension[]{new Dimension(1230,810), new Dimension(800,600)}) {
            frame.setSize(size);
            frame.validate();
            check(tabs.getSelectedIndex() == 1, "Lost second factor on resize");
        }
        if (!polar) select("Constant");
        var amplitude = reach("A₀");
        amplitude.setText("2");
        amplitude.commitEdit();
        page(amplitude, "DOWN", tabs, 2);
        var min = reach("Grayscale minimum");
        page(min, "UP", tabs, 1);
        check("2".equals(reach("A₀").getText()), "Vertical amplitude");
        var list = visible(frame, HorizontalThumbnailList.class, p -> true);
        check(list != null, "Expression");
        String product = list.getAccessibleContext().getAccessibleChild(1).getAccessibleContext().getAccessibleName();
        check(product.contains("Constant") && product.contains(polar ? "Chirp" : "Gaussian"), "Term " + product);
        int k = 15 * 64 + 33;
        double real = polar ? 2 * Math.cos(Math.PI / 16) : 2 * Math.exp(-Math.PI / 16);
        double imag = polar ? 2 * Math.sin(Math.PI / 16) : 0;
        check(Math.abs(source.getReal()[k] - real) < 1e-12 && Math.abs(source.getImaginary()[k] - imag) < 1e-12,
                "Sample " + source.getReal()[k] + " + " + source.getImaginary()[k] + "i");
        System.out.println("PASS " + product + ", both factors, product preview, resize and sample at (1, 0)");
    }

    private static void operationHelp() {
        click("Plot");
        action("New 2D Mathematical System").doClick(0);
        click("Choose a unary operation");
        for (String operation : new String[]{"Fourier Transform", "Threshold"}) {
            select(operation);
            var selector = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, c -> true);
            var help = visible(selector, JEditorPane.class, pane -> "text/html".equals(pane.getContentType()));
            check(help != null && "Operation help".equals(help.getAccessibleContext().getAccessibleName()),
                    "Help after " + operation);
        }
        System.out.println("PASS operation Help for Fourier Transform and Threshold");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            var sizes = Arrays.asList(options.getAvailableDimensions());
            options.setDimensionXIndex2D(sizes.indexOf(64));
            options.setDimensionYIndex2D(sizes.indexOf(32));
            exercise(false);
            exercise(true);
            operationHelp();
        });
    }
}
