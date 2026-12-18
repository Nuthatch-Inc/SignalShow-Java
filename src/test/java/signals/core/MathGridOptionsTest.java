package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.Arrays;
import javax.media.jai.Interpolation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.RectApertureFunctionTerm2D;
import signals.operation.RotateOp2D;

class MathGridOptionsTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"64,32", "32,64", "95,63", "63,95", "64,95", "95,64", "1,5", "6,1", "2,2", "1,1"})
    void exactTurnsMapEachSourcePixelForward(int w, int h) {
        double[] real = new double[w * h], imaginary = new double[w * h];
        for (int k = 0; k < real.length; k++) {
            real[k] = k + 1;
            imaginary[k] = -.25 * (k + 3);
        }
        var op = new RotateOp2D(new ParameterBlock());
        assertFalse(op.isSamplePivot());
        assertFalse(op.isCounterclockwise());
        for (boolean centered : new boolean[]{false, true}) {
            var source = image(real, imaginary, w, h, centered);
            for (boolean sample : new boolean[]{false, true}) {
                op.setSamplePivot(sample);
                double cx = sample ? w / 2 : (w - 1) / 2.;
                double cy = sample ? h / 2 : (h - 1) / 2.;
                for (boolean ccw : new boolean[]{false, true}) {
                    op.setCounterclockwise(ccw);
                    for (int degrees : new int[]{90, -90, 180, 270, 360}) {
                        if (!sample && w % 2 != h % 2 && degrees % 180 != 0) continue;
                        op.setValue(0, degrees);
                        double a = Math.toRadians(ccw ? -degrees : degrees);
                        double cos = Math.rint(Math.cos(a)), sin = Math.rint(Math.sin(a));
                        double[] er = new double[real.length], ei = new double[real.length];
                        for (int row = 0; row < h; row++) for (int col = 0; col < w; col++) {
                            int x = (int)(cx + cos * (col - cx) - sin * (row - cy));
                            int y = (int)(cy + sin * (col - cx) + cos * (row - cy));
                            if (x >= 0 && x < w && y >= 0 && y < h) {
                                er[y * w + x] = real[row * w + col];
                                ei[y * w + x] = imaginary[row * w + col];
                            }
                        }
                        for (int mode : new int[]{Interpolation.INTERP_NEAREST, Interpolation.INTERP_BILINEAR,
                                Interpolation.INTERP_BICUBIC, Interpolation.INTERP_BICUBIC_2}) {
                            op.setInterpolation(mode);
                            var result = op.create(source);
                            assertEquals(centered, result.isZeroCentered());
                            assertArrayEquals(er, result.getReal(), 0);
                            assertArrayEquals(ei, result.getImaginary(), 0);
                        }
                    }
                }
            }
            assertImage(source, real, imaginary, w, h, centered);
        }
    }

    @ParameterizedTest
    @CsvSource({"64,32", "32,64", "95,64", "64,95", "95,63"})
    void offAxisLinearRampsUseTheChosenCenterAndDirection(int w, int h) {
        double[] real = new double[w * h], imaginary = new double[w * h];
        for (int k = 0; k < real.length; k++) {
            real[k] = k % w;
            imaginary[k] = k / w;
        }
        var source = image(real, imaginary, w, h, true);
        var op = new RotateOp2D(new ParameterBlock());
        op.setInterpolation(Interpolation.INTERP_BILINEAR);
        for (boolean sample : new boolean[]{true, false}) {
            op.setSamplePivot(sample);
            double cx = sample ? w / 2 : (w - 1) / 2.;
            double cy = sample ? h / 2 : (h - 1) / 2.;
            for (boolean ccw : new boolean[]{false, true}) {
                op.setCounterclockwise(ccw);
                for (int degrees : new int[]{37, -19}) {
                    op.setValue(0, degrees);
                    var result = op.create(source);
                    double a = Math.toRadians(ccw ? -degrees : degrees);
                    for (int dy = -10; dy <= 10; dy++) for (int dx = -10; dx <= 10; dx++) {
                        int x = w / 2 + dx, y = h / 2 + dy;
                        double sx = cx + Math.cos(a) * (x - cx) + Math.sin(a) * (y - cy);
                        double sy = cy - Math.sin(a) * (x - cx) + Math.cos(a) * (y - cy);
                        assertEquals(sx, result.getReal()[y * w + x], .001);
                        assertEquals(sy, result.getImaginary()[y * w + x], .001);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"64,32,true", "32,64,false", "95,63,true", "63,95,false"})
    void rectangleWeightsRespectBothEdgesAndClipping(int w, int h, boolean centered) {
        var rect = (RectApertureFunctionTerm2D)new RectApertureFunctionTerm2D().getDefaultInstance();
        assertFalse(rect.isWeightedEdges());
        rect.setWidth(4);
        rect.setHeight(2);
        for (double shift : new double[]{0, .5, -w / 2}) {
            double cx = x(w / 2, w, centered) + shift, cy = y(h / 2, h, centered);
            rect.setCenterX(cx);
            rect.setCenterY(cy);
            for (boolean weighted : new boolean[]{false, true}) {
                rect.setWeightedEdges(weighted);
                double[] actual = rect.create(w, h, centered);
                for (int k = 0; k < actual.length; k++) {
                    double dx = Math.abs(x(k % w, w, centered) - cx);
                    double dy = Math.abs(y(k / w, h, centered) - cy);
                    double value = dx > 4 || dy > 2 ? 0 : 1;
                    if (weighted && dx == 4) value /= 2;
                    if (weighted && dy == 2) value /= 2;
                    assertEquals(value, actual[k], 0);
                }
                if (shift == 0) {
                    assertEquals(weighted ? 32 : 45, Arrays.stream(actual).sum());
                    assertEquals(weighted ? 26.25 : 45, Arrays.stream(actual).map(v -> v*v).sum());
                }
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void tinyWidthChangesDoNotTurnInteriorAndExteriorSamplesIntoTies(boolean weighted) {
        var rect = (RectApertureFunctionTerm2D)new RectApertureFunctionTerm2D().getDefaultInstance();
        rect.setWeightedEdges(weighted);
        rect.setAmplitude(-2);
        rect.setHeight(2);
        for (boolean centered : new boolean[]{true, false}) {
            int right = index(1, 0, 95, 63, centered);
            rect.setCenterX(0);
            rect.setWidth(Math.nextDown(1.));
            assertEquals(0, rect.create(95, 63, centered)[right], 0);
            rect.setWidth(1.);
            assertEquals(weighted ? -1 : -2, rect.create(95, 63, centered)[right], 0);
            rect.setWidth(Math.nextUp(1.));
            assertEquals(-2, rect.create(95, 63, centered)[right], 0);
            // Subtracting either tiny shift rounds back to 1. The exact offsets straddle the edge.
            rect.setWidth(1.);
            rect.setCenterX(1e-18);
            assertEquals(-2, rect.create(95, 63, centered)[right], 0);
            rect.setCenterX(-1e-18);
            assertEquals(0, rect.create(95, 63, centered)[right], 0);
        }
    }
}
