import java.awt.Toolkit;
import java.nio.file.Files;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.operation.PhaseDetourHologramOp;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Exercise the real modal chooser while a signal or operation field has focus. */
public class PendingDesktopCheck extends WaveDesktopCheck {
    private static void waitForFocus(JFormattedTextField field) {
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long end = System.nanoTime() + 3_000_000_000L;
        var timer = new Timer(15, event -> {
            if (field.isFocusOwner() || System.nanoTime() >= end) loop.exit();
        });
        timer.start();
        try { loop.enter(); } finally { timer.stop(); }
        check(field.isFocusOwner(), "missing focus on " + field.getAccessibleContext().getAccessibleName());
    }

    private static JFormattedTextField type(String name, String value) {
        Core.getFrame().validate();
        var spinner = visible(Core.getFrame(), JSpinner.class,
                c -> String.valueOf(c.getAccessibleContext().getAccessibleName()).startsWith(name));
        check(spinner != null, name);
        var field = ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
        field.requestFocusInWindow();
        waitForFocus(field);
        field.selectAll();
        field.replaceSelection(value.replace('.', java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator()));
        return field;
    }

    private static void select(String name) {
        Core.getFrame().validate();
        var picker = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, p -> true);
        picker.displayExactMatch(name);
        picker.selectFirst();
        Core.getFrame().validate();
    }

    private static void trials() throws Exception {
        action("New 1D Function from Real and Imaginary Parts").doClick(0);
        select("Binomial Noise");
        enter("Trials", "100");
        enter("Mean", "50");
        var file = home.resolve("trials.ssproj");
        choose(true, "trials", -1);
        byte[] before = Files.readAllBytes(file);
        var signal = (Function1D) Core.getFunctionList().getSelectedItem();
        var term = (BinomialNoiseFunctionTerm1D) signal.getPartA().getTermsList().getFirst();
        var field = type("Trials", "20");
        choose(true, null, -1);
        waitForFocus(field);
        check("20".equals(field.getText()) && term.getN() == 100, "cancel changed pending trials");
        choose(true, "trials", JOptionPane.NO_OPTION);
        waitForFocus(field);
        check("20".equals(field.getText()) && term.getN() == 100, "decline changed pending trials");
        check(Arrays.equals(before, Files.readAllBytes(file)), "declined replacement");
        choose(true, "trials", JOptionPane.YES_OPTION);
        check(term.getN() == 20 && term.getCenter() == 20, "commit trials and mean");
        choose(false, "trials.ssproj", -1);
        var copy = (Function1D) Core.getFunctionList().getSelectedItem();
        check(copy != signal && Arrays.stream(copy.getReal()).allMatch(v -> v == 20), "reopened trials");
        System.out.println("PASS Cancel, decline, confirmed replacement, focused Trials and reopened samples");
    }

    private static void scale() throws Exception {
        action("New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        select("Scale");
        var file = home.resolve("scale.ssproj");
        choose(true, "scale", -1);
        byte[] before = Files.readAllBytes(file);
        var field = type("Imaginary (b)", "-4.25e");
        String warning = choose(true, "scale", JOptionPane.YES_OPTION, true);
        waitForFocus(field);
        check(warning.contains("Imaginary") && field.getText().endsWith("e"), "retry the incomplete exponent");
        check(Arrays.equals(before, Files.readAllBytes(file)), "invalid replacement");
        type("Imaginary (b)", "-4.25");
        choose(true, "scale", JOptionPane.YES_OPTION);
        choose(false, "scale.ssproj", -1);
        var result = ((OperatorSystem) Core.getFunctionList().getSelectedItem()).getFunction();
        check(Arrays.stream(result.getReal()).allMatch(v -> v == 20), "reopened real");
        check(Arrays.stream(result.getImaginary()).allMatch(v -> v == -85), "reopened imaginary");
        System.out.println("PASS incomplete Scale, original preserved, focus, correction and complex samples");
    }

    private static void phaseSeed() throws Exception {
        var op = new PhaseDetourHologramOp(new ParameterBlock());
        op.setRandomPhase(true);
        var input = FunctionFactory.createFunction2D(new double[]{1,2,3,4}, new double[]{2,3,4,5}, true, "grid", 2, 2);
        Core.addToMainList(input);
        var ops = new ArrayList<Operation>(List.of(op));
        var system = new OperatorSystem2D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                new ArrayList<>(List.of(input)), ops);
        Core.addToMainList(system);
        Core.getFrame().validate();
        var row = visible(Core.getFrame(), signals.gui.HorizontalThumbnailList.class, c -> c.getColumnCount() == 3);
        check(row != null, "operation row");
        row.changeSelection(0, 1, false, false);
        type("Phase seed", "42");
        choose(true, "phase", -1);
        choose(false, "phase.ssproj", -1);
        var copy = (OperatorSystem2D) Core.getFunctionList().getSelectedItem();
        check(((PhaseDetourHologramOp) copy.getOpList().getFirst()).getPhaseSeed() == 42, "reopened seed");
        System.out.println("PASS phase seed entered just before Save");
    }

    private static void preview() throws Exception {
        action("New 1D Function from Real and Imaginary Parts").doClick(0);
        select("Binomial Noise");
        enter("Trials", "100");
        enter("Mean", "50");
        var source = (Function1D) Core.getFunctionList().getSelectedItem();
        type("Trials", "20");
        click("FFT");
        check(Arrays.stream(source.getReal()).allMatch(v -> v == 20), "commit before FFT");
        choose(true, "fft", -1);
        choose(false, "fft.ssproj", -1);
        var copy = (Function1D) Core.getFunctionList().getSelectedItem();
        check(copy != source && Arrays.stream(copy.getReal()).allMatch(v -> v == 20), "reopened FFT source");
        System.out.println("PASS immediate FFT and reopened source");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            trials();
            scale();
            phaseSeed();
            preview();
        });
    }
}
