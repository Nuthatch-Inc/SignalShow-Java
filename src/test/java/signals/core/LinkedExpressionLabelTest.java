package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineOpsRule.FUNCTION;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import signals.operation.DivideOp;
import signals.operation.MinusOp;
import signals.operation.PlusOp;
import signals.operation.TimesOp;

class LinkedExpressionLabelTest extends MathAuditSupport {
    private static Function sample(String name) {
        return FunctionFactory.createFunction1D(new double[]{3}, new double[]{4}, false, name);
    }

    @Test void namesDescribeTheEvaluationTreeEvenInsideOneCalculation() {
        var product = new TimesOp(null);
        var difference = new MinusOp(null);
        var division = new DivideOp(null);
        var operations = new ArrayList<Operation>(List.of(product, difference, division));
        int[] tokens = {FUNCTION, product.getPriority(), FUNCTION, difference.getPriority(),
                FUNCTION, division.getPriority(), FUNCTION};
        var rule = new CombineOpsRule(tokens, operations);
        var inputs = new ArrayList<FunctionProducer>(List.of(sample("A"), sample("B"), sample("C"), sample("D")));
        var expression = new OperatorSystem1D(rule, inputs, operations);
        assertEquals("Difference - (3 operations)", expression.getCompactDescriptor());
        assertNull(expression.output, "Measuring a library label must not evaluate the operation");
        assertEquals("(A x B) - (C / D)", expression.getFunction().getLongDescriptor());
        var denominator = new PlusOp(null).create(sample("B"), sample("C"));
        assertEquals("A / (B + C)", division.create(sample("A"), denominator).getLongDescriptor());
    }

    @Test void savedSampleNamesStayIntactWhenGroupedAsOperands(@TempDir Path dir) throws Exception {
        var file = dir.resolve("earlier.ssproj").toFile();
        ProjectIO.output(file, sample("A + B")).save();
        var existing = ProjectIO.open(file).getFirst().getFunction();
        var other = sample("C × D");
        var difference = new MinusOp(null).create(other, existing);
        assertEquals("(C × D) - (A + B)", difference.getLongDescriptor());
        assertEquals("A + B", existing.getLongDescriptor());
        assertEquals("C × D", other.getLongDescriptor());
    }

    @Test void longSourceNamesSurvivePassThroughAndReopening(@TempDir Path dir) throws Exception {
        String title = "𝄞".repeat(2100) + " A + B";
        var source = sample(title);
        source.setDescriptor(title);
        var operations = new ArrayList<Operation>();
        var pass = new OperatorSystem1D(new CombineOpsRule(new int[]{FUNCTION}, operations),
                new ArrayList<>(List.of(source)), operations);
        assertEquals("Linked input (" + "𝄞".repeat(32) + "…)", pass.getCompactDescriptor());
        assertSame(source, pass.getFunction());
        var file = dir.resolve("explicit.ssproj").toFile();
        ProjectIO.output(file, pass).save();
        var copy = ProjectIO.open(file).getLast().getFunction();
        assertEquals(title, source.getDescriptor());
        assertEquals(title, copy.getDescriptor());
        assertEquals(title, copy.getLongDescriptor());
    }

    @Test void linkedBranchesStaySharedAfterProjectReopen(@TempDir Path dir) throws Exception {
        FunctionProducer root = sample("A");
        for (int i = 0; i < 17; i++) {
            var plus = new PlusOp(null);
            var operations = new ArrayList<Operation>(List.of(plus));
            root = new OperatorSystem1D(new CombineOpsRule(new int[]{FUNCTION, plus.getPriority(), FUNCTION},
                    operations), new ArrayList<>(List.of(root, root)), operations);
        }
        var file = dir.resolve("shared.ssproj").toFile();
        ProjectIO.output(file, root).save();
        var reopened = ProjectIO.open(file);
        assertEquals(18, reopened.size());
        for (int i = 1; i < reopened.size(); ++i) {
            var stage = (OperatorSystem) reopened.get(i);
            assertSame(reopened.get(i - 1), stage.getInputList().getFirst());
            assertSame(reopened.get(i - 1), stage.getInputList().getLast());
            assertTrue(stage.getCompactDescriptor().startsWith("Sum +"));
            assertNull(stage.output);
        }
        var result = reopened.getLast().getFunction();
        assertEquals(3 * 131072, result.getReal()[0]);
        assertEquals(4 * 131072, result.getImaginary()[0]);
        assertTrue(result.getCompactDescriptor().length() < 4096);
    }
}
