package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.text.ParseException;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.datagenerator.GUIEvent;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.datagenerator.GUIEventListener;
import signals.operation.ArrayMath;
import signals.operation.ComplementFilterOp;

class ComplementOrderWorkflowTest extends MathAuditSupport {
    private static JSpinner orderField(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JSpinner spinner) return spinner;
            if (component instanceof Container child) {
                JSpinner found = orderField(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    void oneStepMeansOneOrderAndInvalidTextLeavesTheLastAppliedValue() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComplementFilterOp op = new ComplementFilterOp(new ParameterBlock());
            var panel = op.getOptionsInterface();
            int[] changes = {0};
            GUIEventListener observer = event -> {
                if (event.getDescriptor() == GUIEvent.Descriptor.PARAM_CHANGED) changes[0]++;
            };
            var broadcaster = new GUIEventBroadcaster();
            broadcaster.addGUIEventListener(observer);
            panel.setBroadCaster(broadcaster);
            JSpinner spinner = orderField(panel);
            assertNotNull(spinner);
            var field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
            assertEquals("Order", spinner.getAccessibleContext().getAccessibleName());
            assertEquals("Order", field.getAccessibleContext().getAccessibleName());
            spinner.setValue(spinner.getNextValue());
            assertEquals(2, op.getValue(0));
            assertEquals(1, changes[0]);
            field.setText("10000");
            assertEquals(10000, op.getValue(0));
            assertEquals(2, changes[0]);
            for (String invalid : new String[]{"2.5", "-1", "1200x"}) {
                field.setText(invalid);
                assertThrows(ParseException.class, spinner::commitEdit);
                assertEquals(10000, op.getValue(0));
            }
            assertEquals(2, changes[0]);
            field.setText("0");
            assertEquals(0, op.getValue(0));
            assertNull(spinner.getPreviousValue());
            assertEquals(3, changes[0]);
            broadcaster.removeGUIEventListener(observer);
        });
    }

    @Test
    void displayAndFilterRetainTheSamePhaseThresholdAndAxisConventions() {
        double threshold = 1e-10, below = Math.nextDown(threshold);
        double[] real = {-1, -threshold, -below, below, below, 3, 0};
        double[] imag = {0, below, 0, threshold, -threshold, 4, 0};
        double[] phase = {-Math.PI, -Math.PI, 0, Math.PI / 2, -Math.PI / 2, Math.atan2(4, 3), 0};
        assertArrayEquals(phase, ArrayMath.phase(real, imag), 1e-15);
        var op = new ComplementFilterOp(new ParameterBlock());
        for (int i = 0; i < real.length; i++) {
            Function bin = FunctionFactory.createFunction1D(new double[]{real[i]}, new double[]{imag[i]}, false, "one bin");
            Function result = op.create(bin);
            double gain = i == real.length - 1 ? 2 : 1;
            assertEquals(gain * Math.cos(phase[i]), result.getReal()[0], 1e-15);
            assertEquals(-gain * Math.sin(phase[i]), result.getImaginary()[0], 1e-15);
        }
    }

    @ParameterizedTest
    @CsvSource({"0,0", "1,0", "8,20", "9,20", "100000,0", "100000,20"})
    void finiteSeriesIncludesTheZeroMagnitudeLimit(int order, int exponent) {
        // The unitary spectrum is [1, delta, 1, delta]. Even bins have gain 1.
        double delta = exponent == 0 ? 0 : Math.scalb(1.0, -exponent);
        double sum = 1, power = 1;
        for (int p = 0; p < order; p++) {
            power *= 1 - delta;
            sum += power;
        }
        ComplementFilterOp op = new ComplementFilterOp(new ParameterBlock());
        op.setValue(0, order);
        for (boolean centered : new boolean[] { false, true }) {
            double[] real = new double[4];
            real[index(0, 0, 4, 1, centered)] = 1 + delta;
            real[index(2, 0, 4, 1, centered)] = 1 - delta;
            Function signal = FunctionFactory.createFunction1D(real, new double[4], centered, "pair");
            Function result = op.create(signal);
            assertEquals(1 + sum, result.getReal()[index(0, 0, 4, 1, centered)], 1e-8);
            assertEquals(1 - sum, result.getReal()[index(2, 0, 4, 1, centered)], 1e-8);
            assertArrayEquals(new double[4], result.getImaginary(), 1e-9);
        }
    }

    @Test
    void saveReopenAndEditLargeOrderOnAnOddRectangle(@TempDir Path folder) throws Exception {
        int width = 15, height = 9;
        double[] impulse = new double[width * height];
        impulse[index(2, 1, width, height, true)] = 1;
        var source = image(impulse, new double[impulse.length], width, height, true);
        var operation = new ComplementFilterOp(new ParameterBlock());
        operation.setValue(0, 10000);
        var chain = unary(source, operation);
        var target = folder.resolve("complement.ssproj").toFile();
        ProjectIO.output(target, chain).save();
        var restored = (OperatorSystem2D) ProjectIO.open(target).getLast();
        var recovered = (ComplementFilterOp) restored.getOpList().getFirst();
        assertEquals(10000, recovered.getValue(0));
        double[] expected = new double[impulse.length];
        expected[index(-2, -1, width, height, true)] = Math.sqrt(impulse.length);
        for (int order : new int[]{10000, 3}) {
            recovered.setValue(0, order);
            restored.freeMemory();
            assertImage(restored.getFunction(), expected, new double[impulse.length], width, height, true);
        }
    }
}
