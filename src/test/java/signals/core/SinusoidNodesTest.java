package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.operation.InvertOp;
import signals.operation.SignumOp;

class SinusoidNodesTest extends MathAuditSupport {
    private static CosineFunctionTerm1D wave(boolean sine, double period, double center, double phase) {
        var type = sine ? new SineFunctionTerm1D() : new CosineFunctionTerm1D();
        var wave = (CosineFunctionTerm1D) type.getDefaultInstance();
        wave.setWidth(period);
        wave.setCenter(center);
        wave.setInitialPhase(phase);
        return wave;
    }

    private static double axis(boolean sine, int quarter) {
        return switch (Math.floorMod(quarter - (sine ? 1 : 0), 4)) {
            case 0 -> 1;
            case 2 -> -1;
            default -> 0;
        };
    }

    @ParameterizedTest @CsvSource({"false,false", "true,false", "false,true", "true,true"})
    void signAndReciprocalUseTheFourSamplesAfterReopening(boolean sine, boolean centered, @TempDir Path dir)
            throws Exception {
        var source = FunctionFactory.createFunction1D(wave(sine, 4, 0, 0), 95, centered, "wave");
        for (var op : List.<Operation>of(new SignumOp(), new InvertOp())) {
            var ops = new ArrayList<>(List.of(op));
            var calc = new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                    new ArrayList<>(List.of(source)), ops);
            var path = dir.resolve(op.getClass().getSimpleName() + ".ssproj");
            ProjectIO.output(path.toFile(), calc).save();
            var read = ProjectIO.open(path.toFile());
            for (var item : List.of(source, calc.getFunction(), read.getFirst().getFunction(), read.getLast().getFunction())) {
                var real = item.getReal();
                for (int i = 0; i < real.length; ++i)
                    assertEquals(axis(sine, x(i, 95, centered)), real[i], 0, "sample " + i);
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void phaseCenterAndNegativePeriodsPreserveExactAxes(boolean sine) {
        for (double width : new double[]{-3.5, 4, 32, 15.25, 1024}) {
            for (int offset : new int[]{-9,-4,-1,0,1,3,7}) {
                var term = wave(sine, width, 1.25, 90 * offset);
                double[] x = new double[513];
                for (int k = -256; k <= 256; ++k) x[k + 256] = 1.25 + k * (width / 4);
                var output = term.create(x);
                for (int k = -256; k <= 256; ++k)
                    assertEquals(axis(sine, k + offset), output[k + 256], 0);
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void exactNodeDoesNotSwallowANearbyValue(boolean sine) {
        // At x=2.5, the spatial phase is 60 degrees.
        double phase = sine ? -60 : 30;
        double sign = sine ? 1 : -1;
        double[] samples = wave(sine, 12, .5, phase)
                .create(new double[]{Math.nextDown(2.5), 2.5, Math.nextUp(2.5)});
        assertTrue(samples[0]*sign < 0);
        assertEquals(0, samples[1], 0);
        assertTrue(samples[2]*sign > 0);
        for (double d : new double[]{-1,1}) {
            var moved = wave(sine, 12, Math.nextAfter(.5, d), phase).create(new double[]{2.5});
            assertTrue(moved[0]*sign*d < 0, "center");
            var phased = wave(sine, 12, .5, phase + d*Math.ulp(phase)).create(new double[]{2.5});
            assertTrue(phased[0]*sign*d > 0, "phase");
            var changed = wave(sine, Math.nextAfter(12.0, d * 100), .5, phase).create(new double[]{2.5});
            assertTrue(changed[0]*sign*d < 0, "period");
        }
    }

    @Test void centerStillMattersWhenAnEighthCycleCancelsThePhase() {
        for (double period : new double[]{.1, .3, 4.2, 17.3, -17.3}) {
            for (double amount : new double[]{0, Math.scalb(1.0, -120), -Math.scalb(1.0, -120)}) {
                double expected = -2 * Math.PI * amount / period;
                var samples = wave(true, period, amount, -45).create(new double[]{period / 8});
                assertEquals(expected, samples[0], Math.abs(expected) * 1e-15);
            }
        }
    }

    @Test void aTinyOffsetSurvivesManyPeriods() {
        double eps = Math.scalb(1.0, -90);
        double[] input = {0,4,-4,Math.scalb(1.0, 55)};
        var tiny = wave(true, 4, eps, 0).create(input);
        for (double v : tiny) assertEquals(-Math.PI / 2 * eps, v, eps * 1e-15);
        for (double v : wave(true, 4, 0, eps).create(input))
            assertEquals(Math.toRadians(eps), v, eps * 1e-15);
        for (double v : wave(false, Double.MIN_VALUE, 0, 0).create(input))
            assertEquals(1, v);
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void separableImageRetainsEmptyColumnsAndRings(boolean centered) {
        int w = 25, h = 19;
        for (boolean sine : new boolean[]{false,true}) {
            var factors = new ParameterBlock().addSource(wave(sine, 4, 0, 0))
                    .addSource(new ConstantFunctionTerm1D().getDefaultInstance());
            for (var product : List.of(new XYFunctionTerm2D(factors), new PolarFunctionTerm2D(factors))) {
                var samples = product.create(w, h, centered);
                var inv = new InvertOp().create(image(samples,new double[w*h],w,h,centered)).getReal();
                for (int row = 0; row < h; ++row) for (int col = 0; col < w; ++col) {
                    int x = x(col,w,centered), y = y(row,h,centered);
                    double r = product instanceof XYFunctionTerm2D ? x : Math.hypot(x, y);
                    if (r != Math.rint(r)) continue;
                    assertEquals(axis(sine, (int) r), samples[row*w+col], 0);
                    assertEquals(axis(sine, (int) r), inv[row*w+col], 0);
                }
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void aZeroPeriodCannotReplaceAGoodProject(boolean sine, @TempDir Path dir) throws Exception {
        var term = wave(sine, 4, 0, 0);
        var original = FunctionFactory.createFunction1D(term,32,true,"wave");
        var path = dir.resolve("valid.ssproj");
        ProjectIO.output(path.toFile(), original).save();
        var contents = Files.readAllBytes(path);
        term.setWidth(0);
        assertThrows(IllegalArgumentException.class, () -> term.create(new double[]{1}));
        assertThrows(java.io.IOException.class, () -> ProjectIO.output(path.toFile(), original).save());
        assertArrayEquals(contents, Files.readAllBytes(path));
    }
}
