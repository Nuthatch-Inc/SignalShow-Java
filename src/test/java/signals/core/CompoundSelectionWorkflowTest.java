package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineTermsRule.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import signals.functionterm.*;
import signals.gui.*;
import signals.gui.datagenerator.*;
import signals.operation.SquaredMagnitudeOp;

/** Replay the Swing selection and field events without making a native window. */
class CompoundSelectionWorkflowTest extends MathAuditSupport {
    @TempDir Path directory;
    private Borders borders;
    private DataGeneratorCollections generators;
    private Function signal;
    private FunctionToolBar editor;
    private OperatorSystem linked;
    private Component view;
    private HorizontalThumbnailList strip;
    private int refreshes;

    @BeforeEach void prepareEditors() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void restoreEditors() throws Exception {
        if (editor != null) SwingUtilities.invokeAndWait(() -> {
            replace(null);
            editor.deconstruct();
        });
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private void replace(Component next) {
        if (view instanceof Deconstructable previous) previous.deconstruct();
        view = next;
    }

    private static <T> T find(Component root, Class<T> type, Predicate<T> match) {
        if (type.isInstance(root) && match.test(type.cast(root))) return type.cast(root);
        if (root instanceof Container c) for (var child : c.getComponents()) {
            T found = find(child, type, match);
            if (found != null) return found;
        }
        return null;
    }

    private static FunctionTerm1D term(AnalyticFunctionTerm1D prototype, double amplitude) {
        var term = (AnalyticFunctionTerm1D)prototype.getDefaultInstance();
        term.setAmplitude(amplitude);
        return term;
    }

    private static FunctionTerm2D xy(FunctionTerm1D x) {
        return new XYFunctionTerm2D(new ParameterBlock().addSource(x)
                .addSource(term(new ConstantFunctionTerm1D(), 1)));
    }

    // A Gaussian plus a cosine times a constant. The original center is 2 + 3 × 4.
    private void open(boolean image, boolean noise) {
        var first = noise ? (FunctionTerm1D)new BinomialNoiseFunctionTerm1D().getDefaultInstance()
                : term(new GaussianFunctionTerm1D(), 2);
        var second = term(new CosineFunctionTerm1D(), 3);
        var third = term(new ConstantFunctionTerm1D(), 4);
        var rule = new CombineTermsRule(new int[]{FUNCTION_TERM, ADD, FUNCTION_TERM, MULTIPLY, FUNCTION_TERM});
        var op = new SquaredMagnitudeOp(new ParameterBlock());
        if (image) {
            var a = new FunctionPart2D(new ArrayList<>(List.of(xy(first), xy(second), xy(third))), rule);
            var zero = (FunctionTerm2D)new ZeroFunctionTerm2D().getDefaultInstance();
            var b = new FunctionPart2D(new ArrayList<>(List.of(zero)), CombineTermsRule.getDefaultRule());
            signal = new RealImagFunction2D(a, b, "lesson", 33, 19, true);
            var toolbar = new ReImFunction2DToolBar(signal) {
                @Override public void setContent(Component c, String tab) { replace(c); }
                @Override protected void refreshLibrary() { refreshes++; }
            };
            editor = toolbar;
            toolbar.editPartA();
            linked = unary(signal, op);
        } else {
            var a = new FunctionPart1D(new ArrayList<>(List.of(first, second, third)), rule);
            var zero = (FunctionTerm1D)new ZeroFunctionTerm1D().getDefaultInstance();
            var b = new FunctionPart1D(new ArrayList<>(List.of(zero)), CombineTermsRule.getDefaultRule());
            signal = new RealImagFunction1D(a, b, "lesson", 95, true);
            var toolbar = new ReImFunction1DToolBar(signal) {
                @Override public void setContent(Component c, String tab) { replace(c); }
                @Override protected void refreshLibrary() { refreshes++; }
            };
            editor = toolbar;
            toolbar.editPartA();
            var ops = new ArrayList<Operation>(List.of(op));
            linked = new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                    new ArrayList<>(List.of(signal)), ops);
        }
        strip = find(view, HorizontalThumbnailList.class, x -> true);
        refreshes = 0;
    }

    private void click(String tooltip) {
        find(view, JButton.class, b -> tooltip.equals(b.getToolTipText())).doClick(0);
    }

    private JFormattedTextField field(String label) {
        var spinner = find(view, ParameterEditor.class, p -> p.getAccessibleContext().getAccessibleName().startsWith(label));
        return ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
    }

    private static void focus(JFormattedTextField field, boolean gained) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, gained ? FocusEvent.FOCUS_GAINED : FocusEvent.FOCUS_LOST));
    }

    private static void key(JComponent target, int condition, String key) {
        var binding = target.getInputMap(condition).get(KeyStroke.getKeyStroke(key));
        assertNotNull(binding, key);
        var action = target.getActionMap().get(binding);
        assertNotNull(action, key);
        assertTrue(action.isEnabled(), key);
        action.actionPerformed(new ActionEvent(target, 0, key));
    }

    private static void expect(Function input, Function output, double expected) {
        int index = input.isZeroCentered() ? input.getReal().length / 2 : 0;
        assertEquals(expected, input.getReal()[index], 1e-12);
        assertEquals(expected * expected, output.getReal()[index], 1e-12);
    }

    private void checkProject(double expected) throws Exception {
        var file = directory.resolve("lesson.ssproj").toFile();
        ProjectIO.output(file, linked).save();
        var restored = ProjectIO.open(file);
        var source = restored.getFirst().getFunction();
        assertEquals(signal.isZeroCentered(), source.isZeroCentered());
        assertArrayEquals(signal.getReal(), source.getReal());
        assertArrayEquals(signal.getImaginary(), source.getImaginary());
        expect(source, restored.getLast().getFunction(), expected);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void arrowsAndSelectionDoNotRecomputeTheSignalOrItsLinks(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image, false);
            var revision = signal.getID();
            var real = signal.getReal();
            var result = linked.getFunction();
            for (int i = 4; i >= 0; i--) {
                key(strip, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "LEFT");
                assertEquals(i, strip.getSelectedIndex());
            }
            strip.changeSelection(0, 3, false, false);
            assertEquals(revision, signal.getID());
            assertSame(real, signal.getReal());
            assertSame(result, linked.getFunction());
            assertEquals(0, refreshes);
            var amplitude = field("A");
            focus(amplitude, true);
            try {
                amplitude.selectAll();
                amplitude.replaceSelection("5");
                expect(signal, linked.getFunction(), 22);
                assertNotSame(result, linked.getFunction());
                key(amplitude, JComponent.WHEN_FOCUSED, "ESCAPE");
                expect(signal, linked.getFunction(), 14);
            } finally { focus(amplitude, false); }
        });
    }

    @ParameterizedTest @CsvSource({
        "false,true,2", "false,true,3", "false,false,2", "false,false,3",
        "true,true,2", "true,true,3", "true,false,2", "true,false,3",
        "false,false,-1", "true,false,-1", "false,false,-2", "true,false,-2", "false,false,-3", "true,false,-3"
    })
    void aDelayedBlurCannotChangeAnotherTermOrLeaveAnOldPreview(boolean image, boolean valid, int column)
            throws Exception {
        double expected = valid ? 19.25 : 14;
        SwingUtilities.invokeAndWait(() -> {
            open(image, false);
            strip.changeSelection(0, 1, false, false);
            var amplitude = field("A");
            focus(amplitude, true);
            try {
                amplitude.selectAll();
                amplitude.replaceSelection("7.2500");
                expect(signal, linked.getFunction(), 19.25);
                if (!valid) {
                    amplitude.setCaretPosition(amplitude.getText().length());
                    amplitude.replaceSelection("e");
                }
                if (column >= 0) strip.changeSelection(0, column, false, false);
                else if (column == -1) editor.editPartB();
                else {
                    // GUI.setToolBar and GUI.removeContent release these in opposite orders.
                    if (column == -2) replace(null);
                    editor.deconstruct();
                    editor = null;
                    if (column == -3) replace(null);
                }
                linked.getFunction();
            } finally { focus(amplitude, false); }
            assertEquals(3, signal.getPartA().getTermsList().size());
            if (column >= 0) assertNull(((CalculatorListItem)strip.getItemAt(2)).getValue());
            assertNull(signal.getPartA().problem());
            expect(signal, linked.getFunction(), expected);
        });
        checkProject(expected);
    }

    @Test void trialsCommitToTheBinomialBeforeChoosingTheCosine() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(false, true);
            strip.setSelected(1);
            var trials = field("Trials");
            focus(trials, true);
            try {
                trials.selectAll();
                trials.replaceSelection("25");
                strip.changeSelection(0, 3, false, false);
            } finally { focus(trials, false); }
            var terms = signal.getPartA().getTermsList();
            assertEquals(25, ((BinomialNoiseFunctionTerm1D)terms.getFirst()).getN());
            assertEquals(0, ((CosineFunctionTerm1D)terms.get(1)).getCenter());
        });
    }

    private void addConstant(boolean image, String action, String value) {
        click(action);
        if (image) find(view, CreateFunctionPart2DPanel.class, x -> true).setXYTerm();
        var palette = find(view, DataGeneratorSelectorPanel.class, p -> true).getList();
        for (int i = 0; i < palette.getModel().getSize(); i++) {
            if (((TextListItem)palette.getModel().getElementAt(i)).getValue() == ConstantFunctionTerm1D.class) {
                palette.setSelectedIndex(i);
                var amplitude = field("A");
                amplitude.setText(value);
                assertDoesNotThrow(amplitude::commitEdit);
                return;
            }
        }
        fail("No Constant available");
    }

    private void setDimension(String label, int size) {
        var control = find(view, JLabel.class, l -> l.getText() != null && l.getText().trim().equals(label));
        ((JComboBox<?>)control.getLabelFor()).setSelectedItem(size);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void resizeAndRemovalKeepTheInsertionPointAndPublishRealStructuralEdits(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image, false);
            strip.setSelected(3);
            setDimension(image ? "Width:" : "Dimension:", 64);
            if (image) setDimension("Height:", 32);
            find(view, JCheckBox.class, c -> "Zero-Centered".equals(c.getText())).doClick(0);
            assertEquals(image ? 64*32 : 64, signal.getReal().length);
            assertFalse(signal.isZeroCentered());
            assertEquals(3, strip.getSelectedIndex());
            expect(signal, linked.getFunction(), 14);

            // A modifier-click on the active cell uses JTable's toggle path.
            strip.changeSelection(0, 5, false, false);
            strip.changeSelection(0, 5, true, false);
            click("Delete from expression");
            assertEquals(4, strip.getSelectedIndex());
            assertNull(signal.getFunction());
            assertNull(linked.getFunction());
            var calculator = find(view, DataGeneratorCalculator.class, c -> true);
            key(calculator, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "DELETE");
            expect(signal, linked.getFunction(), 5);
            for (int i = 0; i < 3; i++) click("Delete from expression");
            assertEquals(0, strip.getSelectedIndex());
            expect(signal, linked.getFunction(), 0);
            click("Delete from expression");
            assertEquals(1, strip.getListSize());

            addConstant(image, "New Term", "6.5");
            addConstant(image, "Add", "0.25");
            addConstant(image, "Multiply", "2");
            expect(signal, linked.getFunction(), 7);
            strip.setSelected(0);
            click("Open Parenthesis");
            assertNull(linked.getFunction());
            strip.setSelected(4);
            click("Closed Parenthesis");
            expect(signal, linked.getFunction(), 13.5);
        });
        checkProject(13.5);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void togglingAnOperationCannotInsertBeforeEquals(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(image, false);
            OperationCalculator calculator = image ? new OperationCalculator2D(new GUIEventBroadcaster())
                    : new OperationCalculator1D(new GUIEventBroadcaster());
            try {
                var op = new SquaredMagnitudeOp(new ParameterBlock());
                var ops = new ArrayList<Operation>(List.of(op));
                var rule = new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops);
                calculator.setList(new ArrayList<>(List.of(signal)), ops, rule);
                var terms = find(calculator, HorizontalThumbnailList.class, v -> true);
                terms.changeSelection(0, 1, false, false);
                terms.changeSelection(0, 1, true, false);
                calculator.addLeftParenSymbol();
                assertEquals(0, ((CalculatorListItem)terms.getItemAt(0)).getCode());
                assertArrayEquals(new int[]{op.getPriority(), CombineOpsRule.LEFT_PAREN, CombineOpsRule.FUNCTION},
                        calculator.getCodeList());
            } finally { calculator.deconstruct(); }
        });
    }
}
