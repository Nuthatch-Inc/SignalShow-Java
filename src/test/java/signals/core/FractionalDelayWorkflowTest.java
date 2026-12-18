package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.FractionalDelayOp;
import signals.operation.TranslateOp1D;

class FractionalDelayWorkflowTest extends MathAuditSupport {
    private static Function apply(Function input, double delay) {
        var op = new FractionalDelayOp();
        op.setValue(0, delay);
        var result = op.create(input);
        assertEquals(input.isZeroCentered(), result.isZeroCentered());
        return result;
    }

    // Independent periodic interpolation in the time domain. The even sum
    // includes the negative Nyquist mode, and so has a sine component.
    private static void compareKernel(Function source, double delay) {
        int n = source.getReal().length;
        boolean even = (n & 1) == 0;
        var shifted = apply(source, delay);
        for (int j = 0; j < n; j++) {
            double re = 0, im = 0;
            for (int k = 0; k < n; k++) {
                double t = Math.IEEEremainder(j - k - delay, n);
                double scale = Math.sin(Math.PI * t) / n;
                double a = scale / (even ? Math.tan(Math.PI * t / n) : Math.sin(Math.PI * t / n));
                double b = even ? -scale : 0;
                re += a * source.getReal()[k] - b * source.getImaginary()[k];
                im += b * source.getReal()[k] + a * source.getImaginary()[k];
            }
            assertEquals(re, shifted.getReal()[j], 5e-13);
            assertEquals(im, shifted.getImaginary()[j], 5e-13);
        }
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 4, 17, 32, 95, 96, 127, 256})
    void signedDelaysAgreeWithIndependentInterpolation(int n) {
        var random = new Random(938 + n);
        double[] real = random.doubles(n, -1, 1).toArray();
        double[] imag = random.doubles(n, -1, 1).toArray();
        for (boolean centered : new boolean[]{true, false}) {
            var source = FunctionFactory.createFunction1D(real.clone(), imag.clone(), centered, "mixed");
            for (double duration : new double[]{.5, -.5, 2.75, -1.125, n * 3 + .25}) {
                compareKernel(source, duration);
                var restored = apply(apply(source, duration), -duration);
                assertArrayEquals(real, restored.getReal(), 1e-13);
                assertArrayEquals(imag, restored.getImaginary(), 1e-13);
            }
            assertArrayEquals(real, source.getReal());
            assertArrayEquals(imag, source.getImaginary());
            for (int duration : new int[]{0, -2, 1, n, 100000, -100000}) {
                var translation = new TranslateOp1D();
                translation.setWrapAround(true);
                translation.setShiftAmount(duration);
                var expected = translation.create(source);
                var shifted = apply(source, duration);
                assertArrayEquals(expected.getReal(), shifted.getReal());
                assertArrayEquals(expected.getImaginary(), shifted.getImaginary());
            }
        }
    }

    @ParameterizedTest @ValueSource(ints = {2, 6, 32, 96})
    void highestFrequencyIsUnpaired(int n) {
        double[] real = new double[n], imag = new double[n];
        for (int j = 0; j < n; j++) {
            real[j] = j % 2 == 0 ? 1 : -1;
            imag[j] = 3 * real[j];
        }
        var source = FunctionFactory.createFunction1D(real, imag, true, "Nyquist");
        var half = apply(source, .5);
        var backward = apply(source, -.5);
        for (int j = 0; j < n; j++) {
            assertEquals(-imag[j], half.getReal()[j]);
            assertEquals(real[j], half.getImaginary()[j]);
            assertEquals(imag[j], backward.getReal()[j]);
            assertEquals(-real[j], backward.getImaginary()[j]);
        }
    }

    @Test void keepAWeakChannelAndRealSignalsWithNoNyquistComponent() {
        for (int n : new int[]{31, 32, 95, 96}) {
            double[] real = new double[n], imag = new double[n];
            real[1] = real[2] = 1e300;
            imag[3] = imag[4] = 1e-290;
            var source = FunctionFactory.createFunction1D(real, imag, false, "pair");
            var restored = apply(apply(source, .375), -.375);
            var result = apply(source, .375);
            var weak = apply(FunctionFactory.createFunction1D(imag, new double[n], false, "weak"), .375);
            assertArrayEquals(weak.getReal(), result.getImaginary(), 1e-303);
            assertTrue(Arrays.stream(weak.getImaginary()).allMatch(v -> v == 0));
            // A second transform of a rounded even-length result can
            // mix a Nyquist residue from its stronger channel.
            if (n % 2 != 0) assertArrayEquals(imag, restored.getImaginary(), 1e-303);
            assertArrayEquals(real, restored.getReal(), 1e287);
        }
    }

    @Test void calculationSurvivesSaveReopenAndAnotherEdit(@TempDir Path dir) throws Exception {
        var menu = new DataGeneratorCollections();
        assertTrue(menu.getUnary1DList().contains(FractionalDelayOp.class));
        assertFalse(menu.getUnary2DList().contains(FractionalDelayOp.class));
        var delay = (FractionalDelayOp) new FractionalDelayOp().getDefaultInstance();
        assertEquals(.5, delay.getValue(0));
        assertThrows(IllegalArgumentException.class, () -> delay.setValue(0, Double.NaN));
        double[] real = new double[32];
        for (int j = 0; j < real.length; j++) real[j] = Math.cos(j * Math.PI / 4);
        var source = FunctionFactory.createFunction1D(real, new double[32], true, "cosine");
        var rule = new CombineOpsRule(new int[]{delay.getPriority(), CombineOpsRule.FUNCTION},
                new ArrayList<>(List.of(delay)));
        var chain = new OperatorSystem1D(rule, new ArrayList<>(List.of(source)), new ArrayList<>(List.of(delay)));
        assertEquals(Math.cos(Math.PI / 8), chain.getFunction().getReal()[16], 1e-14);
        var edited = (OperatorSystem1D) chain.clone();
        var editedDelay = (FractionalDelayOp) edited.getOpList().getFirst();
        editedDelay.setValue(0, -2.75);
        edited.freeMemory();
        assertEquals(.5, delay.getValue(0));
        var saved = dir.resolve("delay.ssproj").toFile();
        ProjectIO.output(saved, edited).save();
        var copy = (OperatorSystem1D) ProjectIO.open(saved).getLast();
        var next = assertInstanceOf(FractionalDelayOp.class, copy.getOpList().getFirst());
        assertNotSame(next, editedDelay);
        assertEquals(-2.75, next.getValue(0));
        assertArrayEquals(edited.getFunction().getReal(), copy.getFunction().getReal(), 1e-14);
        next.setValue(0, 1);
        copy.freeMemory();
        assertEquals(1, copy.getFunction().getReal()[17]);
        assertEquals(-2.75, editedDelay.getValue(0));
    }
}
