import static signals.core.CombineTermsRule.*;

import java.awt.KeyboardFocusManager;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.*;
import signals.gui.HorizontalThumbnailList;
import signals.gui.ParameterEditor;

/** Check the owner of a pending edit as the visitor changes expression cells. */
public class CompoundDesktopCheck extends WaveDesktopCheck {
    private static FunctionTerm1D term(AnalyticFunctionTerm1D prototype, double value) {
        var term = (AnalyticFunctionTerm1D) prototype.getDefaultInstance();
        term.setAmplitude(value);
        return term;
    }

    private static FunctionTerm2D xy(FunctionTerm1D x) {
        return new XYFunctionTerm2D(new ParameterBlock().addSource(x)
                .addSource(term(new ConstantFunctionTerm1D(), 1)));
    }

    private static Function input(boolean image) {
        var first = term(new GaussianFunctionTerm1D(), 2);
        var second = term(new CosineFunctionTerm1D(), 3);
        var third = term(new ConstantFunctionTerm1D(), 4);
        var rule = new CombineTermsRule(new int[]{FUNCTION_TERM, ADD, FUNCTION_TERM, MULTIPLY, FUNCTION_TERM});
        if (image) {
            var real = new FunctionPart2D(new ArrayList<>(List.of(xy(first), xy(second), xy(third))), rule);
            var zero = (FunctionTerm2D) new ZeroFunctionTerm2D().getDefaultInstance();
            var imaginary = new FunctionPart2D(new ArrayList<>(List.of(zero)), CombineTermsRule.getDefaultRule());
            return new RealImagFunction2D(real, imaginary, "compound", 33, 19, true);
        }
        var real = new FunctionPart1D(new ArrayList<>(List.of(first, second, third)), rule);
        var zero = (FunctionTerm1D) new ZeroFunctionTerm1D().getDefaultInstance();
        var imaginary = new FunctionPart1D(new ArrayList<>(List.of(zero)), CombineTermsRule.getDefaultRule());
        return new RealImagFunction1D(real, imaginary, "compound", 95, true);
    }

    private static void moveWhileTyping(HorizontalThumbnailList cells, String value, int next) {
        cells.changeSelection(0, 1, false, false);
        Core.getFrame().validate();
        var spinner = visible(Core.getFrame(), ParameterEditor.class,
                p -> String.valueOf(p.getAccessibleContext().getAccessibleName()).startsWith("A"));
        check(spinner != null, "amplitude");
        var field = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
        var focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_GAINED));
        try {
            field.selectAll();
            field.replaceSelection(value);
            cells.changeSelection(0, next, false, false);
        } finally {
            focus.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_LOST));
        }
    }

    private static void center(Function signal, double expected) {
        check(signal.getFunction() != null, "incomplete expression");
        double value = signal.getReal()[signal.getReal().length / 2];
        check(value == expected, "expected " + expected + " at center, found " + value);
    }

    private static void key(HorizontalThumbnailList cells, String key) {
        var stroke = KeyStroke.getKeyStroke(key);
        var event = new KeyEvent(cells, KeyEvent.KEY_PRESSED, 1, stroke.getModifiers(), stroke.getKeyCode(),
                KeyEvent.CHAR_UNDEFINED);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(cells, event);
        check(event.isConsumed(), key);
    }

    private static void test(boolean image) {
        // Open an existing expression as Duplicate does, including the 2D term strip.
        var source = input(image).clone();
        Core.addToMainList(source);
        Core.getFrame().validate();
        var cells = visible(Core.getFrame(), HorizontalThumbnailList.class, c -> c.getColumnCount() == 6);
        check(cells != null, "three terms");
        center(source, 14);
        double[] samples = source.getReal();
        for (int j = 0; j < 6; ++j) {
            cells.changeSelection(0, j, false, false);
            check(samples == source.getReal(), "unnecessary recomputation at " + j);
        }
        moveWhileTyping(cells, "7.2500", 3);
        center(source, 19.25);
        moveWhileTyping(cells, "9.25e", 2);
        center(source, 19.25);
        String name = image ? "area" : "line";
        choose(true, name, -1);
        choose(false, name + ".ssproj", -1);
        var copy = (Function) Core.getFunctionList().getSelectedItem();
        check(copy != source, "independent copy");
        center(copy, 19.25);
        Core.getFrame().validate();
        cells = visible(Core.getFrame(), HorizontalThumbnailList.class, c -> c.getColumnCount() == 6);
        check(cells != null, "reopened editor");
        cells.changeSelection(0, 5, false, false);
        cells.changeSelection(0, 5, true, false);
        check(cells.getSelectedColumn() == 5, "retained selection");
        var library = Core.getFunctionList();
        int count = library.getListSize();
        var remove = visible(Core.getFrame(), JButton.class,
                b -> "Remove from library".equals(b.getAccessibleContext().getAccessibleName()));
        check(remove != null && remove.isEnabled(), "library action");
        click("Delete from expression");
        check(library.getListSize() == count && library.getSelectedItem() == copy, "deleted from library");
        check(copy.getFunction() == null, "incomplete expression still had a result");
        click("Delete from expression");
        center(copy, 10.25);
        key(cells, "MINUS");
        check(cells.getColumnCount() == (image ? 5 : 6), "subtraction in " + name + " has " + cells.getColumnCount() + " columns");
        if (!image) key(cells, "BACK_SPACE");
        check(copy.getFunction() == null, "incomplete subtraction");
        key(cells, "BACK_SPACE");
        center(copy, 10.25);
        cells.changeSelection(0, 0, false, false);
        var erase = visible(Core.getFrame(), JButton.class,
                b -> "Delete from expression".equals(b.getAccessibleContext().getAccessibleName()));
        check(erase != null && !erase.isEnabled(), "protected equals marker");
        remove.doClick(0);
        check(library.getListSize() == count - 1 && library.getSelectedItem() == source, "wrong item removed");
        center(source, 19.25);
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            test(false);
            test(true);
        });
    }
}
