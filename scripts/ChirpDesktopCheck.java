import java.util.Arrays;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Open the complex chirp editors, link Signum and verify a new copy from disk. */
public class ChirpDesktopCheck extends WaveDesktopCheck {
    private static Function create(boolean image) {
        action(image ? "New 2D Complex Chirp" : "New 1D Complex Chirp").doClick(0);
        var f = (Function) Core.getFunctionList().getSelectedItem();
        check(f.isZeroCentered(), "origin");
        Core.getFrame().validate();
        checkLesson(Core.getFrame(), "Both channels are symmetric");
        click("Edit Imaginary Part");
        return f;
    }

    private static OperatorSystem signs(boolean image) {
        click("Plot");
        action(image ? "New 2D Mathematical System" : "New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        var frame = Core.getFrame();
        frame.validate();
        var picker = visible(frame, DataGeneratorSelectorPanel.class, c -> true);
        picker.displayExactMatch("Signum");
        picker.selectFirst();
        return (OperatorSystem) Core.getFunctionList().getSelectedItem();
    }

    private static OperatorSystem reopen(OperatorSystem signs, String name) {
        choose(true, name, -1);
        choose(false, name + ".ssproj", -1);
        var reopened = (OperatorSystem) Core.getFunctionList().getSelectedItem();
        check(reopened != signs, "reopen " + name);
        return reopened;
    }

    private static void alternating(Function f) {
        check(f.getReal().length == 256, "length");
        for (int k = 0; k < 256; k++) {
            check(f.getReal()[k] == (k % 2 == 0 ? 1 : -1) && f.getImaginary()[k] == 0, "width 1 at " + k);
        }
    }

    private static void checkField(String name, double value) {
        Core.getFrame().validate();
        var field = visible(Core.getFrame(), ParameterEditor.class,
                p -> String.valueOf(p.getAccessibleContext().getAccessibleName()).startsWith(name));
        check(field != null && ((Number) field.getValue()).doubleValue() == value, "changed " + name);
    }

    private static void curve() throws Exception {
        var f = create(false);
        enter("α", "1");
        alternating(f);
        enter("n", "8");
        alternating(f);
        var op = signs(false);
        alternating(op.getFunction());
        alternating(reopen(op, "line").getFunction());

        f = create(false);
        enter("A₀", "2");
        enter("x₀", "0.5");
        enter("α", "3.5");
        enter("ϕ₀", "-90");
        enter("n", "3");
        click("Edit Real Part");
        checkField("A₀", 2);
        checkField("x₀", .5);
        checkField("α", 3.5);
        checkField("ϕ₀", -90);
        checkField("n", 3);
        for (int x : new int[]{-3, 4}) {
            check(f.getReal()[128 + x] == 0 && f.getImaginary()[128 + x] == 2, "translated " + x);
        }
    }

    private static void radial(Function image) {
        check(image.getReal().length == 64 * 32, "shape");
        int[] samples = {1, 0, -1, 0};
        for (int y = -16; y < 16; y++) for (int x = -32; x < 32; x++) {
            // Image rows run downward from y = 15 to y = −16.
            int k = (15 - y) * 64 + x + 32;
            int radiusSquared = x*x + y*y;
            if (radiusSquared % 32 != 0) continue;
            int q = radiusSquared / 32 % 4;
            check(image.getReal()[k] == samples[q] && image.getImaginary()[k] == samples[(q + 3) % 4],
                    "quadrant at " + x + ", " + y);
        }
    }

    private static void image() throws Exception {
        var f = create(true);
        enter("α", "8");
        radial(f);
        var op = signs(true);
        radial(op.getFunction());
        radial(reopen(op, "radial").getFunction());
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            var sizes = Arrays.asList(options.getAvailableDimensions());
            options.setDimensionIndex1D(sizes.indexOf(256));
            options.setDimensionXIndex2D(sizes.indexOf(64));
            options.setDimensionYIndex2D(sizes.indexOf(32));
            curve();
            image();
        });
    }
}
