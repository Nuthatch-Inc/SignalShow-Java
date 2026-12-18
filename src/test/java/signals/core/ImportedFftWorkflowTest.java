package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.io.File;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.io.ComplexIO;
import signals.operation.FourierTransformOp;
import signals.operation.Transforms;

/** Complex sample files may have any positive length, independent of the editor presets. */
class ImportedFftWorkflowTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"95,1", "96,1", "97,1", "95,63", "95,64", "64,95", "2,8", "8,2", "2,2"})
    void importTransformReopenAndInvert(int width, int height, @TempDir Path folder) throws Exception {
        File samples = folder.resolve("samples.txt").toFile();
        File spectrum = folder.resolve("spectrum.txt").toFile();
        for (boolean centered : new boolean[] { false, true }) {
            double[] real = new double[width * height], imag = new double[real.length];
            int origin = index(0, 0, width, height, centered);
            int offset = index(1, -1, width, height, centered);
            real[origin] = 1;
            real[offset] = .5;
            imag[offset] = -.75;
            Function source = height == 1 ? FunctionFactory.createFunction1D(real, imag, centered, "pair")
                    : image(real, imag, width, height, centered);
            ComplexIO.write(samples, source);
            Function restored = ComplexIO.read(samples);
            FourierTransformOp op = new FourierTransformOp(new ParameterBlock());
            op.setNormalization(Transforms.NORMALIZE_NONE);
            Function transform = op.create(restored);

            // A unit impulse at zero contributes +1 to every bin. The displaced
            // impulse gives a signed phase ramp in both physical directions.
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    int k = row * width + col;
                    double angle = -2 * Math.PI * ((double) x(col, width, centered) / width
                            - (double) y(row, height, centered) / height);
                    double a = Math.cos(angle), b = Math.sin(angle);
                    assertEquals(1 + .5 * a + .75 * b, transform.getReal()[k], 1e-11);
                    assertEquals(.5 * b - .75 * a, transform.getImaginary()[k], 1e-11);
                }
            }
            assertArrayEquals(real, restored.getReal());
            assertArrayEquals(imag, restored.getImaginary());
            ComplexIO.write(spectrum, transform);
            op.setInverse(true);
            op.setNormalization(Transforms.NORMALIZE_N);
            Function recovered = op.create(ComplexIO.read(spectrum));
            assertEquals(centered, recovered.isZeroCentered());
            if (height > 1) assertImage(recovered, real, imag, width, height, centered);
            else {
                assertArrayEquals(real, recovered.getReal(), 1e-11);
                assertArrayEquals(imag, recovered.getImaginary(), 1e-11);
            }
        }
    }

    @Test
    void chirpPhaseRemainsAccurateBeyondIntegerSquareOverflow() {
        int n = 65537;
        double[] samples = new double[n];
        samples[n - 1] = 1;
        double[][] spectrum = Transforms.computeFFT1D(samples, new double[n], false, false, Transforms.NORMALIZE_NONE);
        for (int k = 0; k < n; k++) {
            double phase = 2 * Math.PI * k / n;
            assertEquals(Math.cos(phase), spectrum[0][k], 1e-11);
            assertEquals(Math.sin(phase), spectrum[1][k], 1e-11);
        }
    }
}
