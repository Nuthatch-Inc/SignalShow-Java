package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineTermsRule.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.event.*;
import java.awt.font.TextHitInfo;
import java.awt.image.renderable.ParameterBlock;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import signals.functionterm.*;
import signals.gui.*;
import signals.gui.datagenerator.*;
import signals.operation.SquaredMagnitudeOp;

/** Dispatch Swing keys to the focused component and let Swing resolve its bindings. */
class CalculatorKeyWorkflowTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    private Component view;
    private DataGeneratorCalculator strip;
    private HorizontalThumbnailList table;

    @BeforeEach void setup() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void cleanup() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (view instanceof Deconstructable panel) panel.deconstruct();
            else if (strip != null) strip.deconstruct();
        });
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private static <T> T find(Component root, Class<T> type, Predicate<T> match) {
        if (type.isInstance(root) && match.test(type.cast(root))) return type.cast(root);
        if (root instanceof Container group) for (Component child : group.getComponents()) {
            T result = find(child, type, match);
            if (result != null) return result;
        }
        return null;
    }

    private void open(boolean image) {
        var events = new GUIEventBroadcaster();
        var four = (ConstantFunctionTerm1D)new ConstantFunctionTerm1D().getDefaultInstance();
        four.setAmplitude(4);
        if (image) {
            var panel = new CreateFunctionPart2DPanel(events, false);
            panel.setIndices(16, 8, true);
            var xy = new XYFunctionTerm2D(new ParameterBlock().addSource(four)
                    .addSource(new ConstantFunctionTerm1D().getDefaultInstance()));
            panel.setFunctionPart2D(new FunctionPart2D(new ArrayList<>(List.of(xy)), getDefaultRule()));
            view = panel;
        } else {
            var panel = new CreateFunctionPart1DPanel(events, false);
            panel.setIndices(new double[]{-2, -1, 0, 1});
            panel.setFunctionPart1D(new FunctionPart1D(new ArrayList<>(List.of(four)), getDefaultRule()));
            view = panel;
        }
        strip = find(view, DataGeneratorCalculator.class, x -> true);
        table = find(strip, HorizontalThumbnailList.class, x -> true);
    }

    private boolean press(JComponent target, String key) {
        var stroke = KeyStroke.getKeyStroke(key);
        var event = new KeyEvent(target, KeyEvent.KEY_PRESSED, 1, stroke.getModifiers(), stroke.getKeyCode(),
                KeyEvent.CHAR_UNDEFINED);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(target, event);
        return event.isConsumed();
    }

    private JFormattedTextField amplitude() {
        var spinner = find(view, ParameterEditor.class, x -> x.getAccessibleContext().getAccessibleName().startsWith("A"));
        return ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
    }

    private void expect(double value) {
        double[] data = view instanceof CreateFunctionPart2DPanel image
                ? image.getFunctionPart2D().create(16, 8, true)
                : ((CreateFunctionPart1DPanel)view).getFunctionPart1D().create(4, true);
        for (double sample : data) assertEquals(value, sample);
    }

    private void enterTwo() {
        if (view instanceof CreateFunctionPart2DPanel image) image.setXYTerm();
        var palette = find(view, DataGeneratorSelectorPanel.class, p -> true).getList();
        for (int i = 0; i < palette.getModel().getSize(); i++) {
            if (((TextListItem)palette.getModel().getElementAt(i)).getValue() == ConstantFunctionTerm1D.class) {
                palette.setSelectedIndex(i);
                amplitude().setText("2");
                assertDoesNotThrow(amplitude()::commitEdit);
                return;
            }
        }
        fail("Constant missing");
    }

    @ParameterizedTest @CsvSource({
        "false,MINUS,3,2", "true,MINUS,3,2", "false,SUBTRACT,3,2", "true,SUBTRACT,3,2",
        "false,ADD,2,6", "true,ADD,2,6", "false,MULTIPLY,4,8", "true,MULTIPLY,4,8",
        "false,shift EQUALS,2,6", "true,shift EQUALS,2,6", "false,shift 8,4,8", "true,shift 8,4,8"
    })
    void arithmeticAndDeleteUseTheExistingExpressionActions(boolean image, String key, int operator, int answer)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image);
            assertTrue(press(table, key), key);
            enterTwo();
            assertArrayEquals(new int[]{FUNCTION_TERM, operator, FUNCTION_TERM}, strip.getCodeList());
            expect(answer);
            assertTrue(press(table, "BACK_SPACE"));
            assertArrayEquals(new int[]{FUNCTION_TERM, operator}, strip.getCodeList());
            assertTrue(press(table, "DELETE"));
            expect(4);
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void numbersAndCompositionBelongToTheirField(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image);
            var field = amplitude();
            var manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            manager.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_GAINED));
            try {
                field.selectAll();
                press(field, "MINUS");
                for (char c : "-2.5e".toCharArray()) {
                    manager.redispatchEvent(field, new KeyEvent(field, KeyEvent.KEY_TYPED, 1, 0, 0, c));
                }
                assertEquals("-2.5e", field.getText());
                assertTrue(press(field, "BACK_SPACE"));
                assertEquals("-2.5", field.getText());
                assertDoesNotThrow(field::commitEdit);
                expect(-2.5);
                field.selectAll();
                manager.redispatchEvent(field, new InputMethodEvent(field, InputMethodEvent.INPUT_METHOD_TEXT_CHANGED,
                        new AttributedString("-").getIterator(), 0, TextHitInfo.leading(1), null));
                manager.redispatchEvent(field, new InputMethodEvent(field, InputMethodEvent.INPUT_METHOD_TEXT_CHANGED,
                        new AttributedString("-3").getIterator(), 2, null, null));
                assertEquals("-3", field.getText());
                assertDoesNotThrow(field::commitEdit);
                expect(-3);
                assertArrayEquals(new int[]{FUNCTION_TERM}, strip.getCodeList());
            } finally { manager.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_LOST)); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void commandKeysAndDisabledActionsLeaveTheSignalAlone(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image);
            for (String key : List.of("meta MINUS", "ctrl MINUS", "meta BACK_SPACE", "ctrl BACK_SPACE",
                    "alt SUBTRACT", "meta ADD", "ctrl MULTIPLY")) press(table, key);
            assertArrayEquals(new int[]{FUNCTION_TERM}, strip.getCodeList());
            assertNotNull(strip.getActionMap().get("subtract"), "Subtraction should use the same action as the button");
            strip.getActionMap().get("subtract").setEnabled(false);
            strip.getActionMap().get("delete").setEnabled(false);
            for (String key : List.of("MINUS", "SUBTRACT", "BACK_SPACE", "DELETE")) press(table, key);
            assertArrayEquals(new int[]{FUNCTION_TERM}, strip.getCodeList());
            strip.setEnabled(false);
            for (String key : List.of("ADD", "MULTIPLY")) press(table, key);
            assertArrayEquals(new int[]{FUNCTION_TERM}, strip.getCodeList());
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void linkedReadOnlyTermStripsDoNotGainEditingKeys(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var events = new GUIEventBroadcaster();
            if (image) {
                var calculator = new FunctionCalculator2D(events, false);
                calculator.setIndices(8, 8, true);
                var zero = (FunctionTerm2D)new ZeroFunctionTerm2D().getDefaultInstance();
                calculator.setFunctionTerm2DList(new ArrayList<>(List.of(zero)), getDefaultRule());
                strip = calculator;
            } else {
                var calculator = new FunctionCalculator1D(events, false);
                calculator.setIndices(new double[]{0,1});
                var zero = (FunctionTerm1D)new ZeroFunctionTerm1D().getDefaultInstance();
                calculator.setFunctionTerm1DList(new ArrayList<>(List.of(zero)), getDefaultRule());
                strip = calculator;
            }
            table = find(strip, HorizontalThumbnailList.class, x -> true);
            for (String key : List.of("MINUS", "SUBTRACT", "ADD", "MULTIPLY", "BACK_SPACE", "DELETE")) {
                press(table, key);
                assertArrayEquals(new int[]{FUNCTION_TERM}, strip.getCodeList());
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void theOperationStripIdentifiesItsOwnDeleteAndProtectsEquals(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var events = new GUIEventBroadcaster();
            OperationCalculator calc = image ? new OperationCalculator2D(events) : new OperationCalculator1D(events);
            strip = calc;
            table = find(strip, HorizontalThumbnailList.class, x -> true);
            var action = strip.getActionMap().get("delete");
            var button = find(strip, JButton.class, b -> b.getAction() == action);
            assertEquals("Expression", table.getAccessibleContext().getAccessibleName());
            String description = table.getAccessibleContext().getAccessibleDescription();
            assertNotNull(description);
            assertTrue(description.contains("Backspace"));
            assertEquals("Delete from expression", button.getAccessibleContext().getAccessibleName());
            assertEquals("Delete from expression", button.getToolTipText());
            assertFalse(button.isEnabled());
            var op = new SquaredMagnitudeOp(new ParameterBlock());
            var ops = new ArrayList<Operation>(List.of(op));
            Function input = image ? image(new double[4], new double[4], 2, 2, true)
                    : FunctionFactory.createFunction1D(new double[4], new double[4], true, "line");
            calc.setList(new ArrayList<>(List.of(input)), ops,
                    new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops));
            assertTrue(button.isEnabled());
            assertTrue(press(table, "BACK_SPACE"));
            assertArrayEquals(new int[]{op.getPriority()}, strip.getCodeList());
            button.doClick(0);
            assertFalse(button.isEnabled());
            press(table, "BACK_SPACE");
            assertEquals(1, table.getListSize());
            assertEquals(0, table.getSelectedIndex());
        });
    }
}
