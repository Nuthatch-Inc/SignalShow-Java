package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import signals.operation.*;

class DivisionModeTest extends MathAuditSupport {
    private static Function trace(double... x) {
        return FunctionFactory.createFunction1D(x, new double[x.length], false, "trace");
    }

    @Test void neverEstimateAcrossTheSeamBetweenImageRows() {
        // With two rows no vertical centered difference exists at either edge.
        Function a = image(new double[]{2, 4, 0, 3, 0, 9}, new double[6], 3,2,true);
        Function b = image(new double[]{1, 2, 0, 1, 0, 3}, new double[6], 3,2,true);
        var quotient = new DivideOp(null).create(a,b);
        assertArrayEquals(new double[]{2, 2, 0, 3, 3, 3}, quotient.getReal());
    }

    @Test void aPoleCannotBecomeASmoothCrossingByLookingAtItsNeighbors() {
        var quotient = new DivideOp(null).create(trace(2, 7, 0, 6), trace(1, 0, 0, 3));
        assertEquals(0, quotient.getReal()[1]);
        assertEquals(0, quotient.getImaginary()[1]);
    }

    @Test void useTheOtherAxisForAColumnWithASharedZero() {
        var denominator = image(new double[]{1,1,1, 0,0,0, -1,-1,-1}, new double[9], 3,3,false);
        var numerator = image(new double[]{2,2,2, 0,0,0, -2,-2,-2},
                new double[]{3,3,3, 0,0,0, -3,-3,-3},3,3,false);
        var result = new DivideOp(null).create(numerator,denominator);
        for (int k = 0; k < 9; k++) {
            assertEquals(2, result.getReal()[k]);
            assertEquals(3, result.getImaginary()[k]);
        }
    }

    @Test void aTwoByTwoCornerHasNoCentralDifference() {
        double[] x = {1, 0, -1, 1};
        var z = image(x, new double[4], 2, 2, false);
        assertArrayEquals(new double[]{1, 0, 1, 1}, new DivideOp(null).create(z,z).getReal());
    }

    @Test void aFiniteLimitCanSurviveOverflowInTheDifferences() {
        var z = trace(-1e308,0,1e308);
        assertArrayEquals(new double[]{1,1,1}, new DivideOp(null).create(z,z).getReal());
    }

    @Test void regularizedAppliesTheFloorToSquaredMagnitude() {
        var op = new DivideOp(null);
        op.setSelected(true);
        var a = FunctionFactory.createFunction1D(new double[]{2, 3, 2, 2}, new double[]{-1,4,1,1}, true, "a");
        var b = FunctionFactory.createFunction1D(new double[]{3e-6,0,3e-5,3}, new double[]{4e-6,0,4e-5,4}, true, "b");
        var result = op.create(a,b);
        assertArrayEquals(new double[]{20000,0,40000,.4}, result.getReal(), 1e-9);
        assertArrayEquals(new double[]{-110000,0,-20000,-.2}, result.getImaginary(), 1e-9);
        assertArrayEquals(new double[]{3e-6,0,3e-5,3}, b.getReal());
    }

    @Test void tinyProductsStillGiveRepresentableRegularizedAnswers() {
        var op = new DivideOp(null);
        op.setSelected(true);
        var result = op.create(trace(1e-200, 1e200), trace(1e-128, 1e-310));
        assertEquals(1e-318, result.getReal()[0], Double.MIN_VALUE);
        assertEquals(1e-100, result.getReal()[1], 1e-113);
        assertArrayEquals(new double[2], result.getImaginary());
    }

    @Test void reopenedOptionControlsBothDimensions(@TempDir Path directory) throws Exception {
        for (boolean grid : new boolean[]{false,true}) for (boolean centered : new boolean[]{false,true}) {
            var op = new DivideOp(null);
            SwingUtilities.invokeAndWait(() -> {
                var toggle = (JCheckBox) op.getOptionsInterface().getComponent(0);
                assertFalse(toggle.isSelected());
                toggle.doClick(0);
            });
            assertTrue(op.isSelected());
            double[] x = {-1,0,1, -2,0,2};
            var signal = grid ? image(x,new double[6],3,2,centered)
                    : FunctionFactory.createFunction1D(x,new double[6],centered,"sample");
            var inputs = new ArrayList<FunctionProducer>(List.of(signal,signal));
            var ops = new ArrayList<Operation>(List.of(op));
            var rule = new CombineOpsRule(new int[]{1,op.getPriority(),1},ops);
            OperatorSystem root = grid ? new OperatorSystem2D(rule,inputs,ops) : new OperatorSystem1D(rule,inputs,ops);
            var file = directory.resolve("division.ssproj").toFile();
            ProjectIO.output(file,root).save();
            var copy = (OperatorSystem) ProjectIO.open(file).getLast();
            assertTrue(((DivideOp)copy.getOpList().getFirst()).isSelected());
            assertEquals(centered, copy.getFunction().isZeroCentered());
            assertArrayEquals(new double[]{1,0,1,1,0,1},copy.getFunction().getReal());
        }
    }
}
