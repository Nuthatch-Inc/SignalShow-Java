package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.event.FocusEvent;
import java.awt.image.renderable.ParameterBlock;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.action.NewComplexSinusoid1DAction;
import signals.functionterm.AnalyticFunctionTerm1D;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.functionterm.ConstantFunctionTerm1D;
import signals.functionterm.XYFunctionTerm2D;
import signals.gui.Borders;
import signals.gui.datagenerator.ComplexReImFunction1DToolBar;
import signals.gui.datagenerator.FunctionToolBar;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.gui.datagenerator.ReImFunction2DToolBar;
import signals.gui.plot.*;
import signals.operation.SquaredMagnitudeOp;

/** Read the actual view when the toolbar action runs before the spinner loses focus. */
class PendingSourceViewWorkflowTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    private FunctionToolBar toolbar;
    private Component view;
    private Function source;
    private OperatorSystem linked;
    @TempDir Path folder;

    @BeforeEach void setup() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void restore() {
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private static FunctionTerm1D constant(double value) {
        var term = (ConstantFunctionTerm1D) new ConstantFunctionTerm1D().getDefaultInstance();
        term.setAmplitude(value);
        return term;
    }

    private static FunctionPart1D row(FunctionTerm1D term) {
        return new FunctionPart1D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
    }

    private static FunctionPart2D grid(FunctionTerm1D term) {
        var xy = new XYFunctionTerm2D(new ParameterBlock().addSource(term).addSource(constant(1)));
        return new FunctionPart2D(new ArrayList<>(List.of(xy)), CombineTermsRule.getDefaultRule());
    }

    private void replace(Component next) {
        if (view instanceof Deconstructable old) old.deconstruct();
        view = next;
    }

    private void open(boolean image, boolean trials, boolean imaginary) {
        var term = (BinomialNoiseFunctionTerm1D) new BinomialNoiseFunctionTerm1D().getDefaultInstance();
        term.setParameter(100, BinomialNoiseFunctionTerm1D.TRIALS);
        term.setCenter(50);
        var editable = trials ? term : constant(2);
        var real = imaginary ? constant(.75) : editable;
        var imag = imaginary ? editable : constant(0);
        var power = new SquaredMagnitudeOp(new ParameterBlock());
        if (image) {
            source = new RealImagFunction2D(grid(real), grid(imag), "grid", 33, 19, true);
            toolbar = new ReImFunction2DToolBar(source) {
                @Override public void setContent(Component c, String tab) {
                    replace(c); content = c; openTab = tab; setShowableState(tab);
                }
                @Override protected void refreshLibrary() {}
            };
            linked = unary(source, power);
        } else {
            source = new RealImagFunction1D(row(real), row(imag), "curve", 95, true);
            toolbar = new ReImFunction1DToolBar(source) {
                @Override public void setContent(Component c, String tab) {
                    replace(c); content = c; openTab = tab; setShowableState(tab);
                }
                @Override protected void refreshLibrary() {}
            };
            var ops = new ArrayList<Operation>(List.of(power));
            linked = new OperatorSystem1D(new CombineOpsRule(new int[]{power.getPriority(), CombineOpsRule.FUNCTION}, ops),
                    new ArrayList<>(List.of(source)), ops);
        }
        press(imaginary ? "Edit Imaginary Part" : "Edit Real Part");
    }

    private static <T> T find(Component view, Class<T> type, Predicate<T> test) {
        if (type.isInstance(view) && test.test(type.cast(view))) return type.cast(view);
        if (view instanceof Container group) for (var c : group.getComponents()) {
            T found = find(c, type, test);
            if (found != null) return found;
        }
        return null;
    }

    private void press(String label) {
        var button = find(toolbar, JToggleButton.class, b -> label.equals(b.getText()));
        assertNotNull(button, label);
        assertTrue(button.isEnabled(), label);
        button.doClick(0);
    }

    private static void focus(JFormattedTextField field, boolean gain) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, gain ? FocusEvent.FOCUS_GAINED : FocusEvent.FOCUS_LOST));
    }

    @SuppressWarnings("unchecked")
    private static <T> T read(Object owner, String name) {
        for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return (T) field.get(owner);
            } catch (NoSuchFieldException missing) { /* Check inherited fields. */ }
            catch (IllegalAccessException problem) { throw new AssertionError(problem); }
        }
        throw new AssertionError(name);
    }

    private double[] displayed(int channel) {
        if (view instanceof HistogramCursorPanel) return read(view, channel == 0 ? "rawDataR" : "rawDataI");
        if (view instanceof ArgandDiagram) return read(view, channel == 0 ? "real" : "imag");
        if (view instanceof ProfilePlot) return read(read(view, "graphic"), "data");
        DisplayCursorPanel[] plots = read(view, "plots");
        Object graphic = read(plots[channel], "graphic");
        return graphic instanceof PlotGraphic curve
                ? curve.getDataSequences().getFirst().getYData() : read(graphic, "data");
    }

    private static double[] samples(int count, double value, boolean fft) {
        double[] expected = new double[count];
        if (fft) expected[count / 2] = value * Math.sqrt(count);
        else Arrays.fill(expected, value);
        return expected;
    }

    private void verify(Function signal, Function intensity, int count, double real, double imag) {
        assertArrayEquals(samples(count, real, false), signal.getReal());
        assertArrayEquals(samples(count, imag, false), signal.getImaginary());
        assertArrayEquals(samples(count, real * real + imag * imag, false), intensity.getReal());
        assertArrayEquals(new double[count], intensity.getImaginary());
    }

    private void run(boolean image, String action, String text, boolean imaginary) {
        boolean trials = text.equals("20");
        open(image, trials, imaginary);
        String parameter = trials ? "Trials" : "A₀";
        var field = find(view, JFormattedTextField.class,
                f -> String.valueOf(f.getAccessibleContext().getAccessibleName()).startsWith(parameter));
        assertNotNull(field);
        focus(field, true);
        try {
            field.selectAll();
            for (char c : text.toCharArray()) field.replaceSelection(String.valueOf(c));
            Function cached = linked.getFunction();
            double value = trials ? 20 : text.endsWith("e") ? 2 : Double.parseDouble(text);
            double real = imaginary ? .75 : value, imag = imaginary ? value : 0;
            int count = image ? 33 * 19 : 95;
            press(action);
            // A constant's unitary FFT consists only of its centered DC sample.
            boolean fft = action.equals("FFT");
            assertArrayEquals(samples(count, real, fft), displayed(0), 1e-9);
            if (!action.equals("Profiles")) assertArrayEquals(samples(count, imag, fft), displayed(1), 1e-9);
            if (!trials && !text.endsWith("e")) assertSame(cached, linked.getFunction(), "valid live preview");

            var file = folder.resolve("linked.ssproj").toFile();
            assertDoesNotThrow(() -> ProjectIO.output(file, linked).save());
            var reopened = assertDoesNotThrow(() -> ProjectIO.open(file));
            verify(reopened.getFirst().getFunction(), reopened.getLast().getFunction(), count, real, imag);
            focus(field, false);
            field = null;
            verify(source, linked.getFunction(), count, real, imag);
            press(imaginary ? "Edit Imaginary Part" : "Edit Real Part");
            var current = find(view, JFormattedTextField.class,
                    f -> String.valueOf(f.getAccessibleContext().getAccessibleName()).startsWith(parameter));
            assertEquals(value, ((Number) current.getValue()).doubleValue());
        } finally {
            if (field != null) focus(field, false);
            toolbar.deconstruct();
            replace(null);
        }
    }

    @ParameterizedTest @CsvSource({"false,Plot", "true,Plot", "false,FFT", "true,FFT",
            "false,Histogram", "true,Histogram", "false,Argand Diagram", "true,Profiles"})
    void trialCountHasSettledBeforeAnyConsumerReadsTheSamples(boolean image, String action) throws Exception {
        SwingUtilities.invokeAndWait(() -> run(image, action, "20", false));
    }

    @ParameterizedTest @CsvSource({"false,Plot", "true,Plot", "false,FFT", "true,FFT",
            "false,Histogram", "true,Histogram", "false,Argand Diagram", "true,Profiles"})
    void incompleteExponentRevertsBeforeTheViewReadsTheLastValidPrefix(boolean image, String action) throws Exception {
        SwingUtilities.invokeAndWait(() -> run(image, action, "-4.25e", false));
    }

    @ParameterizedTest @CsvSource({
            "false,Plot,-4.25", "true,Plot,-4.25", "false,FFT,-4.25", "true,FFT,-4.25",
            "false,Plot,6.25e-1", "true,Plot,6.25e-1", "false,FFT,6.25e-1", "true,FFT,6.25e-1",
            "false,Plot,-4.25e", "true,Plot,-4.25e", "false,FFT,-4.25e", "true,FFT,-4.25e"})
    void imaginaryEditsKeepBothChannelsAndTheLinkedResultCurrent(boolean image, String action, String text)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> run(image, action, text, true));
    }

    @ParameterizedTest @CsvSource({"-4.25e,1", "-4.25,-4.25", "6.25e-1,0.625"})
    void linkedComplexExponentialKeepsOneAmplitudeThroughFftAndProjectReopen(String text, double amplitude)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int n = 95;
            new NewComplexSinusoid1DAction() {
                @Override public void addReImFunction1D(FunctionTerm1D real, FunctionTerm1D imag, String name) {
                    ((AnalyticFunctionTerm1D) real).setWidth(n);
                    ((AnalyticFunctionTerm1D) imag).setWidth(n);
                    source = new RealImagFunction1D(row(real), row(imag), name, n, true);
                    source.setType(Constants.FunctionType.COMPLEX);
                }
            }.actionPerformed(null);
            toolbar = new ComplexReImFunction1DToolBar(source) {
                @Override public void setContent(Component c, String tab) {
                    replace(c); content = c; openTab = tab; setShowableState(tab);
                }
                @Override protected void refreshLibrary() {}
            };
            press("Edit Imaginary Part");
            var field = find(view, JFormattedTextField.class,
                    f -> String.valueOf(f.getAccessibleContext().getAccessibleName()).startsWith("A₀"));
            assertNotNull(field);
            focus(field, true);
            try {
                field.selectAll();
                for (char c : text.toCharArray()) field.replaceSelection(String.valueOf(c));
                press("FFT");
                var spectrum = new double[n];
                spectrum[n / 2 + 1] = amplitude * Math.sqrt(n);
                assertArrayEquals(spectrum, displayed(0), 1e-10);
                assertArrayEquals(new double[n], displayed(1), 1e-10);
                var file = folder.resolve("complex.ssproj").toFile();
                assertDoesNotThrow(() -> ProjectIO.output(file, source).save());
                var restored = assertDoesNotThrow(() -> ProjectIO.open(file)).getFirst().getFunction();
                assertEquals(Constants.FunctionType.COMPLEX, restored.getType());
                for (int i = 0; i < n; i++) {
                    double angle = 2 * Math.PI * (i - n / 2) / n;
                    assertEquals(amplitude * Math.cos(angle), restored.getReal()[i], 1e-11);
                    assertEquals(amplitude * Math.sin(angle), restored.getImaginary()[i], 1e-11);
                }
            } finally {
                focus(field, false);
                toolbar.deconstruct();
                replace(null);
            }
        });
    }
}
