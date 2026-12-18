package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.operation.FourierTransformOp;

class SquareWaveWorkflowTest extends MathAuditSupport {
    private static SquareWaveFunctionTerm1D wave(double amplitude, double center, double width, double degrees) {
        return new SquareWaveFunctionTerm1D(new ParameterBlock().add(amplitude).add(center).add(width).add(degrees));
    }

    private static FunctionPart1D part(FunctionTerm1D term) {
        return new FunctionPart1D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
    }

    @Test void zeroAtBothEdgesAndNoToleranceBand() {
        var regular = (SquareWaveFunctionTerm1D) new SquareWaveFunctionTerm1D().getDefaultInstance();
        assertArrayEquals(new double[]{0,0,1,0,0,1,0},
                regular.create(new double[]{-40,-8,0,8,24,32,40}));
        assertArrayEquals(new double[]{1,0,-1,-1,0,1}, regular.create(new double[]{
                Math.nextDown(8.),8,Math.nextUp(8.),Math.nextDown(24.),24,Math.nextUp(24.)}));
        assertArrayEquals(new double[]{-2,0,2}, wave(-2,.5,12,30).create(
                new double[]{Math.nextDown(2.5),2.5,Math.nextUp(2.5)}));
        assertArrayEquals(new double[]{2,0,-2}, wave(2,.5,-12,-30).create(
                new double[]{Math.nextDown(2.5),2.5,Math.nextUp(2.5)}));
        assertArrayEquals(new double[]{1,-1}, wave(1,Double.MIN_VALUE,4,0).create(new double[]{1,3}));
    }

    @Test void equationUsesTheSameCoordinatesAndPhaseAsTheSamples() {
        var shifted = wave(.000125, -.00025, .0005, 30);
        assertEquals("0.000125 × SGN[cos[2π((x + 0.00025) / 0.0005) + π/6]]", part(shifted).getEquation());
        assertEquals("SGN[cos[2π(x/4) - π/2]]", part(wave(1,0,4,-90)).getEquation());
        assertEquals("SGN[cos[2π(x/4) + 12.5π/180]]", part(wave(1,0,4,12.5)).getEquation());
        assertEquals("SGN[cos[2π(x/4)]]", part(wave(1,0,4,0)).getEquation());
        assertEquals(3, Core.getDisplayOptions().getFormat().getMaximumFractionDigits());
    }

    @Test void undefinedPeriodDoesNotPublishOrReplaceAProject(@TempDir Path dir) throws Exception {
        var term = wave(1,0,32,0);
        var source = FunctionFactory.createFunction1D(term, 32, true, "period");
        var file = dir.resolve("period.ssproj").toFile();
        ProjectIO.output(file,source).save();
        term.setWidth(0);
        assertThrows(IllegalArgumentException.class, () -> term.create(32,true));
        assertThrows(java.io.IOException.class, () -> ProjectIO.output(file,source).save());
        assertArrayEquals(wave(1,0,32,0).create(32,true), ProjectIO.open(file).getLast().getFunction().getReal());
    }

    @Test void shiftedQuarterTurnsRepeatInBothDirections() {
        for (int width : new int[]{4, -4, 12, 32}) for (int phase : new int[]{-450, -90, 0, 90, 180, 810}) {
            var term = wave(3, -2, width, phase);
            double[] x = new double[513], expected = new double[513];
            for (int i=0; i<x.length; i++) {
                int quarter = i - 256;
                x[i] = -2 + quarter * (width / 4);
                expected[i] = new double[]{3,0,-3,0}[Math.floorMod(quarter + phase/90,4)];
            }
            assertArrayEquals(expected, term.create(x));
        }
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void quadratureToneHasOneFftPeakBeforeAndAfterReopening(boolean centered, @TempDir Path dir) throws Exception {
        int n = 32;
        var source = new RealImagFunction1D(part(wave(1,0,4,0)),part(wave(1,0,4,-90)), "Square pair", n, centered);
        var op = new FourierTransformOp(null);
        var ops = new ArrayList<Operation>(List.of(op));
        var root = new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(),CombineOpsRule.FUNCTION},ops),
                new ArrayList<>(List.of(source)),ops);
        var file = dir.resolve("square.ssproj").toFile();
        ProjectIO.output(file, root).save();
        var reopened = (OperatorSystem1D) ProjectIO.open(file).getLast();
        for (var chain : List.of(root, reopened)) {
            var input = (Function1D) chain.getInputList().getFirst();
            var result = chain.getFunction();
            for (int i = 0; i<n; i++) {
                int k = centered ? i-n/2 : i;
                assertEquals(new double[]{1,0,-1,0}[i%4],input.getReal()[i]);
                assertEquals(new double[]{0,1,0,-1}[i%4],input.getImaginary()[i]);
                assertEquals(k==8 ? Math.sqrt(n) : 0,result.getReal()[i],1e-12);
                assertEquals(0,result.getImaginary()[i],1e-12);
            }
        }
    }
}
