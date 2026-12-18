package signals.action;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.event.FocusEvent;
import java.awt.image.renderable.ParameterBlock;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.core.*;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.PendingParameter;
import signals.gui.datagenerator.EditAnalyticFunctionTermPanel2D;
import signals.gui.datagenerator.GUIEvent;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.io.OutputFile;
import signals.operation.PhaseDetourHologramOp;
import signals.operation.ScaleOp;

/** Exercise the Save worker around Swing's temporary dialog focus loss. No native chooser. */
class ProjectParameterWorkflowTest {
    private final Map<Field, Object> previous = new LinkedHashMap<>();
    private OutputFile destination;
    private PendingParameter pending;
    private FunctionProducer selected;
    private JFormattedTextField field;
    private int published;
    private boolean current = true;
    @TempDir Path folder;

    @BeforeEach void setup() throws Exception {
        service("functionCreationOptions", new FunctionCreationOptions());
        service("displayOptions", new DisplayOptions());
        service("colors", new Colors());
        service("borders", new Borders());
        service("dataGeneratorCollections", new DataGeneratorCollections());
    }

    private void service(String name, Object value) throws Exception {
        Field slot = Core.class.getDeclaredField(name);
        slot.setAccessible(true);
        previous.put(slot, slot.get(Core.get()));
        slot.set(Core.get(), value);
    }

    @AfterEach void restore() throws Exception {
        if (field != null) SwingUtilities.invokeAndWait(() -> focus(false, false));
        for (var entry : previous.entrySet()) entry.getKey().set(Core.get(), entry.getValue());
    }

    private static JFormattedTextField find(Component view, String name) {
        if (view instanceof JFormattedTextField text
                && String.valueOf(text.getAccessibleContext().getAccessibleName()).startsWith(name)) return text;
        if (view instanceof Container parent) for (var child : parent.getComponents()) {
            var result = find(child, name);
            if (result != null) return result;
        }
        return null;
    }

    private void focus(boolean gain, boolean temporary) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, gain ? FocusEvent.FOCUS_GAINED : FocusEvent.FOCUS_LOST, temporary));
    }

    private void type(String value) {
        field.selectAll();
        if (value.isEmpty()) field.replaceSelection("");
        for (char next : value.toCharArray()) field.replaceSelection(String.valueOf(next));
    }

    private void choose(FunctionProducer source, Component view, String name, String value) {
        field = find(view, name);
        assertNotNull(field, name);
        focus(true, false);
        type(value);
        var active = ProjectAction.parameter(view, field);
        assertSame(field, active);
        focus(false, true);
        assertEquals(value, field.getText());
        var file = folder.resolve("input.ssproj").toFile();
        selected = source;
        pending = new PendingParameter(active, () -> current && ProjectAction.parameter(view, field) == active);
        destination = ProjectAction.projectOutput(ProjectIO.output(file, source), pending, () -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            published++;
        });
    }

    private void operation(boolean phase, String value) {
        var seed = new PhaseDetourHologramOp(new ParameterBlock());
        seed.setRandomPhase(true);
        Operation op = phase ? seed : new ScaleOp(new ParameterBlock());
        var input = FunctionFactory.createFunction2D(new double[]{1,2,3,4}, new double[]{2,3,4,5}, true, "grid", 2, 2);
        var ops = new ArrayList<>(List.of(op));
        var system = new OperatorSystem2D(new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, ops),
                new ArrayList<>(List.of(input)), ops);
        choose(system, op.getOptionsInterface(), phase ? "Phase seed" : "Imaginary (b)", value);
    }

    @ParameterizedTest @ValueSource(strings = {"42", "42.5", ""})
    void chooserClearingGlobalFocusPreservesThePendingValueUntilRealNavigation(String value) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            boolean seed = !value.isEmpty();
            operation(seed, value);
            focus(true, false);
            var before = field.getValue();
            int policy = field.getFocusLostBehavior();
            var manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            for (int i = 0; i < 2; i++) {
                manager.redispatchEvent(field, new FocusEvent(field, FocusEvent.FOCUS_LOST, false, null,
                        FocusEvent.Cause.CLEAR_GLOBAL_FOCUS_OWNER));
            }
            focus(true, false);
            assertEquals(value, field.getText());
            assertEquals(before, field.getValue());
            assertEquals(policy, field.getFocusLostBehavior());
            focus(false, false);
            assertEquals(value.equals("42") ? 42 : before, field.getValue());
        });
    }

    @Test void duplicateCommitsThePendingSeedAndRetainsIndependentControls() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            operation(true, "42");
            var original = (OperatorSystem) selected;
            var copy = (OperatorSystem) assertDoesNotThrow(() -> DuplicateFunctionAction.duplicate(original, pending));
            var first = (PhaseDetourHologramOp) original.getOpList().getFirst();
            var second = (PhaseDetourHologramOp) copy.getOpList().getFirst();
            assertNotSame(first, second);
            assertEquals(42, first.getPhaseSeed());
            assertEquals(42, second.getPhaseSeed());
            first.setPhaseSeed(3);
            assertEquals(42, second.getPhaseSeed());
        });
    }

    @ParameterizedTest @ValueSource(strings = {"42.5", "-4.25e", ""})
    void duplicateAndExportCannotUseAnInvalidPrefix(String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            operation(text.equals("42.5"), text);
            var error = assertThrows(IOException.class, pending::validate);
            assertTrue(error.getMessage().contains(text.equals("42.5") ? "Phase seed" : "Imaginary (b)"));
            assertThrows(IOException.class, () -> DuplicateFunctionAction.duplicate((Showable) selected, pending));
            assertEquals(text, field.getText());
        });
    }

    @Test void duplicateUpdatesTheTrialLimitBeforeCopyingBothSettings() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = (BinomialNoiseFunctionTerm1D) new BinomialNoiseFunctionTerm1D().getDefaultInstance();
            term.setParameter(100, BinomialNoiseFunctionTerm1D.TRIALS);
            term.setCenter(50);
            var source = FunctionFactory.createFunction1D(term, 95, true, "trials");
            var toolbar = new ReImFunction1DToolBar(source) {
                @Override public void setContent(Component view, String tab) {
                    choose(source, view, "Trials (n)", "20");
                }
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                assertDoesNotThrow(pending::validate);
                assertEquals(100, term.getN());
                var copy = (Function) assertDoesNotThrow(() -> DuplicateFunctionAction.duplicate(source, pending));
                assertEquals(20, term.getN());
                for (double value : copy.getReal()) assertEquals(20, value);
                assertArrayEquals(source.getReal(), copy.getReal());
            } finally { toolbar.deconstruct(); }
        });
    }

    @Test void decliningReplacementKeepsTheUncommittedSeedAndRetrySavesIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> operation(true, "42"));
        var file = destination.target().toPath();
        Files.writeString(file, "keep");
        assertFalse(OutputFile.saveAll(List.of(destination), existing -> false));
        assertEquals("keep", Files.readString(file));
        assertEquals(0, published);
        SwingUtilities.invokeAndWait(() -> {
            focus(true, true);
            assertEquals("42", field.getText());
            assertEquals(1, field.getValue());
            focus(false, true);
        });
        destination.save();
        assertEquals(1, published);
        var restored = (OperatorSystem) ProjectIO.open(destination.target()).getLast();
        assertEquals(42, ((PhaseDetourHologramOp) restored.getOpList().getFirst()).getPhaseSeed());
    }

    @ParameterizedTest @ValueSource(strings = {"-4.25e", "", "-"})
    void invalidImaginaryPartKeepsItsTextAndThePreviousFileUntilCorrected(String unfinished) throws Exception {
        SwingUtilities.invokeAndWait(() -> operation(false, unfinished));
        var file = destination.target().toPath();
        Files.writeString(file, "keep");
        var error = assertThrows(IOException.class, destination::save);
        assertTrue(error.getMessage().contains("Imaginary (b)"), error::getMessage);
        assertEquals("keep", Files.readString(file));
        assertEquals(0, published);
        SwingUtilities.invokeAndWait(() -> {
            focus(true, true);
            assertEquals(unfinished, field.getText());
            type("-4.25");
            focus(false, true);
        });
        destination.save();
        var result = ProjectIO.open(destination.target()).getLast().getFunction();
        assertArrayEquals(new double[]{9.5, 14.75, 20, 25.25}, result.getReal());
        assertArrayEquals(new double[]{-2.25, -5.5, -8.75, -12}, result.getImaginary());
    }

    @Test void rejectFractionalSeedsInsteadOfSavingThePreviousSeed() throws Exception {
        SwingUtilities.invokeAndWait(() -> operation(true, "42.5"));
        assertTrue(assertThrows(IOException.class, destination::save).getMessage().contains("Phase seed"));
        assertFalse(destination.target().exists());
        assertEquals(0, published);
    }

    @Test void changingSelectionCannotCommitIntoAnotherDocument() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            operation(true, "42");
            current = false;
        });
        assertThrows(IOException.class, destination::save);
        assertFalse(destination.target().exists());
        assertEquals(0, published);
        SwingUtilities.invokeAndWait(() -> assertEquals(1, field.getValue()));
    }

    @Test void skipDisplayOnlyControlsAndInactiveEditors() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var spinner = new JSpinner();
            var text = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
            assertNull(ProjectAction.parameter(spinner, text));
            var image = new EditAnalyticFunctionTermPanel2D(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            var gray = find(image, "Grayscale maximum");
            assertNotNull(gray);
            assertNull(ProjectAction.parameter(image, gray));
            var panel = new ScaleOp(new ParameterBlock()).getOptionsInterface();
            var real = find(panel, "Real (a)");
            assertSame(real, ProjectAction.parameter(panel, real));
            assertNull(ProjectAction.parameter(new JPanel(), real));
            real.setEnabled(false);
            assertNull(ProjectAction.parameter(panel, real));
            real.setEnabled(true);
            panel.setVisible(false);
            assertNull(ProjectAction.parameter(panel, real));
        });
    }

    @Test void typedTrialCountAndAdjustedMeanSurviveSavingWithoutEnter() throws Exception {
        var term = (BinomialNoiseFunctionTerm1D) new BinomialNoiseFunctionTerm1D().getDefaultInstance();
        term.setParameter(100, BinomialNoiseFunctionTerm1D.TRIALS);
        term.setCenter(50);
        var source = FunctionFactory.createFunction1D(term, 95, true, "counts");
        var toolbar = new ReImFunction1DToolBar[1];
        SwingUtilities.invokeAndWait(() -> {
            toolbar[0] = new ReImFunction1DToolBar(source) {
                @Override public void setContent(Component view, String tab) {
                    choose(source, view, "Trials (n)", "20");
                }
                @Override protected void refreshLibrary() {}
            };
            toolbar[0].editPartA();
            assertEquals(100, term.getN());
        });
        try {
            destination.save();
            var restored = (Function1D) ProjectIO.open(destination.target()).getFirst();
            var saved = (BinomialNoiseFunctionTerm1D) restored.getPartA().getTermsList().getFirst();
            assertEquals(20, saved.getN());
            assertEquals(20, saved.getCenter());
            assertEquals(95, restored.getReal().length);
            for (double sample : restored.getReal()) assertEquals(20, sample);
        } finally { SwingUtilities.invokeAndWait(toolbar[0]::deconstruct); }
    }
}
