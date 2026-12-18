import java.awt.Rectangle;
import javax.swing.*;
import signals.core.*;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;
import signals.operation.FourierTransformOp;
import signals.operation.Transforms;

/** Follow the two FFT examples through Plot, Copy Result and project reopening. */
public class FourierDesktopCheck extends WaveDesktopCheck {
    static final String[] SCALES = {"Divide by √N", "No Normalization", "Divide by N"};
    static final int[] OPTIONS = {Transforms.NORMALIZE_ROOT_N, Transforms.NORMALIZE_NONE, Transforms.NORMALIZE_N};

    static Function tone(int w, int h) {
        double[] real = new double[w*h], imag = new double[real.length];
        for (int k = 0; k < real.length; k++) {
            int x = k % w - w/2, y = h-1-k/w-h/2;
            double turns = x / 4.0 - (double)y/h;
            real[k] = Math.cos(2*Math.PI*turns);
            imag[k] = Math.sin(2*Math.PI*turns);
        }
        return h == 1 ? FunctionFactory.createFunction1D(real, imag, true, "tone")
                : FunctionFactory.createFunction2D(real, imag, true, "tone", w, h);
    }

    static void verify(Function f, int w, int h, boolean inverse, int choice) {
        int n = w*h;
        int fx = inverse ? -w/4 : w/4, fy = h==1 ? 0 : inverse ? 1 : -1;
        int peak = (h - 1 - (h/2 + fy))*w + fx + w/2;
        double height = choice == 0 ? Math.sqrt(n) : choice == 1 ? n : 1;
        for (int k=0; k<n; k++) {
            check(Math.abs(f.getReal()[k] - (k==peak ? height : 0)) < 1e-10
                    && Math.abs(f.getImaginary()[k]) < 1e-10, "bin " + k);
        }
        String label = (inverse ? "Inverse FFT" : "FFT") + " ["
                + (choice == 1 ? SCALES[choice] : SCALES[choice].replace("N", Integer.toString(n))) + "](tone)";
        check(label.equals(f.getLongDescriptor()), "expected " + label + ", got " + f.getLongDescriptor());
    }

    static void plot(String tab, String expected) {
        click(tab);
        Core.getFrame().validate();
        var text = visible(Core.getFrame(), JTextArea.class, t -> expected.equals(t.getText()));
        check(text != null && text.getVisibleRect().width > 80 && text.getVisibleRect().height > 0,
                "missing on " + tab + " " + expected);
    }

    static void example(int w, int h) {
        int n = w*h;
        var f = Core.getFrame();
        f.setSize(800, 600);
        Core.addToMainList(tone(w, h));
        action(h == 1 ? "New 1D Mathematical System" : "New 2D Mathematical System").doClick(0);
        click("Choose a unary operation");
        f.validate();
        var system = (OperatorSystem) Core.getFunctionList().getSelectedItem();
        var op = (FourierTransformOp) system.getOpList().getFirst();
        var picker = visible(f, DataGeneratorSelectorPanel.class, c -> true);
        checkLesson(picker, "Normalization");
        check(!op.isInverse() && op.getNormalization() == Transforms.NORMALIZE_ROOT_N, "defaults");
        for (boolean inverse : new boolean[]{false, true}) {
            if (inverse) click("inverse");
            for (int j=0;j<SCALES.length;j++) {
                int index = j;
                var button = visible(f, JRadioButton.class, b -> SCALES[index].equals(b.getText()));
                check(button != null && button.getVisibleRect().equals(new Rectangle(button.getSize())),
                        "cropped " + SCALES[j]);
                if (!button.isSelected()) button.doClick(0);
                check(op.isInverse() == inverse && op.getNormalization() == OPTIONS[j], "settings");
                verify(system.getFunction(), w, h, inverse, j);
            }
        }
        String label = "Inverse FFT [Divide by " + n + "](tone)";
        plot("Plot of Result", label);
        plot("FFT of Result", "FFT [Divide by √" + n + "](" + label + ")");
        String filename = "transform" + n;
        choose(true, filename, -1);
        choose(false, filename + ".ssproj", -1);
        var restored = (OperatorSystem) Core.getFunctionList().getSelectedItem();
        check(restored != system, "reopened a separate calculation");
        verify(restored.getFunction(), w, h, true, 2);
        click("Edit System");
        click("Copy Result to Library");
        var copy = (Function) Core.getFunctionList().getSelectedItem();
        verify(copy, w, h, true, 2);
        check(copy.getReal() != restored.getFunction().getReal(), "independent samples");
        choose(true, filename + "copy", -1);
        choose(false, filename + "copy.ssproj", -1);
        var reopened = (Function) Core.getFunctionList().getSelectedItem();
        check(reopened != copy, "separate sampled file");
        verify(reopened, w, h, true, 2);
        System.out.println("PASS " + w + " × " + h + " forward and inverse, three scales, both plots, editable and sampled reopen");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            example(32, 1);
            example(16, 8);
        });
    }
}
