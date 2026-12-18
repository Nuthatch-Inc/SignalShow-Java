package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.DataFunctionTerm2D;
import signals.operation.ConvolveOp;
import signals.operation.FourierTransformOp;
import signals.operation.Transforms;

class MixedRadixWorkflowTest extends MathAuditSupport {
    @ParameterizedTest @ValueSource(ints = {12, 20, 28, 36, 44, 52, 60, 96, 320, 480, 768})
    void delayedImpulseAtCardinalPhasesIsExact(int n) {
        // Successive quarter turns of 2 - 3i, including zero and the Nyquist bin.
        int[] re = {2, 3, -2, -3}, im = {-3, 2, 3, -2};
        for (boolean centered : new boolean[]{false, true}) for (boolean inverse : new boolean[]{false, true}) {
            for (int delay : new int[]{0, 1, n / 4, n / 2}) {
                double[] a = new double[n], b = new double[n];
                int mark = index(delay, 0, n, 1, centered);
                a[mark] = re[0];
                b[mark] = im[0];
                var out = Transforms.computeFFT1D(a, b, centered, inverse, Transforms.NORMALIZE_NONE);
                for (int k = 0; k < n; k += delay == 1 ? n / 4 : 1) {
                    int quarter = Math.floorMod((inverse ? 1 : -1) * k * delay * 4 / n, 4);
                    int p = index(k, 0, n, 1, centered);
                    assertEquals(re[quarter], out[0][p]);
                    assertEquals(im[quarter], out[1][p]);
                }
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void circularShiftAndSpectrumFollowTheEditedImpulseAfterReopen(boolean centered, @TempDir Path dir)
            throws Exception {
        int w = 96, h = 60, n = w * h;
        double[] a = new double[n], b = new double[n], u = new double[n], v = new double[n];
        for (int p = 0; p < n; p++) {
            double angle = 2 * Math.PI * (3.0 * x(p % w, w, centered) / w - 5.0 * y(p / w, h, centered) / h);
            a[p] = Math.cos(angle);
            b[p] = Math.sin(angle);
        }
        int dx = 7, dy = -4, mark = index(dx, dy, w, h, centered);
        u[mark] = .5;
        v[mark] = -.75;
        var op = new ConvolveOp(new ParameterBlock());
        var ops = new ArrayList<Operation>(List.of(op));
        int f = CombineOpsRule.FUNCTION;
        var inputs = new ArrayList<FunctionProducer>(List.of(image(a, b, w, h, centered), image(u, v, w, h, centered)));
        var conv = new OperatorSystem2D(new CombineOpsRule(new int[]{f, op.getPriority(), f}, ops), inputs, ops);
        var graph = unary(conv, new FourierTransformOp(new ParameterBlock()));
        var file = dir.resolve("shifted.ssproj").toFile();
        ProjectIO.output(file, graph).save();
        var fft = (OperatorSystem2D) ProjectIO.open(file).getLast();
        var shift = (OperatorSystem2D) fft.getInputList().getFirst();
        var impulse = (Function2D) shift.getInputList().getLast();
        var first = fft.getFunction();
        for (double weight : new double[]{.5, -1}) {
            if (weight != u[mark]) {
                ((DataFunctionTerm2D) impulse.getPartA().getTermsList().getFirst()).getOriginalData()[mark] = weight;
                impulse.freeMemory();
                impulse.modifyID();
                assertNotSame(first, fft.getFunction());
            }
            var result = fft.getFunction();
            assertSame(result, fft.getFunction());
            var shifted = shift.getFunction();
            int bin = index(3, -5, w, h, centered);
            int phase = index(-dx, -dy, w, h, centered);
            for (int p = 0; p < n; p++) {
                int src = index(x(p % w, w, centered) - dx, y(p / w, h, centered) - dy, w, h, centered);
                assertEquals(weight * a[src] - v[mark] * b[src], shifted.getReal()[p], 1e-12);
                assertEquals(weight * b[src] + v[mark] * a[src], shifted.getImaginary()[p], 1e-12);
                double scale = p == bin ? Math.sqrt(n) : 0;
                assertEquals(scale * (weight * a[phase] - v[mark] * b[phase]), result.getReal()[p], 1e-10);
                assertEquals(scale * (weight * b[phase] + v[mark] * a[phase]), result.getImaginary()[p], 1e-10);
            }
        }
        assertArrayEquals(a, shift.getInputList().getFirst().getFunction().getReal());
        assertArrayEquals(b, shift.getInputList().getFirst().getFunction().getImaginary());
        assertArrayEquals(v, impulse.getImaginary());
    }
}
