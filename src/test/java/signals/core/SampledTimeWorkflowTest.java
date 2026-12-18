package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineOpsRule.FUNCTION;

import java.awt.Component;
import java.awt.Container;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.Borders;
import signals.gui.ModeSelector;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.io.ComplexIO;
import signals.operation.*;

class SampledTimeWorkflowTest extends MathAuditSupport {
    private static final double[] RE = {0, 1, 4, 1, 0}, IM = {0, 2, -1, 2, 0};

    private static OperatorSystem1D link(Operation op, FunctionProducer... sources) {
        var operations = new ArrayList<>(List.of(op));
        int[] rule = sources.length == 1 ? new int[]{op.getPriority(), FUNCTION}
                : new int[]{FUNCTION, op.getPriority(), FUNCTION};
        return new OperatorSystem1D(new CombineOpsRule(rule, operations),
                new ArrayList<>(List.of(sources)), operations);
    }

    @ParameterizedTest
    @CsvSource({"32,true","32,false","95,true","95,false","96,true","96,false"})
    void editedProfilesStayLinkedThroughReversalAndAPeriodicFilter(int n, boolean centered,
            @TempDir Path dir) throws Exception {
        var file = dir.resolve("source.txt").toFile();
        ComplexIO.write(file, FunctionFactory.createFunction1D(RE.clone(), IM.clone(), centered, "five points"));
        var source = (Function1D) ComplexIO.read(file);
        source.setDimension(n);
        var shift = new TranslateOp1D(null);
        shift.setShiftAmount(-5);
        shift.setWrapAround(true);
        var reversed = link(new ReverseOp1D(null), link(shift, source));
        double[] r = new double[n], i = new double[n];
        int tap = index(2, 0, n, 1, centered);
        r[tap] = 1;
        i[tap] = -2;
        var filter = FunctionFactory.createFunction1D(r, i, centered, "single tap");
        var signs = link(new SignumOp(), link(new ConvolveOp(null), reversed, filter));
        assertNotNull(signs.getFunction()); // Populate the linked result before the first edit.
        edit(source, "2");
        verify(signs, n, centered, 2);
        var project = dir.resolve("time.ssproj").toFile();
        ProjectIO.output(project, signs).save();
        var graph = ProjectIO.open(project);
        var restored = (OperatorSystem1D) graph.getLast();
        verify(restored, n, centered, 2);
        edit((Function1D) graph.getFirst(), "0.5");
        verify(restored, n, centered, .5);
        verify(signs, n, centered, 2);
    }

    private static void edit(Function1D source, String scale) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var core = Core.get();
            var borders = core.borders;
            var generators = core.dataGeneratorCollections;
            core.borders = new Borders();
            core.dataGeneratorCollections = new DataGeneratorCollections();
            var editor = new ReImFunction1DToolBar(source) {
                @Override public void setContent(Component c, String tab) { content = c; }
                @Override protected void refreshLibrary() {}
                void setProfile() {
                    find(content, ModeSelector.class, "").setSelectedItem("scale by factor");
                    find(content, ParameterEditor.class, "x₀").setText("3.5");
                    find(content, ParameterEditor.class, "Scale").setText(scale);
                }
            };
            try {
                editor.editPartA();
                editor.setProfile();
                editor.editPartB();
                editor.setProfile();
            } finally {
                editor.deconstruct();
                core.borders = borders;
                core.dataGeneratorCollections = generators;
            }
        });
    }

    private static <T> T find(Component c, Class<T> type, String label) {
        if (type.isInstance(c) && (label.isEmpty() || c.getAccessibleContext().getAccessibleName().startsWith(label)))
            return type.cast(c);
        if (c instanceof Container panel) for (Component child : panel.getComponents()) {
            T found = find(child, type, label);
            if (found != null) return found;
        }
        return null;
    }

    private static void verify(OperatorSystem signs, int n, boolean centered, double factor) {
        var out = signs.getInputList().getFirst().getFunction();
        var sign = signs.getFunction();
        var axis = new SourceData1D(out, Constants.Part.REAL_PART).getIndices1D();
        int zero = centered ? n / 2 : 0;
        for (int k = 0; k < n; k++) {
            int x = k - zero;
            assertEquals(x, axis[k]);
            // Move left by 5, reflect at zero and convolve with (1-2i) at x=2.
            // The original coordinate is -(x-2)+5, reduced to this grid.
            int original = Math.floorMod(7 - x + zero, n) - zero;
            double a = 0, b = 0;
            for (int j = 0; j < RE.length; j++) {
                double d = (original - 3.5) / factor - (j - (centered ? 2 : 0));
                a += RE[j] * Math.max(0, 1 - Math.abs(d));
                b += IM[j] * Math.max(0, 1 - Math.abs(d));
            }
            double re = a + 2 * b, im = b - 2 * a;
            assertEquals(Math.signum(re), sign.getReal()[k], 0.0);
            assertEquals(Math.signum(im), sign.getImaginary()[k], 0.0);
            assertEquals(re, out.getReal()[k], 1e-12);
            assertEquals(im, out.getImaginary()[k], 1e-12);
        }
    }

    @Test void reverseHelpExplainsTheFixedOriginAndOddEndpoints() throws Exception {
        var op = new ReverseOp1D(null);
        var kit = new HTMLEditorKit();
        var doc = kit.createDefaultDocument();
        String path = op.getTypeModel().getDocPath();
        assertEquals(path, new ReverseOp2D(null).getTypeModel().getDocPath());
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
            kit.read(reader, doc, 0);
        }
        String text = doc.getText(0, doc.getLength()).replaceAll("\\s+", " ");
        for (String example : List.of("position 0", "1, 4, 3, 2", "5, 4, 3, 2, 1", "1, 5, 4, 3, 2"))
            assertTrue(text.contains(example), text);
    }
}
