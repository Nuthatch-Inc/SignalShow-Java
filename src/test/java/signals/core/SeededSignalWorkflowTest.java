package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.action.NewComplexPoissonProcess1DAction;
import signals.functionterm.PoissonProcessFunctionTerm1D;
import signals.functionterm.PoissonProcessFunctionTerm1D.Sampling;
import signals.functionterm.ZeroFunctionTerm1D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.operation.PhaseDetourHologramOp;

class SeededSignalWorkflowTest extends MathAuditSupport {
    @TempDir Path directory;
    private Borders borders;
    private DataGeneratorCollections generators;

    @BeforeEach void prepareEditors() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void restoreEditors() {
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private FunctionProducer reopen(FunctionProducer root) throws IOException {
        var file = directory.resolve("lesson.ssproj").toFile();
        ProjectIO.output(file, root).save();
        return ProjectIO.open(file).getLast();
    }

    @Test void phaseRerollAndSeedSurviveReopening() throws Exception {
        int w = 15, h = 9;
        double[] real = IntStream.range(0, w*h).mapToDouble(k -> Math.sin(.17*k)).toArray();
        var op = new PhaseDetourHologramOp(new ParameterBlock());
        var chain = unary(image(real, new double[w*h], w, h, false), op);
        var unmodulated = chain.getFunction().getReal().clone();
        SwingUtilities.invokeAndWait(() -> {
            var options = op.getOptionsInterface();
            var broadcaster = new GUIEventBroadcaster();
            var edits = new AtomicInteger();
            broadcaster.addGUIEventListener(e -> {
                assertEquals(GUIEvent.Descriptor.PARAM_CHANGED, e.getDescriptor());
                chain.freeMemory();
                edits.incrementAndGet();
            });
            options.setBroadCaster(broadcaster);
            var random = find(options, JCheckBox.class, b -> "Random Phase".equals(b.getText()));
            var seed = find(options, JSpinner.class, s -> "Phase seed".equals(s.getAccessibleContext().getAccessibleName()));
            var reroll = find(options, JButton.class, b -> "Reroll".equals(b.getText()));
            assertEquals(1, seed.getValue());
            assertFalse(seed.isEnabled());
            assertFalse(reroll.isEnabled());
            random.doClick(0);
            assertTrue(seed.isEnabled());
            assertTrue(reroll.isEnabled());
            var original = chain.getFunction().getReal().clone();
            assertFalse(Arrays.equals(unmodulated, original));
            var entry = ((JSpinner.NumberEditor) seed.getEditor()).getTextField();
            entry.setText("12345");
            assertDoesNotThrow(seed::commitEdit);
            assertEquals(12345, op.getPhaseSeed());
            var chosen = chain.getFunction().getReal().clone();
            assertFalse(Arrays.equals(original, chosen));
            reroll.doClick(0);
            assertNotEquals(12345, op.getPhaseSeed());
            assertEquals(op.getPhaseSeed(), seed.getValue());
            assertFalse(Arrays.equals(chosen, chain.getFunction().getReal()));
            seed.setValue(12345);
            assertArrayEquals(chosen, chain.getFunction().getReal());
            random.doClick(0);
            assertArrayEquals(unmodulated, chain.getFunction().getReal());
            random.doClick(0);
            assertArrayEquals(chosen, chain.getFunction().getReal());
            assertEquals(6, edits.get());
        });
        var restored = (OperatorSystem) reopen(chain);
        var reopenedOp = (PhaseDetourHologramOp) restored.getOpList().getFirst();
        assertTrue(reopenedOp.isRandomPhase());
        assertEquals(12345, reopenedOp.getPhaseSeed());
        assertArrayEquals(chain.getFunction().getReal(), restored.getFunction().getReal());
        SwingUtilities.invokeAndWait(() -> {
            var options = reopenedOp.getOptionsInterface();
            var seed = find(options, JSpinner.class, s -> "Phase seed".equals(s.getAccessibleContext().getAccessibleName()));
            assertEquals(12345, seed.getValue());
            assertTrue(seed.isEnabled());
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void scalarEditorHonorsZeroAndGroupedSeedsAndRestoresSampling(boolean coordinate) throws Exception {
        var process = (PoissonProcessFunctionTerm1D) new PoissonProcessFunctionTerm1D().getDefaultInstance();
        var zero = (FunctionTerm1D) new ZeroFunctionTerm1D().getDefaultInstance();
        var signal = new RealImagFunction1D(part(process), part(zero), "events", 128, true);
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ReImFunction1DToolBar(signal) {
                Component visible;
                @Override public void setContent(Component c, String tab) { visible = c; }
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                var events = find(toolbar.visible, JComboBox.class, b -> "By sample order".equals(b.getSelectedItem()));
                events.setSelectedIndex(coordinate ? 1 : 0);
                var rate = parameter(toolbar.visible, "Rate");
                var seed = parameter(toolbar.visible, "Seed");
                assertTrue(Arrays.stream(signal.getReal()).anyMatch(x -> x != 0));
                rate.setValue(0.0);
                assertNull(rate.getPreviousValue());
                assertEquals(0, process.getWidth());
                assertArrayEquals(new double[128], signal.getReal());
                rate.setText("-0.1");
                assertEquals(0, process.getWidth());
                rate.setValue(0.25);
                for (int next : new int[]{999,1000,1234,12345}) {
                    seed.setValue(next);
                    assertEquals(next, process.getSeed());
                    assertArrayEquals(process.create(128,true), signal.getReal());
                }
                assertTrue(signal.getEquation().contains("12345"));
            } finally { toolbar.deconstruct(); }
        });
        var restored = (Function1D) reopen(signal);
        assertArrayEquals(signal.getReal(), restored.getReal());
        var term = process(restored.getPartA());
        assertEquals(coordinate ? Sampling.COORDINATE : Sampling.SEQUENCE, term.getSampling());
        assertEquals(12345, term.getSeed());
        assertEquals(.25, term.getWidth());
        assertArrayEquals(signal.getReal(), signal.clone().getReal());
    }

    @Test void editingEitherComplexPartKeepsOneSeedRateAndAmplitudeAcrossProjects() throws Exception {
        // Intercept the final desktop publication, leaving the real action to create both terms.
        var action = new NewComplexPoissonProcess1DAction() {
            RealImagFunction1D signal;
            @Override public void addReImFunction1D(FunctionTerm1D real, FunctionTerm1D imaginary, String name) {
                signal = new RealImagFunction1D(part(real), part(imaginary), name, 95, true);
                signal.setType(Constants.FunctionType.COMPLEX);
            }
        };
        action.actionPerformed(null);
        var source = action.signal;
        assertEquals("complex Poisson process", source.getDescriptor());
        editComplex(source, true, 2.5, .25, 12345);
        var restored = (RealImagFunction1D) reopen(source);
        assertArrayEquals(source.getReal(), restored.getReal());
        assertArrayEquals(source.getImaginary(), restored.getImaginary());
        assertEquals(Constants.FunctionType.COMPLEX, restored.getType());
        editComplex(restored, false, -1.5, .5, 6789);
        var copy = restored.clone();
        assertArrayEquals(restored.getReal(), copy.getReal());
        assertArrayEquals(restored.getImaginary(), copy.getImaginary());
        var again = (RealImagFunction1D) reopen(restored);
        assertArrayEquals(restored.getReal(), again.getReal());
        assertArrayEquals(restored.getImaginary(), again.getImaginary());
        assertEquals(Sampling.REAL, process(again.getPartA()).getSampling());
        assertEquals(Sampling.IMAGINARY, process(again.getPartB()).getSampling());
        assertEquals(12345, process(source.getPartB()).getSeed());
    }

    private void editComplex(RealImagFunction1D signal, boolean real, double amplitude, double rate, int seed) throws Exception {
        double[] before = signal.getMagnitude().clone();
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ComplexReImFunction1DToolBar(signal) {
                Component visible;
                @Override public void setContent(Component c, String tab) { visible = c; }
                @Override protected void refreshLibrary() {}
            };
            try {
                if (real) toolbar.editPartA(); else toolbar.editPartB();
                assertNotNull(find(toolbar.visible, JLabel.class, l -> "Complex Poisson".equals(l.getText())));
                parameter(toolbar.visible, "Amplitude").setValue(amplitude);
                parameter(toolbar.visible, "Rate").setValue(rate);
                parameter(toolbar.visible, "Seed").setValue(seed);
                if (real) toolbar.editPartB(); else toolbar.editPartA();
                assertEquals(amplitude, parameter(toolbar.visible, "Amplitude").getValue());
                assertEquals(rate, parameter(toolbar.visible, "Rate").getValue());
                assertEquals(seed, parameter(toolbar.visible, "Seed").getValue());
            } finally { toolbar.deconstruct(); }
        });
        for (var term : List.of(process(signal.getPartA()), process(signal.getPartB()))) {
            assertEquals(amplitude, term.getAmplitude());
            assertEquals(rate, term.getWidth());
            assertEquals(seed, term.getSeed());
        }
        assertFalse(Arrays.equals(before, signal.getMagnitude()));
        var scalar = (PoissonProcessFunctionTerm1D) new PoissonProcessFunctionTerm1D().getDefaultInstance();
        scalar.setSampling(Sampling.COORDINATE);
        scalar.setWidth(rate);
        scalar.setSeed(seed);
        scalar.setAmplitude(Math.abs(amplitude));
        assertArrayEquals(scalar.create(95,true), signal.getMagnitude(), 1e-12);
    }

    private static FunctionPart1D part(FunctionTerm1D term) {
        return new FunctionPart1D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
    }

    private static PoissonProcessFunctionTerm1D process(FunctionPart1D part) {
        return (PoissonProcessFunctionTerm1D) part.getTermsList().getFirst();
    }

    private static ParameterEditor parameter(Component root, String label) {
        return find(root, ParameterEditor.class, p -> p.getAccessibleContext().getAccessibleName().startsWith(label));
    }

    private static <T> T find(Component root, Class<T> type, Predicate<T> match) {
        if (type.isInstance(root) && match.test(type.cast(root))) return type.cast(root);
        if (root instanceof Container c) {
            for (Component child : c.getComponents()) {
                T found = find(child, type, match);
                if (found != null) return found;
            }
        }
        return null;
    }
}
