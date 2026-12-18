package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.demo.AnimatedPane;
import signals.demo.Convolve1D;
import signals.demo.Convolve2D;
import signals.functionterm.CosineFunctionTerm1D;
import signals.gui.Borders;
import signals.operation.CalculusOperations;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;
import signals.operation.NormalizeOp;

class DemoFilterWorkflowTest extends MathAuditSupport {
    private Borders previous;

    @BeforeEach void borders() {
        previous = Core.get().borders;
        Core.get().borders = new Borders();
    }

    @AfterEach void restoreBorders() {
        Core.get().borders = previous;
    }

    private static Object field(Object target, String name) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException problem) {
            throw new AssertionError(problem);
        }
    }

    private static void verify(AnimatedPane demo, double[] real, double[] imag) {
        try {
            int steps = 0;
            while (!demo.lastStep() && steps++ < real.length + 3) demo.step();
            assertTrue(demo.lastStep());
            assertArrayEquals(real, (double[])field(demo, "outputReal"), 2e-13, "stepped real");
            assertArrayEquals(imag, (double[])field(demo, "outputImag"), 2e-13, "stepped imaginary");
            demo.toEnd();
            Function result = (Function)field(demo, "output");
            assertArrayEquals(real, result.getReal(), 1e-10, "completed real");
            assertArrayEquals(imag, result.getImaginary(), 1e-10, "completed imaginary");
        } finally {
            demo.deconstruct();
        }
    }

    @ParameterizedTest
    @CsvSource({"32,true", "32,false", "256,true", "256,false"})
    void wholePeriodCosineKeepsUnitAmplitudeWithDefaultNormalization(int n, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var cosine = (CosineFunctionTerm1D)new CosineFunctionTerm1D().getDefaultInstance();
            var reference = FunctionFactory.createFunction1D(cosine, n, centered, "Cosine");
            var impulse = new double[n];
            var expected = new double[n];
            int origin = centered ? n / 2 : 0;
            impulse[origin] = 1;
            for (int k = 0; k < n; k++) expected[k] = Math.cos(Math.PI * (k - origin) / 16);
            var input = FunctionFactory.createFunction1D(impulse, new double[n], centered, "Impulse");
            verify(new Convolve1D(input, reference, true, new ConvolveOp(null), 0, true, true), expected, new double[n]);
            verify(new Convolve1D(input, reference, false, new CorrelateOp(null), 0, true, true), expected, new double[n]);
        });
    }

    @ParameterizedTest
    @CsvSource({"9,7,true", "8,7,true", "9,8,true", "8,8,true", "9,7,false", "8,8,false"})
    void originImpulseAndComplexReferenceAgreeAcrossPlaybackAndCompletion(int w, int h, boolean centered)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int count = w * h;
            double[] signal = new double[count], zero = new double[count];
            signal[index(0, 0, w, h, centered)] = 1;
            var input = image(signal, zero, w, h, centered);
            // Real part sums to zero. The imaginary part must still normalize to one.
            double[] real = new double[count], imag = new double[count];
            real[index(0,0,w,h,centered)] = 1;
            real[index(1,1,w,h,centered)] = -1;
            imag[index(1,1,w,h,centered)] = -4;
            var filter = image(real, imag, w, h, centered);
            for (boolean correlation : new boolean[]{true, false}) {
                for (boolean wrap : new boolean[]{true, false}) {
                    BinaryOperation op = correlation ? new CorrelateOp(null) : new ConvolveOp(null);
                    double[] expectedR = signal.clone(), expectedI = new double[count];
                    if (centered || wrap || !correlation) {
                        int offset = correlation ? -1 : 1;
                        int at = index(offset, offset, w, h, centered);
                        expectedR[at] = -1;
                        expectedI[at] = offset;
                    }
                    verify(new Convolve2D(input, filter, !correlation, op, wrap, true), expectedR, expectedI);
                }
            }
            assertArrayEquals(real, filter.getReal());
            assertArrayEquals(imag, filter.getImaginary());
        });
    }

    @Test void helpExampleUsesTheSameCenteredOddGridInTheDemo() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var r = new double[63];
            var i = new double[63];
            int location = index(3, 2, 9, 7, true);
            r[location] = 2;
            i[location] = 3;
            var input = image(r, i, 9, 7, true);
            r[location] = i[location] = 0;
            location = index(2, 1, 9, 7, true);
            r[location] = 1;
            i[location] = -2;
            var filter = image(r, i, 9, 7, true);
            r[location] = i[location] = 0;
            location = index(-4, 3, 9, 7, true);
            r[location] = 8;
            i[location] = -1;
            verify(new Convolve2D(input, filter, true, new ConvolveOp(null), true, false), r, i);
            r[location] = i[location] = 0;
            location = index(1, 1, 9, 7, true);
            r[location] = -4;
            i[location] = 7;
            verify(new Convolve2D(input, filter, false, new CorrelateOp(null), true, false), r, i);
        });
    }

    @Test void normalizedSumsRetainTinySignalsAndRejectSpuriousGain() {
        double m = Double.MIN_VALUE, max = Double.MAX_VALUE;
        for (double scale : new double[]{m, 1e-20, 1, -7, max}) {
            double[] r = {scale, scale, 0, 0};
            double[] i = {.1, .2, -.2, -.1};
            var source = image(r, i, 2, 2, true);
            var result = new NormalizeOp(null).create(source);
            assertImage(result, new double[]{.5, .5, 0, 0}, i, 2, 2, true);
            assertArrayEquals(i, result.getImaginary());
            assertArrayEquals(i, source.getImaginary());
        }
        var smallBias = new double[]{1, -1, 0x1p-40, 0};
        var source = image(new double[4], smallBias, 2, 2, false);
        assertImage(new NormalizeOp(null).create(source), new double[4], new double[]{0x1p40,-0x1p40,1,0},
                2, 2, false);
    }

    @Test void aDemoFrameUsesTheFullSignedProductSum() throws Exception {
        double max = Double.MAX_VALUE;
        for (var data : List.of(new double[]{.1,.2,-.2,-.1}, new double[]{1e16,1,-1e16,0},
                    new double[]{max,max,7,-max,-max}, new double[]{0x1p-1000,1,-1})) {
            var exact = BigDecimal.ZERO;
            for (var value : data) exact = exact.add(new BigDecimal(value));
            assertEquals(exact.doubleValue(), CalculusOperations.area(data));
        }
        assertEquals(0, CalculusOperations.area(new double[0]));
        assertTrue(Double.isNaN(CalculusOperations.area(new double[]{max,max,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})));
        SwingUtilities.invokeAndWait(() -> {
            double[] ones = new double[4];
            Arrays.fill(ones, 1);
            var f = FunctionFactory.createFunction1D(ones, new double[4], false, "One");
            var h = FunctionFactory.createFunction1D(new double[]{1e16,1,-1e16,0}, new double[4], false, "H");
            verify(new Convolve1D(f, h, true, new ConvolveOp(null), 0, true, false), ones, new double[4]);
        });
    }
}
