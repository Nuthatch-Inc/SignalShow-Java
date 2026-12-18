import java.util.Arrays;
import signals.core.*;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Trace exact zeros through editable sources, reciprocals, signs and project files. */
public class SincDesktopCheck extends WaveDesktopCheck {
    private static void select(String name, String topic) {
        var frame = Core.getFrame();
        frame.validate();
        var picker = visible(frame, DataGeneratorSelectorPanel.class, c -> true);
        check(picker != null, "missing picker for " + name);
        picker.displayExactMatch(name);
        picker.selectFirst();
        frame.validate();
        if (topic != null) checkLesson(picker, topic);
    }

    private static OperatorSystem apply(String name) {
        action("New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        select(name, null);
        return (OperatorSystem) Core.getFunctionList().getSelectedItem();
    }

    private static void verify(Function curve, int width, boolean squared, String operation) {
        var real = curve.getReal();
        check(curve.isZeroCentered() && real.length == 256, "centered 256 samples");
        int zeros = 0;
        for (int i = 0; i < real.length; i++) {
            int x = i - 128;
            double u = Math.PI * x / width;
            double y = x == 0 ? 1 : x % width == 0 ? 0 : Math.sin(u) / u;
            if (squared) y *= y;
            if (y == 0) zeros++;
            else if (operation.equals("Invert")) y = 1 / y;
            else if (operation.equals("Signum")) y = Math.signum(y);
            check((y == 0 ? real[i] == 0 : Math.abs(real[i] / y - 1) < 1e-12)
                    && curve.getImaginary()[i] == 0, operation + " at " + x + " gave " + real[i]);
        }
        check(zeros == 256 / width - 1, "wrong number of zeros");
    }

    private static void pulse(boolean squared) throws Exception {
        String name = squared ? "Sinc Squared" : "Sinc";
        action("New 1D Function from Real and Imaginary Parts").doClick(0);
        var input = (Function1D) Core.getFunctionList().getSelectedItem();
        select(name, squared ? "horizontal tangent" : "central lobe");
        verify(input, 16, squared, name);
        enter("b", "8");
        verify(input, 8, squared, name);
        enter("b", "16");
        click("Plot");
        var reciprocal = apply("Invert");
        verify(reciprocal.getFunction(), 16, squared, "Invert");
        var sign = apply("Signum");
        verify(sign.getFunction(), 16, squared, "Signum");
        String file = squared ? "squared" : "pulse";
        choose(true, file, -1);
        choose(false, file + ".ssproj", -1);
        var reopened = (OperatorSystem) Core.getFunctionList().getSelectedItem();
        check(reopened != sign, "reopened " + name);
        verify(reopened.getFunction(), 16, squared, "Signum");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(256));
            pulse(false);
            pulse(true);
        });
    }
}
