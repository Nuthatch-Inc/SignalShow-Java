package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.DataFunctionTerm2D;
import signals.operation.AutoCorrelateOp;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;

class ImageCorrelationReuseTest extends MathAuditSupport {
    // Accumulate each pair at the sum of its positions, or the difference for correlation.
    private static void check(Function out, double[] ar, double[] ai, double[] br, double[] bi,
                              int w, int h, boolean centered, boolean correlate) {
        int sign = correlate ? -1 : 1;
        double[] r = new double[w * h], j = new double[w * h];
        for (int a = 0; a < r.length; a++) for (int b = 0; b < r.length; b++) {
            int dx = x(a % w, w, centered) + sign * x(b % w, w, centered);
            int dy = y(a / w, h, centered) + sign * y(b / w, h, centered);
            int k = index(dx, dy, w, h, centered);
            r[k] += ar[a] * br[b] - sign * ai[a] * bi[b];
            j[k] += ai[a] * br[b] + sign * ar[a] * bi[b];
        }
        if (h == 1) {
            assertInstanceOf(Function1D.class, out);
            assertEquals(centered, out.isZeroCentered());
            assertArrayEquals(r, out.getReal(), 1e-9);
            assertArrayEquals(j, out.getImaginary(), 1e-9);
        } else {
            assertImage(out, r, j, w, h, centered);
        }
    }

    @ParameterizedTest
    @CsvSource({"5,7,true", "5,7,false", "6,5,true", "6,5,false", "8,4,true", "8,4,false",
            "2,8,true", "2,8,false", "9,1,true", "9,1,false", "16,1,true", "16,1,false"})
    void allThreeOperationsOwnTheirOutputs(int w, int h, boolean centered) {
        double[] r = new double[w * h], j = new double[w * h];
        for (int k = 0; k < r.length; k++) {
            r[k] = k % 7 - 3.25;
            j[k] = (k * 3) % 5 - 1.75;
        }
        Function a = h == 1 ? FunctionFactory.createFunction1D(r.clone(), j.clone(), centered, "sample")
                : image(r, j, w, h, centered);
        var auto = new AutoCorrelateOp(new ParameterBlock()).create(a);
        var corr = new CorrelateOp(new ParameterBlock()).create(a, a);
        var conv = new ConvolveOp(new ParameterBlock()).create(a, a);
        check(auto, r, j, r, j, w, h, centered, true);
        check(corr, r, j, r, j, w, h, centered, true);
        check(conv, r, j, r, j, w, h, centered, false);
        for (var out : List.of(auto, corr, conv)) {
            assertNotSame(a.getReal(), out.getReal());
            assertNotSame(a.getImaginary(), out.getImaginary());
        }
        assertArrayEquals(r, a.getReal());
        assertArrayEquals(j, a.getImaginary());
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void oneSharedChannelStillNeedsTwoSpectra(boolean sharedReal) {
        double[] ar = {1, 2, 0, -1, .25, 3}, ai = {0, -1, .5, 2, -3, 1};
        double[] other = {4, 0, .5, 1, 1, 0};
        double[] br = sharedReal ? ar : other, bi = sharedReal ? other : ai;
        var a = FunctionFactory.createFunction2D(ar, ai, true, "a", 3, 2);
        var b = FunctionFactory.createFunction2D(br, bi, true, "b", 3, 2);
        assertEquals(sharedReal, a.getReal() == b.getReal());
        assertEquals(!sharedReal, a.getImaginary() == b.getImaginary());
        check(new CorrelateOp(new ParameterBlock()).create(a, b), ar, ai, br, bi, 3, 2, true, true);
        check(new ConvolveOp(new ParameterBlock()).create(a, b), ar, ai, br, bi, 3, 2, true, false);
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void reusingAnEditedLinkRecomputesWithoutChangingThePreviousResult(boolean correlate,
                                                                        @TempDir Path dir) throws Exception {
        double[] r = {1, 2, 0, -1, .25, 3}, j = {0, -1, .5, 2, -3, 1};
        var source = image(r, j, 3, 2, false);
        Operation op = correlate ? new CorrelateOp(new ParameterBlock()) : new ConvolveOp(new ParameterBlock());
        var ops = new ArrayList<>(List.of(op));
        int f = CombineOpsRule.FUNCTION;
        var rule = new CombineOpsRule(new int[]{f, op.getPriority(), f}, ops);
        var graph = new OperatorSystem2D(rule, new ArrayList<>(List.of(source, source)), ops);
        var project = dir.resolve("linked.ssproj").toFile();
        ProjectIO.output(project, graph).save();
        var reopened = ProjectIO.open(project);
        var edited = (Function2D) reopened.getFirst();
        var root = (OperatorSystem) reopened.getLast();
        assertSame(edited, root.getInputList().get(0));
        assertSame(edited, root.getInputList().get(1));
        var first = root.getFunction();
        assertSame(first, root.getFunction());
        ((DataFunctionTerm2D) edited.getPartA().getTermsList().getFirst()).getOriginalData()[1] = -5;
        edited.freeMemory();
        edited.modifyID();
        double[] updated = r.clone();
        updated[1] = -5;
        check(root.getFunction(), updated, j, updated, j, 3, 2, false, correlate);
        check(first, r, j, r, j, 3, 2, false, correlate);
        assertImage(edited, updated, j, 3, 2, false);
    }
}
