import java.awt.Window;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.*;
import signals.core.*;
import signals.gui.SaveFunctionDialog;
import signals.io.TextImport;

/** Exercise both component exporters through their real dialogs in a disposable home. */
public class ExportDesktopCheck extends WaveDesktopCheck {
    static void export(String name, String extension, boolean decline) {
        boolean[] sent = {false}, asked = {false};
        var prompts = new Timer(30, event -> {
            for (var w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                if ("Confirm Replacement".equals(d.getTitle())) {
                    asked[0] = true;
                    button(d, "Cancel").doClick(0);
                } else if ("Export Incomplete".equals(d.getTitle())) {
                    throw new AssertionError(find(d, JOptionPane.class).getMessage());
                }
            }
        });
        var submit = new Timer(30, event -> {
            for (var w : Window.getWindows()) if (w instanceof SaveFunctionDialog d && d.isShowing()) {
                ((Timer)event.getSource()).stop();
                var path = visible(d, JTextField.class, c -> true);
                path.setText(home.resolve(name).toString());
                var format = visible(d, JComboBox.class, c -> true);
                if (format != null) {
                    format.setSelectedItem(extension);
                    check(extension.equals(format.getSelectedItem()), "selected " + extension);
                }
                for (var part : Constants.Part.values()) {
                    var box = visible(d, JCheckBox.class, c -> Constants.partLabel(part).equals(c.getText()));
                    boolean select = part == Constants.Part.REAL_PART || part == Constants.Part.IMAGINARY_PART;
                    if (box.isSelected() != select) box.doClick(0);
                }
                var ok = button(d, "Export");
                check(ok.isEnabled(), "both channels selected");
                sent[0] = true;
                ok.doClick(0);
                if (decline && d.isShowing()) button(d, "Cancel").doClick(0);
                return;
            }
        });
        prompts.start();
        submit.start();
        try { action("Export Function as Data or Image…").doClick(0); }
        finally { submit.stop(); prompts.stop(); }
        check(sent[0] && asked[0] == decline, "replacement decision for " + name);
    }

    private static void text(boolean image) throws Exception {
        double[] real = {1.234, -23.456, 123.456, 1234.567, -0.125, 1.234e-7, -1.234e13, 9.876,
                1, 10, -0.0, 0.01, 1.0e7, 1.2e8, 123.555, 0};
        var imag = Arrays.stream(real).map(x -> -x).toArray();
        String name = image ? "Grid" : "Trace";
        Function input = image ? FunctionFactory.createFunction2D(real, imag, true, name, 4, 4)
                : FunctionFactory.createFunction1D(real, imag, true, name);
        Core.addToMainList(input);
        export(name, ".txt", false);
        var old = Locale.getDefault(Locale.Category.FORMAT);
        try {
            for (var locale : new Locale[]{Locale.US, Locale.GERMANY, Locale.ITALY, Locale.FRANCE,
                    Locale.forLanguageTag("es-ES")}) {
                Locale.setDefault(Locale.Category.FORMAT, locale);
                for (boolean second : new boolean[]{false, true}) {
                    var file = home.resolve(name + (second ? "_IMAGINARY_PART.txt" : "_REAL_PART.txt")).toFile();
                    var values = image ? TextImport.read2D(file).values() : TextImport.read1D(file);
                    check(Arrays.equals(second ? imag : real, values), "read " + file.getName() + " in " + locale);
                }
            }
        } finally { Locale.setDefault(Locale.Category.FORMAT, old); }
        System.out.println("PASS " + name + ", 32 values in five locales");
    }

    private static void complexReplacement() throws Exception {
        var path = home.resolve("Limits.txt");
        String original = "1D 4\ntrue\nPrior samples\n\n1 2 3 4\n\n\n0 0 0 0";
        Files.writeString(path, original);
        var source = signals.io.ComplexIO.read(path.toFile());
        Core.addToMainList(source);
        source.getImaginary()[2] = Double.NEGATIVE_INFINITY;
        for (boolean repair : new boolean[]{false, true}) {
            if (repair) source.getImaginary()[2] = -.125;
            boolean[] confirmed = {false};
            String[] warning = {null};
            var prompts = new Timer(25, event -> {
                for (var w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                    if ("Confirm Replacement".equals(d.getTitle())) {
                        confirmed[0] = true;
                        button(d, "Replace").doClick(0);
                    } else if ("Export Incomplete".equals(d.getTitle())) {
                        var error = find(d, JOptionPane.class);
                        warning[0] = String.valueOf(error.getMessage());
                        error.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            var submit = new Timer(25, event -> {
                for (var w : Window.getWindows()) if (w instanceof signals.gui.SaveComplexDialog d && d.isShowing()) {
                    ((Timer)event.getSource()).stop();
                    visible(d, JTextField.class, c -> true).setText(path.toString());
                    button(d, "Export").doClick(0);
                    if (d.isShowing()) button(d, "Cancel").doClick(0);
                    return;
                }
            });
            prompts.start();
            submit.start();
            try { action("Export Complex Samples…").doClick(0); }
            finally { submit.stop(); prompts.stop(); }
            check(confirmed[0], "replacement confirmation");
            if (repair) {
                check(warning[0] == null, "unexpected warning " + warning[0]);
                var restored = signals.io.ComplexIO.read(path.toFile());
                check(Arrays.equals(restored.getImaginary(), source.getImaginary()), "replacement on retry");
            } else {
                check(warning[0] != null && warning[0].contains("imaginary sample 3") &&
                        !warning[0].contains("filename"), "sample error " + warning[0]);
                check(Files.readString(path).equals(original), "file changed after failed export");
            }
        }
        System.out.println("PASS invalid imaginary sample, preserved file and corrected replacement");
    }

    private static void images() throws Exception {
        var input = FunctionFactory.createFunction2D(new double[]{-2,-1,-1,-2}, new double[]{0,1,1,0},
                true, "Pair", 2, 2);
        Core.addToMainList(input);
        var first = Files.writeString(home.resolve("Pair_REAL_PART.png"), "keep");
        var second = home.resolve("Pair_IMAGINARY_PART.png");
        export("Pair", ".png", true);
        check(Files.readString(first).equals("keep") && !Files.exists(second), "declined export");
        export("Fresh", ".png", false);
        var real = ImageIO.read(home.resolve("Fresh_REAL_PART.png").toFile());
        var imag = ImageIO.read(home.resolve("Fresh_IMAGINARY_PART.png").toFile());
        check(real.getRaster().getSample(1, 0, 0) == 85 && imag.getRaster().getSample(0, 0, 0) == 170,
                "shared intensity scale");
        System.out.println("PASS declined replacement, no second file and shared PNG range on retry");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            Core.getFrame().setSize(800, 600);
            text(false);
            text(true);
            images();
            complexReplacement();
        });
    }
}
