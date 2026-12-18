import javax.swing.*;
import signals.core.*;
import signals.gui.HorizontalThumbnailList;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Follow a half-sample delay through a real plot, Help, saved settings and a second edit. */
public class DelayDesktopCheck extends WaveDesktopCheck {
    private static OperatorSystem open(double[] real) {
        var frame = Core.getFrame();
        Core.addToMainList(FunctionFactory.createFunction1D(real, new double[real.length], true, "input"));
        action("New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        frame.validate();
        var picker = visible(frame, DataGeneratorSelectorPanel.class, c -> true);
        picker.displayExactMatch("Fractional Delay");
        picker.selectFirst();
        frame.validate();
        checkLesson(picker, "negative delay");
        var field = visible(frame, ParameterEditor.class, c ->
                "Delay (samples)".equals(c.getAccessibleContext().getAccessibleName()));
        check(field != null && field.getValue().equals(.5), "delay field");
        var box = SwingUtilities.convertRectangle(field.getParent(), field.getBounds(), frame.getContentPane());
        check(box.getMaxX() <= frame.getContentPane().getWidth() && box.x >= 0
                && box.y >= 0 && box.getMaxY() <= frame.getContentPane().getHeight(), "delay field clipped");
        return (OperatorSystem) Core.getFunctionList().getSelectedItem();
    }

    private static void checkTone(OperatorSystem op, double delay) {
        var f = op.getFunction();
        for (int k = 0; k < 32; k++) {
            double value = Math.cos(Math.PI * (k - delay) / 4);
            check(Math.abs(f.getReal()[k] - value) < 2e-14 && Math.abs(f.getImaginary()[k]) < 2e-14,
                    "cosine " + k + " at delay " + delay);
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var frame = Core.getFrame();
            frame.setSize(800, 600);
            var cosine = new double[32];
            for (int k = 0; k < cosine.length; k++) cosine[k] = Math.cos(Math.PI * k / 4);
            var op = open(cosine);
            checkTone(op, .5);
            enter("Delay (samples)", "-2.75");
            checkTone(op, -2.75);
            click("Plot of Result");
            frame.validate();
            check(visible(frame, JTextArea.class, t ->
                    t.getText().contains("Fractional Delay") && t.getText().contains("wrap")) != null, "delay label");
            choose(true, "delayed", -1);
            choose(false, "delayed.ssproj", -1);
            var copy = (OperatorSystem) Core.getFunctionList().getSelectedItem();
            check(copy != op, "independent copy");
            checkTone(copy, -2.75);
            click("Edit System");
            frame.validate();
            visible(frame, HorizontalThumbnailList.class, c -> true).setSelected(1);
            enter("Delay (samples)", "1");
            checkTone(copy, 1);
            checkTone(op, -2.75);

            var nyquist = open(new double[]{1, -1, 1, -1}).getFunction();
            for (int k = 0; k < 4; k++) {
                check(nyquist.getReal()[k] == 0 && nyquist.getImaginary()[k] == (k % 2 == 0 ? 1 : -1),
                        "alternating tone " + k);
            }
        });
    }
}
