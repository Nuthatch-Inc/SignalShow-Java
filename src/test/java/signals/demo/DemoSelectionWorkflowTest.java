package signals.demo;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import signals.core.Core;
import signals.core.DisplayOptions;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.FunctionCreationOptions;
import signals.core.FunctionFactory;
import signals.functionterm.ConstantFunctionTerm1D;
import signals.functionterm.CosineFunctionTerm1D;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.VerticalThumbnailList;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;

class DemoSelectionWorkflowTest {
    private final Map<Field, Object> previous = new HashMap<>();

    private void install(String name, Object value) throws Exception {
        Field field = Core.class.getDeclaredField(name);
        field.setAccessible(true);
        previous.put(field, field.get(Core.get()));
        field.set(Core.get(), value);
    }

    @BeforeEach void setUp() throws Exception {
        install("functionCreationOptions", new FunctionCreationOptions());
        install("displayOptions", new DisplayOptions());
        install("colors", new Colors());
        install("borders", new Borders());
    }

    @AfterEach void restore() throws Exception {
        for (var entry : previous.entrySet()) entry.getKey().set(Core.get(), entry.getValue());
    }

    private static Function1D constant(int count) {
        var term = (ConstantFunctionTerm1D)new ConstantFunctionTerm1D().getDefaultInstance();
        term.setAmplitude(2);
        return (Function1D)FunctionFactory.createFunction1D(term, count, true, "Two");
    }

    private static Function image(int w, int h) {
        double[] samples = new double[w * h];
        samples[0] = 1;
        return FunctionFactory.createFunction2D(samples, new double[samples.length], true, "Image", w, h);
    }

    private static VerticalThumbnailList list(Function... choices) {
        var result = new VerticalThumbnailList();
        result.setSelecting(false);
        for (var choice : choices) result.addItem(choice);
        return result;
    }

    private static Action accept() {
        return new AbstractAction("OK") {
            public void actionPerformed(ActionEvent e) {}
        };
    }

    @Test void selectingMatchingInputsRestoresOkAndNormalizationFeedbackTracksTheCheckbox() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var first = list(constant(32));
            var cosine = (CosineFunctionTerm1D)new CosineFunctionTerm1D().getDefaultInstance();
            var tone = FunctionFactory.createFunction1D(cosine, 32, true, "Cosine");
            var bad = new double[32];
            bad[7] = Double.NaN;
            var second = list(FunctionFactory.createFunction1D(bad, new double[32], true, "Invalid"),
                    constant(32), tone, constant(16));
            var normalize = new JCheckBox("Normalize Filter/Reference", true);
            Action ok = accept();
            var choices = new ConvolveDemoSetup.Choices(first, second, normalize, ok, new ConvolveOp(null));
            assertFalse(ok.isEnabled());
            assertTrue(choices.status.getText().contains("32 and 16"));
            assertEquals(choices.status.getText(), second.getAccessibleContext().getAccessibleDescription());
            second.selectPrev();
            assertTrue(ok.isEnabled());
            assertTrue(choices.status.getText().contains("Real samples stay unscaled"));
            normalize.doClick(0);
            assertTrue(choices.status.getText().isBlank());
            normalize.doClick(0);
            assertTrue(choices.status.getText().contains("near zero"));
            second.selectPrev();
            assertTrue(choices.status.getText().isBlank());
            assertNull(second.getAccessibleContext().getAccessibleDescription());
            second.selectPrev();
            assertFalse(ok.isEnabled());
            assertTrue(choices.status.getText().contains("finite samples"));
            second.clearSelection();
            assertFalse(choices.refresh());
            assertTrue(choices.status.getText().contains("complete signals"));
            second.setSelectedIndex(1);
            assertTrue(ok.isEnabled());
        });
    }

    @Test void equalPixelCountsWithDifferentDimensionsRemainIncompatible() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var a = image(8, 16);
            var b = image(16, 8);
            var second = list(a, b);
            var ok = accept();
            var op = new CorrelateOp(null);
            var choices = new ConvolveDemoSetup.Choices(list(a), second, new JCheckBox(), ok, op);
            assertFalse(ok.isEnabled());
            assertTrue(choices.status.getText().contains("8 × 16 and 16 × 8"));
            second.selectPrev();
            assertTrue(ok.isEnabled());
            var model = new ConvolutionModel2D(a, b, false, op, 0, true, false);
            assertTrue(assertInstanceOf(JLabel.class, model.view()).getText().contains("return to this demo"));
            model.setInput2(a);
            assertInstanceOf(Convolve2D.class, model.view()).deconstruct();
        });
    }

    @Test void changingAStoredInputSizeDoesNotStrandTheDemo() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var input = constant(32);
            var cosine = (CosineFunctionTerm1D)new CosineFunctionTerm1D().getDefaultInstance();
            var kernel = FunctionFactory.createFunction1D(cosine, 32, true, "Cosine");
            var model = new ConvolutionModel1D(input, kernel, true, new ConvolveOp(null), 0, true, true);
            input.setDimension(16);
            assertTrue(assertInstanceOf(JLabel.class, model.view()).getText().contains("16 and 32"));
            input.setDimension(32);
            var recovered = assertInstanceOf(Convolve1D.class, model.view());
            try {
                var banner = ((BorderLayout)recovered.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
                assertTrue(assertInstanceOf(JLabel.class, banner).getText().contains("near zero"));
            } finally {
                recovered.deconstruct();
            }
        });
    }
}
