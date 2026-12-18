package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.*;

class MathCenteredChannelsTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"32,1", "95,1", "256,1", "17,13", "32,16"})
    void removingAComplexOffsetDoesNotInventSignsOrLoseEqualityAtZero(int w, int h) {
        for (boolean centered : new boolean[]{false, true}) {
            int n = w * h;
            double[] zeros = new double[n], ones = new double[n];
            Arrays.fill(ones, 1);
            Function input = h == 1 ? FunctionFactory.createFunction1D(zeros, zeros, centered, "blank")
                    : image(zeros, zeros, w, h, centered);
            var offset = (OffsetOp)new OffsetOp().getDefaultInstance();
            offset.setValue(0, .1);
            offset.setValue(1, -.2);
            var flat = offset.create(input);
            var centeredValues = new SubtractMeanOp().create(flat);
            var signs = new SignumOp().create(centeredValues);
            var threshold = (ThresholdOp)new ThresholdOp().getDefaultInstance();
            threshold.setValue(2, 0);
            var mask = threshold.create(centeredValues);
            assertArrayEquals(zeros, signs.getReal());
            assertArrayEquals(zeros, signs.getImaginary());
            assertArrayEquals(ones, mask.getReal());
            assertArrayEquals(ones, mask.getImaginary());
            assertEquals(.1, ArrayMath.mean(flat.getReal()));
            assertEquals(0, ArrayMath.stdev(flat.getReal()));
            assertEquals(-.2, ArrayMath.mean(flat.getImaginary()));
            assertArrayEquals(zeros, centeredValues.getReal());
            assertArrayEquals(zeros, centeredValues.getImaginary());
            assertEquals(centered, mask.isZeroCentered());
            if (h > 1) assertImage(mask, ones, ones, w, h, centered);
        }
    }

    @Test void centeringKeepsVariationBelowTheResolutionOfTheOffset() {
        double m = Double.MIN_VALUE, max = Double.MAX_VALUE;
        for (double base : new double[]{1, -1, 1e16, -1e16, Math.nextDown(max), -max}) {
            double high = Math.nextUp(base);
            double half = (high - base) / 2;
            assertArrayEquals(new double[]{-half, half}, ArrayMath.subtractMean(new double[]{base, high}));
        }
        assertArrayEquals(new double[]{-m, 0, m}, ArrayMath.subtractMean(new double[]{m, 2*m, 3*m}));
        assertEquals(0, ArrayMath.subtractMean(new double[]{.1, .2, .3})[1]);
        assertEquals(0, ArrayMath.subtractMean(new double[]{-.1, -.2, -.3})[1]);
    }

    @Test void oddCountsCancellationAndOverflowRetainFiniteMeans() {
        double max = Double.MAX_VALUE;
        for (var data : List.of(new double[]{.1, .2, .3}, new double[]{1e16,1,-1e16},
                new double[]{1e300,1e200,1e100,1,-1e300,-1e200,-1e100},
                new double[]{max,max,0}, new double[]{max,max,-max}, new double[]{-max,-max,-max})) {
            double[] original = data.clone();
            var total = BigDecimal.ZERO;
            for (var value : data) total = total.add(new BigDecimal(value));
            double expected = total.divide(BigDecimal.valueOf(data.length), MathContext.DECIMAL128).doubleValue();
            assertEquals(expected, ArrayMath.mean(data));
            var centered = ArrayMath.subtractMean(data);
            for (int i = 0; i < data.length; i++) {
                double difference = data[i] - expected;
                assertEquals(difference, centered[i], Math.ulp(difference));
            }
            assertArrayEquals(original, data);
        }
        assertTrue(Double.isNaN(ArrayMath.mean(new double[]{Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})));
        assertArrayEquals(new double[0], ArrayMath.subtractMean(new double[0]));
    }
}
