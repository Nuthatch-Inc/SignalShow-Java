package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.ArrayMath;
import signals.operation.CepstrumOp;

class CepstrumRangeTest extends MathAuditSupport {
    private static Function originImpulse(double amplitude) {
        double[] real = new double[8];
        real[4] = amplitude;
        return FunctionFactory.createFunction1D(real, new double[8], true, "pulse");
    }

    @ParameterizedTest @ValueSource(doubles = {0, 1e-300, 1e-12, 1e-10, 1e-9, 1e200, 1.5e308})
    void logarithmUsesOneFloorIncludingZero(double amplitude) {
        var source = originImpulse(amplitude);
        var result = new CepstrumOp(null).create(source);
        double[] expected = new double[8];
        expected[4] = Math.log(Math.max(amplitude,1e-10));
        assertArrayEquals(expected, result.getReal(), 2e-12);
        assertArrayEquals(new double[8], result.getImaginary(), 2e-12);
        assertEquals(amplitude, source.getReal()[4]);
    }

    @Test void inverseReturnsLargeFinitePulseEvenWhenTheUnscaledSumWouldOverflow() {
        var op = new CepstrumOp(null);
        op.setSelected(true);
        var result = op.create(originImpulse(Math.log(1.5e308)));
        assertEquals(1.5e308, result.getReal()[4], 2e295);
        for (double value : result.getReal()) assertTrue(Double.isFinite(value));
    }

    @Test void finiteLogOfMagnitudeEvenWhenSquareWouldOverflowOrUnderflow() {
        var result = ArrayMath.logarithm(new double[]{3e-240,3e240,0},new double[]{4e-240,4e240,0});
        assertArrayEquals(new double[]{Math.log(5e-240),Math.log(5e240),-100},result[0],2e-13);
    }

    @ParameterizedTest @ValueSource(doubles = {-710, 709.781, 710})
    void exponentialRetainsRepresentableResults(double x) {
        var result = ArrayMath.exponent(new double[]{x},new double[]{Math.PI/4});
        double expected = Math.exp(x - Math.log(2)) * Math.sqrt(2);
        assertEquals(expected,result[0][0],expected * 1e-13);
        assertEquals(expected,result[1][0],expected * 1e-13);
    }

    @Test void exponentialPreservesBothHalvesOfLongPhaseCycles() {
        double angle = Math.PI * 1_000_000_001 + .17;
        var result = ArrayMath.exponent(new double[]{0},new double[]{angle});
        assertEquals(Math.cos(angle),result[0][0],1e-15);
        assertEquals(Math.sin(angle),result[1][0],1e-15);
    }
}
