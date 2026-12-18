import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Follow small signed edits through the graph, the preview and a saved calculation. */
public class PointwiseDesktopCheck extends WaveDesktopCheck {
    private static Function constant(boolean image) {
        int size = image ? 17 * 13 : 32;
        double[] real = new double[size], imaginary = new double[size];
        Arrays.fill(real, 0.1);
        Arrays.fill(imaginary, -0.2);
        return image ? FunctionFactory.createFunction2D(real, imaginary, true, "z", 17, 13)
                : FunctionFactory.createFunction1D(real, imaginary, true, "z");
    }

    private static OperatorSystem open(boolean image) {
        action(image ? "New 2D Mathematical System" : "New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        return (OperatorSystem)Core.getFunctionList().getSelectedItem();
    }

    private static void select(String name, String topic) {
        var frame = Core.getFrame();
        frame.validate();
        var picker = visible(frame,DataGeneratorSelectorPanel.class,p->true);
        picker.displayExactMatch(name);
        picker.selectFirst();
        frame.validate();
        if (topic!=null) checkLesson(picker,topic);
    }

    private static String localDecimals(String text) {
        return text.replace('.', java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator());
    }

    private static void type(String name, String typed, double expected) {
        var frame = Core.getFrame();
        frame.validate();
        var spinner = visible(frame, ParameterEditor.class,
                c -> name.equals(c.getAccessibleContext().getAccessibleName()));
        check(spinner != null, "missing " + name);
        var field = ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
        check(field.getVisibleRect().equals(new java.awt.Rectangle(field.getSize())), "field clipped " + name);
        var focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_GAINED));
        field.selectAll();
        for (char ch : localDecimals(typed).toCharArray()) field.replaceSelection(String.valueOf(ch));
        var key = field.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
        var submit = field.getActionMap().get(key);
        check(submit.isEnabled(), "Enter for " + name);
        submit.actionPerformed(new ActionEvent(field, ActionEvent.ACTION_PERFORMED, "ENTER"));
        check(field.isEditValid() && ((Number)field.getValue()).doubleValue() == expected
                && ((Number)spinner.getValue()).doubleValue() == expected, "Enter " + name + " " + field.getText());
        focus.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_LOST));
    }

    private static void samples(OperatorSystem system, boolean image, double real, double imaginary) {
        var values = system.getFunction();
        check(values.getReal().length == (image ? 17 * 13 : 32), "sample count");
        for (int k = 0; k < values.getReal().length; k++) {
            check(values.getReal()[k] == real && values.getImaginary()[k] == imaginary,
                    "at " + k + " actual " + values.getReal()[k] + ", " + values.getImaginary()[k]
                    + " in " + values.getLongDescriptor());
        }
    }

    private static OperatorSystem roundTrip(String name, OperatorSystem original) {
        choose(true, name, -1);
        choose(false, name + ".ssproj", -1);
        var copy = (OperatorSystem)Core.getFunctionList().getSelectedItem();
        check(copy != original && copy.getInputList().getFirst() != original.getInputList().getFirst(),
                "independent copy of " + name);
        return copy;
    }

    private static void example(boolean image) {
        String name = image ? "image" : "curve";
        var frame = Core.getFrame();
        frame.setSize(800, 600);
        Core.addToMainList(constant(image));
        var offset = open(image);
        select("Offset", "real channel");
        type("Real (a)", "0.0001", 0.0001);
        type("Imaginary (b)", "-0.0002", -0.0002);
        type("Real (a)", "200000", 0.0001);
        double a = 0.1 + 0.0001, b = -0.2 - 0.0002;
        samples(offset, image, a, b);
        var scale = open(image);
        select("Scale", "complex sample");
        type("Real (a)", "0", 0);
        type("Imaginary (b)", "-2", -2);
        samples(scale, image, 2 * b, -2 * a);
        var negate = open(image);
        select("Negate", "Reverse both signs");
        samples(negate, image, -2 * b, 2 * a);
        click("Plot of Result");
        frame.validate();
        String clue = "Negate(Scale [0 - 2i](Offset [0.0001 - 0.0002i](z)))";
        check(visible(frame, JTextArea.class, c -> c.getText().contains(localDecimals(clue))) != null,
                "grouped label " + negate.getFunction().getLongDescriptor());
        samples(roundTrip(name + "-signed", negate), image, -2 * b, 2 * a);
        var clip = open(image);
        select("Clip", "raise Maximum");
        type("Minimum", "2", 0);
        type("Maximum", "3", 3);
        type("Minimum", "2", 2);
        samples(clip, image, 2, 2);
        samples(roundTrip(name + "-limits", clip), image, 2, 2);

        Core.addToMainList(constant(image));
        var center = open(image);
        select("Subtract Mean", "constant part");
        samples(center, image, 0, 0);
        var signs = open(image);
        select("Signum", "positive");
        samples(signs, image, 0, 0);
        samples(roundTrip(name + "-sign", signs), image, 0, 0);
        System.out.println("PASS " + name + ", Enter, signed label, Clip, centered signs and three saved chains");
    }

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            example(false);
            example(true);
        });
    }
}
