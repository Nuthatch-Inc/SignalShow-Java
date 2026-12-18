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

    private static void rejectPartial(JFormattedTextField field, String name, Runnable action) {
        int count = Core.getFunctionList().getListSize();
        String[] message = {null};
        var prompt = new Timer(25, e -> {
            for (var w : java.awt.Window.getWindows()) {
                if (!(w instanceof JDialog dialog) || !dialog.isShowing()) continue;
                var notice = find(dialog, JOptionPane.class);
                if (notice != null && name.equals(dialog.getTitle())) {
                    message[0] = String.valueOf(notice.getMessage());
                    notice.setValue(JOptionPane.OK_OPTION);
                } else if (dialog instanceof signals.gui.SaveFunctionDialog) {
                    button(dialog, "Cancel").doClick(0);
                }
            }
        });
        prompt.start();
        try { action.run(); } finally { prompt.stop(); }
        check(message[0] != null && message[0].contains("Imaginary"), name + " warning");
        waitForFocus(field);
        check(count == Core.getFunctionList().getListSize() && field.getText().endsWith("e"),
                name + " kept the pending entry");
    }

    private static void scale() throws Exception {
        action("New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        select("Scale");
        var file = home.resolve("scale.ssproj");
        choose(true, "scale", -1);
        byte[] before = Files.readAllBytes(file);
        var field = type("Imaginary (b)", "-4.25e");
        rejectPartial(field, "Cannot Duplicate", () -> click("Duplicate"));
        for (var title : List.of("Export Complex Samples…", "Export Function as Data or Image…")) {
            rejectPartial(field, "Cannot Export Samples", () -> action(title).doClick(0));
        }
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

    private static void verifyCopyAndExport(Function1D original) throws Exception {
        var file = home.resolve("samples_REAL_PART.txt");
        var imaginary = home.resolve("samples_IMAGINARY_PART.txt");
        Files.writeString(file, "keep");
        var field = type("Trials", "10");
        ExportDesktopCheck.export("samples", ".txt", true);
        waitForFocus(field);
        check(field.getText().equals("10") && ((Number)field.getValue()).intValue() == 20,
                "declined replacement should not commit trial count");
        check("keep".equals(Files.readString(file)) && !Files.exists(imaginary), "declined paired export");
        ExportDesktopCheck.export("accepted", ".txt", false);
        double[] values = signals.io.TextImport.read1D(home.resolve("accepted_REAL_PART.txt").toFile());
        check(values.length == original.getReal().length && Arrays.stream(values).allMatch(v -> v == 10),
                "paired real samples");
        type("Trials", "5");
        click("Duplicate");
        var copy = (Function1D) Core.getFunctionList().getSelectedItem();
        check(copy != original && Arrays.stream(copy.getReal()).allMatch(v -> v == 5), "duplicated trials");
        System.out.println("PASS decline paired replacement, retry and duplicate with uncommitted trials");
    }

    private static void verifyPhaseExport(OperatorSystem2D system) throws Exception {
        var path = home.resolve("seed.txt");
        var submit = new Timer(25, e -> {
            for (var w : java.awt.Window.getWindows()) {
                if (!(w instanceof signals.gui.SaveComplexDialog dialog) || !w.isShowing()) continue;
                ((Timer)e.getSource()).stop();
                find(dialog, JTextField.class).setText(path.toString());
                button(dialog, "Export").doClick(0);
            }
        });
        var before = system.getFunction().getReal().clone();
        type("Phase seed", "42");
        submit.start();
        try { action("Export Complex Samples…").doClick(0); } finally { submit.stop(); }
        var samples = signals.io.ComplexIO.read(path.toFile());
        var updated = system.getFunction();
        check(!Arrays.equals(before, updated.getReal()), "seed edit changed the hologram");
        check(Arrays.equals(samples.getReal(), updated.getReal()) &&
                Arrays.equals(samples.getImaginary(), updated.getImaginary()), "exported the new hologram");
        type("Phase seed", "9");
        click("Duplicate");
        var copy = (OperatorSystem2D) Core.getFunctionList().getSelectedItem();
        check(copy != system && ((PhaseDetourHologramOp)copy.getOpList().getFirst()).getPhaseSeed() == 9,
                "duplicate seed");
        System.out.println("PASS complex export reads the new phase seed and Duplicate retains the next edit");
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
        Core.getFrame().validate();
        row = visible(Core.getFrame(), signals.gui.HorizontalThumbnailList.class, c -> c.getColumnCount() == 3);
        row.changeSelection(0, 1, false, false);
        type("Phase seed", "21").commitEdit();
        verifyPhaseExport(copy);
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
        verifyCopyAndExport(copy);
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
