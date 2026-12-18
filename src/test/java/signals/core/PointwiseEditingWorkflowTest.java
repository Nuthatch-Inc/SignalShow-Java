package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.gui.ParameterEditor;
import signals.operation.*;

class PointwiseEditingWorkflowTest extends MathAuditSupport {
    private static Function samples(boolean image) {
        double[] r = {3, 0, 1, -2, .5, -.75}, i = {4, 0, -3, .5, -.75, .5};
        return image ? FunctionFactory.createFunction2D(r, i, true, "A", 3, 2)
                : FunctionFactory.createFunction1D(r, i, true, "A");
    }

    private static OperatorSystem link(boolean image, FunctionProducer input, UnaryOperation op) {
        if (image) return unary(input, op);
        var ops = new ArrayList<Operation>(List.of(op));
        return new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                new ArrayList<>(List.of(input)), ops);
    }

    private static List<ParameterEditor> fields(Container panel) {
        var result = new ArrayList<ParameterEditor>();
        for (var child : panel.getComponents()) {
            if (child instanceof ParameterEditor editor) result.add(editor);
            else if (child instanceof Container nested) result.addAll(fields(nested));
        }
        return result;
    }

    private static JFormattedTextField text(ParameterEditor spinner) {
        return ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
    }

    private static void focus(JFormattedTextField field, boolean gained) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, gained ? FocusEvent.FOCUS_GAINED : FocusEvent.FOCUS_LOST));
    }

    private static String localDecimals(String text) {
        return text.replace('.', java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator());
    }

    private static void type(ParameterEditor spinner, String value, String finish, boolean valid) {
        var field = text(spinner);
        focus(field, true);
        try {
            field.selectAll();
            for (char character : localDecimals(value).toCharArray()) field.replaceSelection(String.valueOf(character));
            assertEquals(valid, field.isEditValid(), value);
            if (!finish.equals("blur")) {
                var key = field.getInputMap().get(KeyStroke.getKeyStroke(finish));
                var action = field.getActionMap().get(key);
                assertTrue(action.isEnabled(), finish);
                action.actionPerformed(new ActionEvent(field, ActionEvent.ACTION_PERFORMED, finish));
                assertTrue(field.isEditValid());
            }
        } finally {
            focus(field, false);
        }
        assertTrue(field.isEditValid());
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void preciseLabelsAndSignedThresholdSurviveProjectReload(boolean image, @TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var source = samples(image);
            var offset = (OffsetOp)new OffsetOp().getDefaultInstance();
            var parts = fields(offset.getOptionsInterface());
            assertEquals("Real (a)", text(parts.get(0)).getAccessibleContext().getAccessibleName());
            assertEquals("Imaginary (b)", text(parts.get(1)).getAccessibleContext().getAccessibleName());
            type(parts.get(0), "0.0001", "ENTER", true);
            type(parts.get(1), "-0.0002", "blur", true);
            var scale = (ScaleOp)new ScaleOp().getDefaultInstance();
            var factors = fields(scale.getOptionsInterface());
            type(factors.get(0), "0", "ENTER", true);
            type(factors.get(1), "-2", "ENTER", true);
            var negate = (NegateOp)new NegateOp().getDefaultInstance();
            var linked = link(image, link(image, link(image, source, offset), scale), negate);
            var file = folder.resolve("nested.ssproj").toFile();
            assertDoesNotThrow(() -> ProjectIO.output(file, linked).save());
            var copy = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            for (var operation : List.of(linked, copy)) {
                var result = operation.getFunction();
                assertEquals(localDecimals("Negate(Scale [0 - 2i](Offset [0.0001 - 0.0002i](A)))"), result.getLongDescriptor());
                for (int k = 0; k < 6; k++) {
                    assertEquals(-2 * (source.getImaginary()[k] - .0002), result.getReal()[k]);
                    assertEquals(2 * (source.getReal()[k] + .0001), result.getImaginary()[k]);
                }
            }
            var threshold = (ThresholdOp)new ThresholdOp().getDefaultInstance();
            var levels = fields(threshold.getOptionsInterface());
            type(levels.get(0), "-3", "ENTER", true);
            type(levels.get(1), "7", "ENTER", true);
            var mask = link(image, source, threshold);
            assertDoesNotThrow(() -> ProjectIO.output(file, mask).save());
            var saved = assertDoesNotThrow(() -> ProjectIO.open(file)).getLast().getFunction();
            assertEquals(localDecimals("Threshold [each channel, ≥ 0.5 → -3, below → 7](A)"), saved.getCompactDescriptor());
            assertArrayEquals(new double[]{-3,7,-3,7,-3,7}, saved.getReal());
            assertArrayEquals(new double[]{-3,7,7,-3,7,-3}, saved.getImaginary());
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void reversedSavedClipIsPreservedUntilTheStudentRepairsTheCopy(boolean image, @TempDir Path folder)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var clip = (ClipOp)new ClipOp().getDefaultInstance();
            clip.setValue(0, 2);
            var file = folder.resolve("legacy.ssproj").toFile();
            var signal = link(image, samples(image), clip);
            assertDoesNotThrow(() -> ProjectIO.output(file, signal).save());
            var opened = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            double[] legacy = {1,2,2,2,2,2};
            assertArrayEquals(legacy, opened.getFunction().getReal());
            var copy = opened.clone();
            var operation = (ClipOp)copy.getOpList().getFirst();
            var panel = operation.getOptionsInterface();
            var explanation = (JLabel)panel.getComponent(0);
            assertTrue(explanation.getText().contains("Reversed limits"));
            assertTrue(copy.getFunction().getCompactDescriptor().contains("reversed limits"));
            var fields = fields(panel);
            type(fields.get(0), "3", "ENTER", false);
            assertEquals(2, operation.getValue(0));
            type(fields.get(0), "-1", "ENTER", true);
            assertFalse(explanation.getText().contains("Reversed limits"));
            type(fields.get(1), "-2", "blur", false);
            assertEquals(1, operation.getValue(1));
            copy.freeMemory();
            assertDoesNotThrow(() -> ProjectIO.output(file, copy).save());
            var repaired = assertDoesNotThrow(() -> ProjectIO.open(file)).getLast().getFunction();
            assertArrayEquals(new double[]{1,0,1,-1,.5,-.75}, repaired.getReal());
            assertArrayEquals(new double[]{1,0,-1,.5,-.75,.5}, repaired.getImaginary());
            assertArrayEquals(legacy, opened.getFunction().getReal());
            assertEquals(2, ((ClipOp)opened.getOpList().getFirst()).getValue(0));
        });
    }

    @Test void clipLimitsFollowEachOtherWithoutBlockingAValidReplacementRange() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var op = (ClipOp)new ClipOp().getDefaultInstance();
            var fields = fields(op.getOptionsInterface());
            type(fields.get(0), "2", "ENTER", false);
            assertEquals(0, op.getValue(0));
            type(fields.get(1), "3", "ENTER", true);
            type(fields.get(0), "2", "ENTER", true);
            assertArrayEquals(new double[]{3,2,2,2,2,2}, op.create(samples(false)).getReal());
            type(fields.get(1), "2", "ENTER", true);
            assertNull(fields.get(1).getPreviousValue());
            assertNull(fields.get(0).getNextValue());
        });
    }

    @Test void invalidTypingRestoresTheCommittedValueAcrossDecimalControls() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (var op : List.of(new ScaleOp(), new OffsetOp(), new ThresholdOp(), new ClipOp(), new ExponentOp())) {
                var editor = fields(op.getOptionsInterface()).getFirst();
                type(editor, ".125", "ENTER", true);
                for (var action : List.of("ENTER", "ESCAPE", "blur")) {
                    type(editor, op instanceof ClipOp ? "2" : "200000", action, false);
                    assertEquals(.125, ((ParametricOperation)op).getValue(0));
                    assertEquals(.125, editor.getValue());
                    assertEquals(localDecimals("0.125"), text(editor).getText());
                }
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void wideSavedSettingsReopenAndAcceptAnOrdinaryReplacement(boolean image, @TempDir Path folder)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (var template : List.of(new ScaleOp(), new OffsetOp(), new ThresholdOp(), new ClipOp(), new ExponentOp())) {
                var op = (UnaryOperation)template.getDefaultInstance();
                ((ParametricOperation)op).setValue(0, -2500000);
                var file = folder.resolve("wide.ssproj").toFile();
                assertDoesNotThrow(() -> ProjectIO.output(file, link(image, samples(image), op)).save());
                var saved = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
                var reopened = saved.getOpList().getFirst();
                var field = fields(reopened.getOptionsInterface()).getFirst();
                assertEquals(-2500000., field.getValue());
                type(field, "0.0001", "ENTER", true);
                assertEquals(.0001, ((ParametricOperation)reopened).getValue(0));
                saved.freeMemory();
                assertTrue(saved.getFunction().getCompactDescriptor().contains(localDecimals("0.0001")));
            }
        });
    }

    @Test void helpExplainsNegationReciprocalAndThresholdEquality() throws Exception {
        for (var term : List.of(new ScaleOp(), new OffsetOp(), new NegateOp(), new InvertOp(),
                new ThresholdOp(), new ClipOp(), new SubtractMeanOp())) {
            var kit = new HTMLEditorKit();
            var doc = kit.createDefaultDocument();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(term.getTypeModel().getDocPath()),
                    StandardCharsets.UTF_8)) {
                kit.read(reader, doc, 0);
            }
            String text = doc.getText(0, doc.getLength()).replaceAll("\\s+", " ");
            assertTrue(text.contains("Try it.") || text.contains("Reverse both signs"), text);
        }
        var reciprocal = new InvertOp().create(samples(false));
        assertEquals(.12, reciprocal.getReal()[0]);
        assertEquals(-.16, reciprocal.getImaginary()[0]);
        assertEquals(0, reciprocal.getReal()[1]);
        assertEquals(0, reciprocal.getImaginary()[1]);
        assertTrue(reciprocal.getCompactDescriptor().contains("zero stays zero"));
    }
}
