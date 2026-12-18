package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.CalculusOperations;
import signals.operation.DerivativeOp1D;
import signals.operation.IntegralOp1D;

class MathDiscreteCalculusTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"1,0", "2,-1", "8,0", "8,1", "8,-1", "8,-4", "95,7", "95,-7",
                "96,13", "96,-13", "96,-48", "96,48"})
    void signedComplexTonesHaveTheBackwardResponseAndTheGeometricSum(int length, int bin) {
        double w = 2 * Math.PI * bin / length;
        double a = 1 - Math.cos(w), b = Math.sin(w);
        for (boolean centered : new boolean[]{false, true}) {
            double[] real = new double[length], imag = new double[length];
            int first = centered ? -(length / 2) : 0;
            for (int k = 0; k < length; k++) {
                if (2 * Math.abs(bin) == length) {
                    real[k] = ((k + first) & 1) == 0 ? 1 : -1;
                } else {
                    real[k] = Math.cos(w * (first + k));
                    imag[k] = Math.sin(w * (first + k));
                }
            }
            var source = FunctionFactory.createFunction1D(real, imag, centered, "tone");
            var derivative = new DerivativeOp1D(new ParameterBlock()).create(source);
            var integral = new IntegralOp1D(new ParameterBlock()).create(source);
            assertEquals(centered, derivative.isZeroCentered());
            assertEquals(centered, integral.isZeroCentered());
            for (int k = 0; k < length; k++) {
                assertEquals(k == 0 ? 0 : a * real[k] - b * imag[k], derivative.getReal()[k], 1e-12);
                assertEquals(k == 0 ? 0 : a * imag[k] + b * real[k], derivative.getImaginary()[k], 1e-12);
                double factor = bin == 0 ? k + 1 : Math.sin((k + 1) * w / 2) / Math.sin(w / 2);
                double angle = w * (first + k / 2.);
                assertEquals(factor * Math.cos(angle), integral.getReal()[k], 1e-11);
                assertEquals(factor * Math.sin(angle), integral.getImaginary()[k], 1e-11);
            }
        }
    }

    @Test void aLargeOrOverflowingPrefixDoesNotEraseLaterFiniteResults() {
        double m = Double.MIN_VALUE, max = Double.MAX_VALUE;
        for (var sequence : List.of(
                new double[]{1e16, 1, -1e16, .25},
                new double[]{1e300, 1e200, 1e100, 1, -1e300, -1e200, -1e100},
                new double[]{1, 0x1p-53, 0x1p-107, -1, -0x1p-53},
                new double[]{max, max, 7, m, -max, -max, -7},
                new double[]{m, -1, 1, m, m, -m})) {
            var exact = BigDecimal.ZERO;
            var expected = new double[sequence.length];
            for (int k = 0; k < sequence.length; k++) {
                exact = exact.add(new BigDecimal(sequence[k]));
                expected[k] = exact.doubleValue();
            }
            assertArrayEquals(expected, CalculusOperations.integral(sequence));
            // A neighboring image line must start its own accumulator.
            var input = new double[sequence.length * 2];
            var output = input.clone();
            for (int k = 0; k < sequence.length; k++) {
                int p = 2 * (sequence.length - 1 - k);
                input[p] = sequence[k];
                input[p+1] = -2;
                output[p] = expected[k];
                output[p+1] = -2 * (k + 1);
            }
            assertArrayEquals(output, CalculusOperations.integral2D(input, 2, sequence.length, false));
        }
    }

    @Test void signedZerosAndNonfiniteInputKeepTheirMeaningOnEachLine() {
        double inf = Double.POSITIVE_INFINITY, max = Double.MAX_VALUE;
        assertArrayEquals(new double[]{-0., -0., 0., 1}, CalculusOperations.integral(new double[]{-0., -0., 0., 1}));
        assertArrayEquals(new double[]{-0., max, inf, max, -inf, Double.NaN},
                CalculusOperations.integral(new double[]{-0., max, max, -max, -inf, inf}));
        assertArrayEquals(new double[]{inf, inf, Double.NaN, 2, 3, 4},
                CalculusOperations.integral2D(new double[]{inf, 1, -inf, 2, 1, 1}, 3, 2, true));
    }
}
