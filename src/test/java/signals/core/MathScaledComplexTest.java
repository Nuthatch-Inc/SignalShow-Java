package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import signals.operation.ArrayMath;
import signals.operation.DivideOp;
import signals.operation.ExponentOp;
import signals.operation.InvertOp;
import signals.operation.MagnitudeOp;

class MathScaledComplexTest extends MathAuditSupport {
    @ParameterizedTest @ValueSource(booleans = {false, true})
    void magnitudesAndReciprocalsKeepTheThreeFourFiveRatio(boolean image) {
        double[] scales = {1e40, 1e100, 1e200, 1e300, 1e-40, 1e-100, 1e-200, 1e-300};
        double[] x = new double[scales.length], y = new double[scales.length];
        for (int i = 0; i < scales.length; i++) {
            x[i] = 3 * scales[i];
            y[i] = -4 * scales[i];
        }
        Function z = image ? image(x, y, 4, 2, true) : FunctionFactory.createFunction1D(x, y, false, "z");
        var magnitude = new MagnitudeOp(new ParameterBlock()).create(z);
        var inverse = new InvertOp(new ParameterBlock()).create(z);
        var power = (ExponentOp) new ExponentOp().getDefaultInstance();
        power.setValue(0, -1);
        power.setValue(1, 0);
        var negativePower = power.create(z);
        for (int i = 0; i < scales.length; i++) {
            double size = 5 * scales[i];
            near(size, z.getMagnitude()[i]);
            near(size, magnitude.getReal()[i]);
            assertEquals(0, magnitude.getImaginary()[i]);
            near(size, ArrayMath.magnitude(x[i], y[i]));
            near(.6 / size, inverse.getReal()[i]);
            near(.8 / size, inverse.getImaginary()[i]);
        }
        assertArrayEquals(inverse.getReal(), negativePower.getReal());
        assertArrayEquals(inverse.getImaginary(), negativePower.getImaginary());
    }

    @ParameterizedTest @ValueSource(doubles = {1e-300, 1e-200, 1e200, 1e300})
    void commonScaleCancelsInDivision(double scale) {
        // (2 - 3i)(3 + 4i) = 18 - i. Include an interior removable zero.
        // Place the zero inside a row on the 2D grid, with neighbors on both sides.
        double[] x = {scale, 0, -scale, scale, -scale, 0, scale, -scale};
        double[] ar = new double[x.length], ai = new double[x.length];
        double[] br = new double[x.length], bi = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            ar[i] = 18 * x[i]; ai[i] = -x[i];
            br[i] = 3 * x[i]; bi[i] = 4 * x[i];
        }
        for (boolean grid : new boolean[]{false, true}) {
            Function z = grid ? image(ar, ai, 4, 2, false) : FunctionFactory.createFunction1D(ar, ai, true, "z");
            Function w = grid ? image(br, bi, 4, 2, false) : FunctionFactory.createFunction1D(br, bi, true, "w");
            var result = new DivideOp(new ParameterBlock()).create(z, w);
            for (int i = 0; i < x.length; i++) {
                near(2, result.getReal()[i]);
                near(-3, result.getImaginary()[i]);
            }
        }
    }

    @Test void aTinyNonzeroDivisorNeverUsesItsNeighbors() {
        var result = ArrayMath.divide(new double[]{3, 1, 5}, new double[3],
                new double[]{2, 1e-200, 3}, new double[3]);
        near(1e200, result[0][1]);
        assertEquals(0, result[1][1]);
    }

    @Test void divisionAvoidsIntermediateProductOverflowAndUnderflow() {
        // Both products overflow or underflow even though the denominator's square stays finite.
        var result = ArrayMath.divide(new double[]{1e300, 1e-300}, new double[]{1e300, 1e-300},
                new double[]{1e150, 1e-150}, new double[]{-1e150, -1e-150});
        assertArrayEquals(new double[2], result[0]);
        near(1e150, result[1][0]);
        near(1e-150, result[1][1]);
    }

    @Test void highlyUnequalComponentsKeepSmallRepresentableTerms() {
        // (10^300 + i 10^-250) / (10^-180 + i 10^160) has a nonzero real part.
        // Scaling both components by a common exponent would discard both small terms.
        var result = ArrayMath.divide(new double[]{1e300, 1e-250}, new double[]{1e-250, 1e300},
                new double[]{1e-180, 1e160}, new double[]{1e160, 1e-180});
        near(1e-200, result[0][0]);
        near(-1e140, result[1][0]);
        near(1e-200, result[0][1]);
        near(1e140, result[1][1]);
    }

    @Test void representableComponentsSurviveExtremeFiniteInputs() {
        double[] x = {Double.MAX_VALUE, Double.MAX_VALUE, 0, Double.MIN_VALUE, 0};
        double[] y = {Double.MAX_VALUE, 0, -Double.MAX_VALUE, Double.MIN_VALUE, -0.0};
        var inverse = ArrayMath.invert(x, y);
        near(.5 / Double.MAX_VALUE, inverse[0][0]);
        near(-.5 / Double.MAX_VALUE, inverse[1][0]);
        near(1 / Double.MAX_VALUE, inverse[0][1]);
        near(1 / Double.MAX_VALUE, inverse[1][2]);
        assertEquals(Double.POSITIVE_INFINITY, inverse[0][3]);
        assertEquals(Double.NEGATIVE_INFINITY, inverse[1][3]);
        assertEquals(0, inverse[0][4]);
        assertEquals(0, inverse[1][4]);
        assertEquals(Double.MIN_VALUE, ArrayMath.magnitude(Double.MIN_VALUE, Double.MIN_VALUE));
    }

    @ParameterizedTest @ValueSource(doubles = {Double.MAX_VALUE, Double.MIN_VALUE})
    void diagonalCubeRootHasFiniteComponentsEvenWhenItsRadiusCannotBeRepresented(double value) {
        // (t + it)^3 = -2t^3 + 2it^3.
        var result = ArrayMath.complexPower(new double[]{-value}, new double[]{value}, 1.0 / 3, 0);
        double t = Math.cbrt(value) / Math.cbrt(2);
        assertEquals(t, result[0][0], t * 1e-13);
        assertEquals(t, result[1][0], t * 1e-13);
    }

    private static void near(double expected, double actual) {
        assertEquals(expected, actual, 12 * Math.ulp(expected));
    }
}
