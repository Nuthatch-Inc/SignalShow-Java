package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import javax.swing.text.html.HTMLEditorKit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import signals.operation.ArrayMath;
import signals.operation.ComponentwiseSquareRootOp;
import signals.operation.ExponentOp;
import signals.operation.SquareRootOp;

class MathPrincipalRootTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"32,1,true", "32,1,false", "16,8,true", "16,8,false", "8,16,true", "8,16,false"})
    void squareRootAndHalfPowerAgreeAndSquareBackToTheSource(int width, int height, boolean centered) {
        // Cartesian roots in all quadrants and on both axes, including signed zero.
        double[][] cases = {
            {3, 4, 2, 1}, {3, -4, 2, -1}, {-3, 4, 1, 2}, {-3, -4, 1, -2},
            {-4, 0, 0, 2}, {-4, -0.0, 0, 2}, {4, 0, 2, 0}, {4, -0.0, 2, 0},
            {0, 8, 2, 2}, {0, -8, 2, -2}, {0, 0, 0, 0}, {-0.0, -0.0, 0, 0}
        };
        double[] real = new double[width * height], imaginary = new double[real.length];
        for (int i = 0; i < real.length; i++) {
            real[i] = cases[i % cases.length][0];
            imaginary[i] = cases[i % cases.length][1];
        }
        Function input = height == 1
                ? FunctionFactory.createFunction1D(real.clone(), imaginary.clone(), centered, "z")
                : image(real, imaginary, width, height, centered);
        Function root = new SquareRootOp(new ParameterBlock()).create(input);
        ExponentOp power = new ExponentOp(new ParameterBlock());
        power.setValue(0, .5);
        Function halfPower = power.create(input);
        assertEquals(centered, root.isZeroCentered());
        if (height == 1) assertEquals(width, ((Function1D) root).getDimension());
        else {
            assertEquals(width, ((Function2D) root).getDimensionX());
            assertEquals(height, ((Function2D) root).getDimensionY());
        }
        for (int i = 0; i < real.length; i++) {
            double[] expected = cases[i % cases.length];
            double u = root.getReal()[i], v = root.getImaginary()[i];
            assertEquals(expected[2], u, 1e-14, "real root " + i);
            assertEquals(expected[3], v, 1e-14, "imaginary root " + i);
            assertEquals(real[i], u * u - v * v, 1e-14);
            assertEquals(imaginary[i], 2 * u * v, 1e-14);
        }
        root.freeMemory();
        assertArrayEquals(root.getReal(), halfPower.getReal());
        assertArrayEquals(root.getImaginary(), halfPower.getImaginary());
        assertArrayEquals(real, input.getReal(), 0);
        assertArrayEquals(imaginary, input.getImaginary(), 0);
    }

    @Test void negativeRealsTakePositivePiButNearbyValuesKeepTheirSideOfTheCut() {
        double[] x = {-1, -1, -1, -1};
        double[] y = {0, -0.0, 1e-30, -1e-30};
        for (double b : new double[] {0, .75}) {
            var raised = ArrayMath.complexPower(x, y, .25, b);
            for (int i = 0; i < x.length; i++) {
                // On |z|=1, z^(.25+bi) has amplitude exp(-b theta) and angle theta/4.
                double theta = y[i] < 0 ? -Math.PI : Math.PI;
                double component = Math.exp(-b * theta) / Math.sqrt(2);
                assertEquals(component, raised[0][i], 1e-14);
                assertEquals(Math.copySign(component, theta), raised[1][i], 1e-14);
            }
        }
    }

    @Test void halfPowersKeepTinyOffsetsAndRepresentableRootsAtBothScaleExtremes() {
        double[][] cases = {
            {-4, 1e-200, 2.5e-201, 2}, {-4, -1e-200, 2.5e-201, -2},
            {4, -1e-200, 2, -2.5e-201}, {3e300, 4e300, 2e150, 1e150},
            {3e-300, -4e-300, 2e-150, -1e-150}, {-1e300, 1e-120, 5e-271, 1e150},
            {Double.MAX_VALUE, 0, Math.sqrt(Double.MAX_VALUE), 0},
            {0, Double.MIN_VALUE, Math.sqrt(Double.MIN_VALUE) / Math.sqrt(2),
                                  Math.sqrt(Double.MIN_VALUE) / Math.sqrt(2)}
        };
        for (double[] c : cases) {
            var root = ArrayMath.complexPower(new double[] {c[0]}, new double[] {c[1]}, .5, 0);
            for (int k = 0; k < 2; k++) {
                double expected = c[k + 2];
                assertEquals(expected, root[k][0], expected == 0 ? 0 : 8 * Math.ulp(expected));
            }
        }
    }

    @Test void exactAxisSquaresAvoidRoundingIntoTheOtherHalfPlane() {
        // (-i)^2 is exactly -1, so its principal root is +i.
        var squared = ArrayMath.complexPower(new double[] {0}, new double[] {-1}, 2, 0);
        assertEquals(-1, squared[0][0], 0);
        assertEquals(0, squared[1][0], 0);
        var root = ArrayMath.complexPower(squared[0], squared[1], .5, 0);
        assertEquals(0, root[0][0], 0);
        assertEquals(1, root[1][0], 0);
        var fourth = ArrayMath.complexPower(new double[] {1}, new double[] {-1}, 4, 0);
        assertEquals(-4, fourth[0][0], 0);
        assertEquals(0, fourth[1][0], 0);
        root = ArrayMath.complexPower(fourth[0], fourth[1], .5, 0);
        assertEquals(0, root[0][0], 0);
        assertEquals(2, root[1][0], 0);
    }

    @Test void fourthRootsRoundTripToTheExactNegativeAxis() {
        double[][] first = ArrayMath.complexPower(new double[] {-16}, new double[] {-0.0}, .25, 0);
        double[][] fourth = ArrayMath.complexPower(first[0], first[1], 4, 0);
        assertEquals(-16, fourth[0][0], 1e-13);
        assertEquals(0, fourth[1][0], 0);
        var root = ArrayMath.complexPower(fourth[0], fourth[1], .5, 0);
        assertEquals(4, root[1][0], 1e-13);
    }

    @Test void zeroSamplesRemainMaskedForZeroAndNegativePowers() {
        double[] signedZero = {0, -0.0};
        for (double exponent : new double[] {0, -1, -.5}) {
            var result = ArrayMath.complexPower(signedZero, signedZero, exponent, 0);
            assertArrayEquals(new double[2], result[0]);
            assertArrayEquals(new double[2], result[1]);
        }
    }

    @Test void realAndComplexExponentsRemainDistinctAtLargeAndSmallScales() {
        for (double radius : new double[] {1e-300, 1e300}) {
            double[] x = {.6 * radius}, y = {-.8 * radius};
            double theta = Math.atan2(-.8, .6);
            double magnitude = Math.pow(radius, .5) * Math.exp(-.25 * theta);
            double phase = .5 * theta + .25 * Math.log(radius);
            var result = ArrayMath.complexPower(x, y, .5, .25);
            assertEquals(magnitude * Math.cos(phase), result[0][0], magnitude * 2e-13);
            assertEquals(magnitude * Math.sin(phase), result[1][0], magnitude * 2e-13);
        }
    }

    @Test void componentwiseRootsPreserveIndividualChannelsAndNegativeValuesProduceNaN() {
        var source = FunctionFactory.createFunction1D(new double[] {4, -4, 4, -4},
                new double[] {9, 9, -9, -9}, true, "sample");
        var result = new ComponentwiseSquareRootOp().create(source);
        assertArrayEquals(new double[] {2, Double.NaN, 2, Double.NaN}, result.getReal());
        assertArrayEquals(new double[] {3, 3, Double.NaN, Double.NaN}, result.getImaginary());
    }

    @Test void displayedPowerGroupsTheBaseAndShowsTheSignOfTheImaginaryExponent() {
        var source = FunctionFactory.createFunction1D(new double[] {1, 2}, new double[] {0, 1}, false, "u + v");
        var operation = new ExponentOp();
        operation.setValue(1, -2);
        assertEquals("(u + v)^(1 - 2i)", operation.create(source).getCompactDescriptor());
        assertEquals("√(u + v)", new SquareRootOp().create(source).getCompactDescriptor());
        assertEquals("Componentwise √(u + v)", new ComponentwiseSquareRootOp().create(source).getCompactDescriptor());
    }

    @Test void bundledSwingHelpSeparatesTheTwoRootsAndDescribesThePowerConvention() throws Exception {
        var kit = new HTMLEditorKit();
        for (var op : new Operation[] {new SquareRootOp(), new ComponentwiseSquareRootOp(), new ExponentOp()}) {
            var document = kit.createDefaultDocument();
            String path = op.getTypeModel().getDocPath();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
                kit.read(reader, document, 0);
            }
            String text = document.getText(0, document.getLength());
            assertTrue(text.contains(op.getTypeModel().getName()), text);
            assertTrue(text.contains("principal"), text);
            if (op instanceof ExponentOp) assertTrue(text.contains("+π"), text);
            else assertTrue(text.contains("Componentwise Square Root"), text);
        }
    }
}
