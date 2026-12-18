package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.AutoCorrelateOp;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;
import signals.operation.InvertOp;
import signals.operation.SignumOp;

class CircularSupportWorkflowTest extends MathAuditSupport {
    @ParameterizedTest @CsvSource({"31,true", "32,false"})
    void aSmallComplexTapSurvivesCancellation(int n, boolean centered) {
        double[] ones = new double[n], r = new double[n], i = new double[n];
        Arrays.fill(ones, 1);
        r[0] = i[0] = 1e16;
        r[1] = 1;
        i[1] = -1;
        r[2] = i[2] = -1e16;
        var source = signal(n, 1, centered, ones, new double[n]);
        var filter = signal(n, 1, centered, r, i);
        for (var op : List.of(new ConvolveOp(null), new CorrelateOp(null))) {
            var out = op.create(source, filter);
            assertArrayEquals(ones, out.getReal());
            for (double imag : out.getImaginary()) assertEquals(op instanceof ConvolveOp ? -1 : 1, imag);
        }
    }

    @ParameterizedTest
    @CsvSource({"95,1,true","96,1,false","17,13,true","16,12,false"})
    void wrappedWindowsAndCombSpacingsAlsoLeaveUnreachablePositions(int w, int h, boolean centered) {
        double[] r = new double[w * h], z = new double[w * h];
        for (int k = 0; k < r.length; k++) {
            int row = k / w, col = k % w;
            if ((col < w / 5 || col >= w - w / 5) && (h == 1 || row <= h / 5 || row >= h - h / 5 - 1)) {
                r[k] = 1 + (k % 3);
            }
        }
        var window = signal(w, h, centered, r, z);
        check(w, h, centered, window, window);
        if ((w & 1) == 0) {
            for (int k = 0; k < r.length; k++) r[k] = (k & 1) == 0 ? 1 + k * 0.125 : 0;
            var comb = signal(w, h, centered, r, z);
            check(w, h, centered, comb, comb);
        }
    }

    private static Function signal(int w, int h, boolean centered, double[] r, double[] j) {
        return h == 1 ? FunctionFactory.createFunction1D(r, j, centered, "samples")
                : image(r, j, w, h, centered);
    }

    // Read the contributing reference for each destination rather than
    // scattering pairs or using transformed samples. The real and imaginary
    // expectations can differ by many orders of magnitude.
    private static void check(int w, int h, boolean centered, Function a, Function b) {
        for (var op : List.of(new ConvolveOp(null), new CorrelateOp(null))) {
            boolean corr = op instanceof CorrelateOp;
            var out = op.create(a, b);
            var sign = new SignumOp().create(out);
            var inverse = new InvertOp(null).create(out);
            assertEquals(centered, out.isZeroCentered());
            double[] ar = a.getReal(), ai = a.getImaginary(), br = b.getReal(), bi = b.getImaginary();
            for (int k = 0; k < w * h; k++) {
                double real = 0, imag = 0;
                int u = x(k % w, w, centered), v = y(k / w, h, centered);
                for (int j = 0; j < w * h; j++) {
                    int dx = u - x(j % w, w, centered), dy = v - y(j / w, h, centered);
                    int t = index(corr ? -dx : dx, corr ? -dy : dy, w, h, centered);
                    double refI = corr ? -bi[t] : bi[t];
                    real += ar[j] * br[t] - ai[j] * refI;
                    imag += ai[j] * br[t] + ar[j] * refI;
                }
                String where = (corr ? "correlation" : "convolution") + " at (" + u + ", " + v + ")";
                assertEquals(real, out.getReal()[k], Math.abs(real) * 2e-12, where);
                assertEquals(imag, out.getImaginary()[k], Math.abs(imag) * 2e-12, where);
                assertEquals(Math.signum(real), sign.getReal()[k], where);
                assertEquals(Math.signum(imag), sign.getImaginary()[k], where);
                if (real == 0 && imag == 0) assertEquals(0, inverse.getMagnitude()[k], where);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"32,1,true","95,1,false","96,1,true","7,5,true","8,6,false","17,8,true","6,13,false"})
    void impulsesAndShortFiltersLeaveExactlyEmptyPositions(int w, int h, boolean centered) {
        int n = w * h;
        double[] ar = new double[n], ai = new double[n], br = new double[n], bi = new double[n];
        int p = index(2, 1, w, h, centered), q = index(3, -2, w, h, centered);
        ar[p] = 1;
        ai[p] = 2;
        br[q] = -2;
        bi[q] = -3;
        var a = signal(w, h, centered, ar, ai);
        var b = signal(w, h, centered, br, bi);
        check(w, h, centered, a, b);
        var impulse = new ConvolveOp(null).create(a, b);
        int at = index(5, -1, w, h, centered);
        assertEquals(4, impulse.getReal()[at]);
        assertEquals(-7, impulse.getImaginary()[at]);
        // A real tap and an arbitrarily weak imaginary tap are both genuine.
        br[(q + 1) % n] = 3;
        bi[(q + 2) % n] = 1e-75;
        b = signal(w, h, centered, br, bi);
        check(w, h, centered, a, b);
        check(w, h, centered, b, a);
        Arrays.fill(br, 0);
        Arrays.fill(bi, 0);
        check(w, h, centered, a, signal(w, h, centered, br, bi));
    }

    @ParameterizedTest
    @CsvSource({"32,1,true","95,1,false","96,1,true","7,5,true","8,6,false","17,8,true","6,13,false"})
    void realAndImaginaryInputsDoNotMaskWeakComponents(int w, int h, boolean centered) {
        int n = w * h;
        double[] a = new double[n], b = new double[n], weak = new double[n], other = new double[n];
        double[] zero = new double[n];
        for (int k = 0; k < n; k++) {
            a[k] = 2 + (k % 5) * .25;
            b[k] = 3 + (k % 3) * .25;
            weak[k] = 1e-19 * (1 + (k % 7) * .25);
            other[k] = 1e-21 * (1 + (k % 2) * .25);
        }
        for (var aMinor : List.of(zero, weak)) for (var bMinor : List.of(zero, other)) {
            for (boolean swapA : List.of(false, true)) for (boolean swapB : List.of(false, true)) {
                var left = signal(w, h, centered, swapA ? aMinor : a, swapA ? a : aMinor);
                var right = signal(w, h, centered, swapB ? bMinor : b, swapB ? b : bMinor);
                check(w, h, centered, left, right);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"31,true","32,false","95,true"})
    void finiteAnswersSurviveIntermediateOverflowAndUnderflow(int n, boolean centered) {
        double[] high = new double[n], low = new double[n], weights = new double[n];
        Arrays.fill(high, Math.scalb(1.0, 1018));
        Arrays.fill(low, Math.scalb(1.0, -1018));
        Arrays.fill(weights, .125);
        check(n, 1, centered, signal(n, 1, centered, high, low),
                signal(n, 1, centered, weights, new double[n]));
        Arrays.fill(low, Double.MIN_VALUE);
        Arrays.fill(weights, Math.scalb(1.0, 1000));
        check(n, 1, centered, signal(n, 1, centered, new double[n], low),
                signal(n, 1, centered, weights, new double[n]));
    }

    @ParameterizedTest
    @CsvSource({"false","true"})
    void alignmentLeavesTheOriginalInputsAvailableToBothChannels(boolean correlate) {
        double[] a = new double[96], i = new double[96], b = new double[72], j = new double[72];
        Arrays.fill(a, 48, 96, 3);
        Arrays.fill(i, 48, 96, 1e-22);
        Arrays.fill(b, 2);
        Arrays.fill(j, -1e-24);
        var left = signal(96, 1, true, a, i);
        var right = signal(72, 1, false, b, j);
        BinaryOperation operation = correlate ? new CorrelateOp(null) : new ConvolveOp(null);
        operation.setAlignCoordinates(true);
        var out = operation.create(left, right);
        for (int k = 0; k < 96; k++) {
            int lag = k - 48;
            int count = correlate ? 48 - Math.abs(lag) : 48 - Math.abs(Math.floorMod(lag, 96) - 47);
            assertEquals(6 * count, out.getReal()[k], count * 2e-12);
            assertEquals((correlate ? 2.03e-22 : 1.97e-22) * count, out.getImaginary()[k], count * 2e-34);
        }
        assertArrayEquals(a, left.getReal());
        assertArrayEquals(i, left.getImaginary());
        assertArrayEquals(b, right.getReal());
        assertArrayEquals(j, right.getImaginary());
    }

    @ParameterizedTest
    @CsvSource({"95,1,true","96,1,false","17,13,true","16,12,false"})
    void twoFiniteWindowsHaveNoOverlapBeyondTheirCombinedWidth(int w, int h, boolean centered) {
        double[] r = new double[w * h], j = new double[w * h], z = new double[w * h];
        int x0 = centered ? w / 2 : 0;
        for (int k = 0; k < r.length; k++) {
            if (k % w >= x0 && k % w < x0 + w / 2 && k / w < Math.max(1, h / 2)) {
                r[k] = 1 + (k % 3);
                j[k] = 0.25;
            }
        }
        check(w, h, centered, signal(w, h, centered, r, j), signal(w, h, centered, r, z));
    }

    @ParameterizedTest
    @CsvSource({"32,1,true","95,1,false","96,1,true","7,5,true","8,6,false","17,8,true","6,13,false"})
    void selfConjugateLagsAreRealEvenWithComplexInputs(int w, int h, boolean centered) {
        double[] r = new double[w * h], i = new double[w * h];
        for (int k = 0; k < r.length; ++k) {
            r[k] = Math.sin(k * .54);
            i[k] = Math.cos(k * .78);
        }
        var source = signal(w, h, centered, r, i);
        var out = new AutoCorrelateOp(null).create(source);
        for (int k = 0; k < r.length; ++k) {
            int x = x(k % w, w, centered), y = y(k / w, h, centered);
            if (k == index(-x, -y, w, h, centered)) assertEquals(0, out.getImaginary()[k]);
        }
    }
}
