package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.ConstantFunctionTerm1D;
import signals.functionterm.ConstantFunctionTerm2D;
import signals.operation.*;

class CalculusWorkflowTest extends MathAuditSupport {
    private static OperatorSystem chain(boolean image, FunctionProducer input, UnaryOperation op) {
        if (image) return unary(input, op);
        var ops = new ArrayList<Operation>(List.of(op));
        return new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                new ArrayList<>(List.of(input)), ops);
    }

    private static Function constant(boolean image, boolean centered) {
        if (!image) {
            var term = (ConstantFunctionTerm1D)new ConstantFunctionTerm1D().getDefaultInstance();
            term.setAmplitude(.05);
            return FunctionFactory.createFunction1D(term, 32, centered, "level");
        }
        var term = (ConstantFunctionTerm2D)new ConstantFunctionTerm2D().getDefaultInstance();
        term.setAmplitude(.05);
        var part = new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
        return new RealImagFunction2D(part, part, "level", 17, 13, centered);
    }

    @ParameterizedTest
    @CsvSource({"false,true,true", "false,false,true", "true,true,true", "true,true,false",
                "true,false,true", "true,false,false"})
    void theTenthSampleReachesTheDefaultThresholdBeforeAndAfterReopen(
            boolean image, boolean centered, boolean horizontal, @TempDir Path dir) throws Exception {
        var source = constant(image, centered);
        var sum = image ? (UnaryOperation)new IntegralOp2D().getDefaultInstance()
                : (UnaryOperation)new IntegralOp1D().getDefaultInstance();
        if (image) ((IntegralOp2D)sum).setXDirection(horizontal);
        var totals = chain(image, source, sum);
        var mask = chain(image, totals, new ThresholdOp(new ParameterBlock()));
        var file = dir.resolve("level.ssproj").toFile();
        ProjectIO.output(file, mask).save();
        for (var system : List.of(mask, (OperatorSystem)ProjectIO.open(file).getLast())) {
            var values = system.getInputList().getFirst().getFunction();
            var result = system.getFunction();
            assertEquals(centered, result.isZeroCentered());
            for (int k = 0; k < result.getReal().length; k++) {
                int count = !image ? k + 1 : horizontal ? k % 17 + 1 : 13 - k / 17;
                if (count == 10) assertEquals(.5, values.getReal()[k]);
                assertEquals(count >= 10 ? 1 : 0, result.getReal()[k]);
                assertEquals(image && count >= 10 ? 1 : 0, result.getImaginary()[k]);
            }
        }
    }

    private static JRadioButton choice(Container panel, String label) {
        for (var child : panel.getComponents()) {
            if (child instanceof JRadioButton button && label.equals(button.getText())) return button;
            if (child instanceof Container nested) {
                var match = choice(nested, label);
                if (match != null) return match;
            }
        }
        return null;
    }

    @Test void rowsThenColumnsSumTheLowerLeftRectangleAndRememberEachDirection(@TempDir Path dir)
            throws Exception {
        var r = new double[]{4,5,6, 1,2,3};
        var j = new double[]{1,0,1, 2,3,0};
        var source = FunctionFactory.createFunction2D(r.clone(), j.clone(), true, "grid", 3, 2);
        var row = (IntegralOp2D)new IntegralOp2D().getDefaultInstance();
        var column = (IntegralOp2D)new IntegralOp2D().getDefaultInstance();
        var derivative = (DerivativeOp2D)new DerivativeOp2D().getDefaultInstance();
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(choice(row.getOptionsInterface(), "X-Direction").isSelected());
            for (var op : List.of(column, derivative)) {
                var y = choice(op.getOptionsInterface(), "Y-Direction");
                assertTrue(y.isFocusable());
                y.doClick(0);
                assertFalse(((Directional2DOperation)op).isXDirection());
            }
        });
        var diff = derivative.create(source);
        assertImage(diff, new double[]{3,3,3, 0,0,0}, new double[]{-1,-3,1, 0,0,0}, 3, 2, true);
        assertEquals("Derivative [Y, backward, bottom edge zero](grid)", diff.getLongDescriptor());
        derivative.setXDirection(true);
        assertEquals("Derivative [X, backward, left edge zero](grid)", derivative.create(source).getCompactDescriptor());
        var graph = unary(unary(source, row), column);
        var file = dir.resolve("sat.ssproj").toFile();
        ProjectIO.output(file, graph).save();
        var opened = (OperatorSystem2D)ProjectIO.open(file).getLast();
        var first = (OperatorSystem2D)opened.getInputList().getFirst();
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(choice(first.getOpList().getFirst().getOptionsInterface(), "X-Direction").isSelected());
            assertTrue(choice(opened.getOpList().getFirst().getOptionsInterface(), "Y-Direction").isSelected());
        });
        assertImage(first.getFunction(), new double[]{4,9,15, 1,3,6}, new double[]{1,1,2, 2,5,5}, 3, 2, true);
        assertImage(opened.getFunction(), new double[]{5,12,21, 1,3,6}, new double[]{3,6,7, 2,5,5}, 3, 2, true);
        assertEquals("Integral [Y, bottom to top](Integral [X, left to right](grid))",
                opened.getFunction().getCompactDescriptor());
        assertImage(source, r, j, 3, 2, true);
    }

    @Test void helpAndResultNamesDistinguishFirstDifferenceAndRunningSum() throws Exception {
        var r = new double[]{2,5,1,4};
        var input = FunctionFactory.createFunction1D(r, new double[4], false, "lesson");
        var derivative = new DerivativeOp1D(new ParameterBlock());
        var integral = new IntegralOp1D(new ParameterBlock());
        var differences = derivative.create(input);
        var totals = integral.create(input);
        assertEquals("Derivative [backward, first sample zero](lesson)", differences.getCompactDescriptor());
        assertEquals("Integral [inclusive running sum](lesson)", totals.getCompactDescriptor());
        assertArrayEquals(new double[]{0,3,-4,3}, differences.getReal());
        assertArrayEquals(new double[]{2,7,8,12}, totals.getReal());
        assertArrayEquals(new double[]{0,3,-1,2}, integral.create(differences).getReal());
        assertArrayEquals(new double[]{0,5,1,4}, derivative.create(totals).getReal());
        for (var op : List.of(derivative, integral, new DerivativeOp2D(), new IntegralOp2D())) {
            var kit = new HTMLEditorKit();
            var doc = kit.createDefaultDocument();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(op.getTypeModel().getDocPath()),
                    StandardCharsets.UTF_8)) {
                kit.read(reader, doc, 0);
            }
            String text = doc.getText(0, doc.getLength()).replaceAll("\\s+", " ");
            for (String clue : List.of("2, 5, 1, 4", "X-Direction", "Y-Direction", "Chirplet"))
                assertTrue(text.contains(clue), text);
            assertTrue(text.contains(op instanceof DerivativeOp1D || op instanceof DerivativeOp2D
                    ? "0, 3, −4, 3" : "2, 7, 8, 12"), text);
        }
    }
}
