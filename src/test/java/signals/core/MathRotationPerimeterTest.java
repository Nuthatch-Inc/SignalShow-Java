package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import javax.media.jai.Interpolation;
import javax.media.jai.InterpolationTable;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.InterpolationFactory;
import signals.operation.RotateOp2D;
import signals.operation.SquaredMagnitudeOp;

class MathRotationPerimeterTest extends MathAuditSupport {
    // Independent piecewise convolution kernel evaluated by distance from each
    // source sample. A missing tap matters only when its weight is nonzero.
    private static double weight(int mode, double distance) {
        double t = Math.abs(distance);
        if (mode == 1) return Math.max(0, 1 - t);
        double a = mode == 2 ? -.5 : -1;
        if (t == 1 || t >= 2) return 0;
        if (t < 1) return (a + 2) * t * t * t - (a + 3) * t * t + 1;
        return a * (t * t * t - 5 * t * t + 8 * t - 4);
    }

    private static double value(double[] pixels, int w, int h, int mode, double x, double y) {
        if (mode == 0) {
            int col = (int)Math.floor(x + .5), row = (int)Math.floor(y + .5);
            return col < 0 || col >= w || row < 0 || row >= h ? 0 : pixels[row * w + col];
        }
        int x0 = (int)Math.floor(x), y0 = (int)Math.floor(y);
        double sum = 0;
        for (int row = y0 - 1; row <= y0 + 2; row++) {
            for (int col = x0 - 1; col <= x0 + 2; col++) {
                double coefficient = weight(mode, x - col) * weight(mode, y - row);
                if (coefficient == 0) continue;
                if (col < 0 || col >= w || row < 0 || row >= h) return 0;
                sum += coefficient * pixels[row * w + col];
            }
        }
        return sum;
    }

    private static double[] expected(double[] pixels, int w, int h, boolean sample, int mode, int angle) {
        double x0 = sample ? w / 2 : (w - 1.) / 2;
        double y0 = sample ? h / 2 : (h - 1.) / 2;
        double c = StrictMath.cos(Math.toRadians(angle)), s = StrictMath.sin(Math.toRadians(angle));
        // Known triangles avoid rounding an exact halfway point to its left.
        switch (Math.abs(angle)) {
            case 30 -> { c = Math.sqrt(3) / 2; s = Math.copySign(.5, angle); }
            case 45, 135 -> {
                c = Math.copySign(Math.sqrt(.5), c);
                s = Math.copySign(Math.sqrt(.5), angle);
            }
            case 90 -> { c = 0; s = Math.signum(angle); }
        }
        var out = new double[w * h];
        for (int i = 0; i < out.length; i++) {
            double dx = i % w - x0, dy = i / w - y0;
            // Project onto the image's rotated horizontal and vertical unit vectors.
            double u = (dx * c + dy * s) + x0;
            double v = (-dx * s + dy * c) + y0;
            out[i] = value(pixels, w, h, mode, u, v);
        }
        return out;
    }

    @ParameterizedTest
    @CsvSource({"5,4", "4,5", "5,11", "8,5", "11,9", "32,16", "16,32", "64,32", "95,64", "64,95"})
    void bothChannelsAtEveryPositionIncludingPartialAndExactFootprints(int w, int h) {
        double[] r = new double[w * h], i = new double[w * h];
        for (int k = 0; k < r.length; k++) {
            r[k] = 2 + Math.cos(.37 * k);
            i[k] = -1 + Math.sin(.71 * k);
        }
        var source = image(r, i, w, h, true);
        var corner = image(r, i, w, h, false);
        var rotate = new RotateOp2D(new ParameterBlock());
        for (int mode = 0; mode <= 3; mode++) {
            rotate.setInterpolation(mode);
            for (boolean sample : new boolean[]{false, true}) {
                rotate.setSamplePivot(sample);
                for (int angle : new int[]{90, -90, 30, 45, 135, -43, 37}) {
                    rotate.setCounterclockwise(false);
                    rotate.setValue(0, angle);
                    var actual = rotate.create(source);
                    assertImage(actual, expected(r, w, h, sample, mode, angle),
                            expected(i, w, h, sample, mode, angle), w, h, true);
                    // Change origin, direction and revolution count while preserving the same turn.
                    rotate.setCounterclockwise(true);
                    rotate.setValue(0, 360 - angle);
                    var equivalent = rotate.create(corner);
                    assertFalse(equivalent.isZeroCentered());
                    assertArrayEquals(actual.getReal(), equivalent.getReal());
                    assertArrayEquals(actual.getImaginary(), equivalent.getImaginary());
                }
            }
        }
        assertImage(source, r, i, w, h, true);
    }

    @Test void theFiveByFourLessonAndNearestTiesUseActualSourcePositions() {
        var levels = new double[20];
        var ramp = new double[20];
        Arrays.fill(levels, 1);
        for (int k = 0; k < ramp.length; k++) ramp[k] = 10 * (k / 5) + k % 5;
        var source = image(levels, ramp, 5, 4, true);
        var rotate = new RotateOp2D(new ParameterBlock());
        var linear = rotate.create(source);
        assertArrayEquals(new double[]{0,1,1,1,0, 0,1,1,1,0, 0,1,1,1,0, 0,1,1,1,0}, linear.getReal());
        assertEquals((20 + 21 + 30 + 31) / 4., linear.getImaginary()[1]);
        rotate.setInterpolation(Interpolation.INTERP_NEAREST);
        var nearest = rotate.create(source);
        assertEquals(31, nearest.getImaginary()[1]); // (.5, 2.5) chooses (1, 3).
        assertEquals(1, nearest.getImaginary()[4]);  // (.5, -.5) chooses (1, 0).
        assertEquals(0, nearest.getReal()[0]);       // (.5, 3.5) chooses an outside row.
    }

    @ParameterizedTest @ValueSource(ints = {2, 3})
    void cubicConvolutionRetainsTheExistingCoefficients(int mode) {
        var table = (InterpolationTable)InterpolationFactory.create(mode);
        var entries = table.getHorizontalTableDataDouble();
        for (int k = 0; k < 256; k++) for (int tap = -1; tap <= 2; tap++)
            assertEquals(entries[4 * k + tap + 1], weight(mode, k / 256. - tap), 1e-6);
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3})
    void savedCenterSampleRotationAndIntensityRecalculateOnEdit(int mode, @TempDir Path dir) throws Exception {
        int w = 32, h = 16;
        double[] r = new double[w * h], i = new double[w * h];
        for (int k = 0; k < r.length; k++) {
            r[k] = (k % w) + 1;
            i[k] = -(k / w) - 1;
        }
        var rotation = new RotateOp2D(new ParameterBlock());
        rotation.setSamplePivot(true);
        rotation.setCounterclockwise(true);
        rotation.setValue(0, -30);
        rotation.setInterpolation(mode);
        var chain = unary(image(r, i, w, h, false), rotation);
        var file = dir.resolve("rotation.ssproj").toFile();
        ProjectIO.output(file, chain).save();
        var copy = assertInstanceOf(OperatorSystem2D.class, ProjectIO.open(file).getLast());
        var op = assertInstanceOf(RotateOp2D.class, copy.getOpList().getFirst());
        assertTrue(op.isCounterclockwise() && op.isSamplePivot());
        assertEquals(mode, op.getInterpolation());
        assertEquals(-30, op.getValue(0));
        var intensity = unary(copy, new SquaredMagnitudeOp(new ParameterBlock()));
        for (int angle : new int[]{30, -43}) {
            op.setValue(0, -angle);
            copy.freeMemory();
            var re = expected(r, w, h, true, mode, angle);
            var im = expected(i, w, h, true, mode, angle);
            assertImage(copy.getFunction(), re, im, w, h, false);
            assertArrayEquals(copy.getFunction().getReal(), copy.clone().getFunction().getReal());
            double[] power = intensity.getFunction().getReal();
            for (int k = 0; k < power.length; k++)
                assertEquals(re[k] * re[k] + im[k] * im[k], power[k], 1e-9);
        }
    }

    @Test void bundledHelpCoversTiesAndTheMixedParityExample() throws Exception {
        var kit = new HTMLEditorKit();
        var doc = kit.createDefaultDocument();
        String path = new RotateOp2D(new ParameterBlock()).getTypeModel().getDocPath();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
            kit.read(reader, doc, 0);
        }
        String help = doc.getText(0, doc.getLength());
        for (String clue : new String[]{"5 by 4", "25.5", "larger", "Bicubic (sharper)", "Center sample"})
            assertTrue(help.contains(clue), help);
    }
}
