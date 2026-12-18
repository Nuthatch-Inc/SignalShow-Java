package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.*;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;

class NoiseParameterWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void setup() { prior = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = prior; }
    @TempDir Path dir;

    private static DataGenerator fresh(String kind, String dimension) throws Exception {
        var type = Class.forName("signals.functionterm." + kind + "NoiseFunctionTerm" + dimension);
        return ((DataGenerator)type.getConstructor().newInstance()).getDefaultInstance();
    }

    private static void controls(Container root, List<ParameterEditor> found) {
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label && label.getLabelFor() instanceof ParameterEditor field) found.add(field);
            else if (child instanceof Container group) controls(group, found);
        }
    }

    private static EditAnalyticFunctionTermPanel editor(DataGenerator generator) {
        var events = new GUIEventBroadcaster();
        EditAnalyticFunctionTermPanel panel;
        if (generator instanceof NoiseFunctionTerm2D) {
            var image = new EditNoiseFunctionTerm2DPanel(events, GUIEvent.Descriptor.MODIFIED);
            image.setIndices(64, 32, true);
            panel = image;
        } else {
            var curve = new EditAnalyticFunctionTerm1DPanel(events, GUIEvent.Descriptor.MODIFIED);
            curve.setIndices(Indices.indices1D(2048, true));
            panel = curve;
        }
        panel.setFunctionTerm(generator);
        return panel;
    }

    private static List<ParameterEditor> fields(DataGenerator generator) {
        var panel = editor(generator);
        var result = new ArrayList<ParameterEditor>();
        controls(panel, result);
        return result.subList(0, generator.getParameters().size());
    }

    private static void enter(ParameterEditor field, String label, String text) {
        assertEquals(label + ":", field.getAccessibleContext().getAccessibleName().strip());
        var input = ((JSpinner.NumberEditor)field.getEditor()).getTextField();
        assertEquals(label + ":", input.getAccessibleContext().getAccessibleName().strip());
        field.setText(text);
        assertDoesNotThrow(field::commitEdit);
    }

    private static Function signal(DataGenerator term) {
        if (term instanceof NoiseFunctionTerm1D curve)
            return FunctionFactory.createFunction1D(curve, 2048, true, "noise");
        var source = new FunctionPart2D(new ArrayList<>(List.of((FunctionTerm2D)term)), CombineTermsRule.getDefaultRule());
        var zero = new FunctionPart2D(new ArrayList<>(List.of((FunctionTerm2D)new ZeroFunctionTerm2D().getDefaultInstance())),
                CombineTermsRule.getDefaultRule());
        return new RealImagFunction2D(source, zero, "noise", 64, 32, true);
    }

    private static DataGenerator firstTerm(Function source) {
        if (source instanceof Function1D curve) return curve.getPartA().getTermsList().getFirst();
        return ((Function2D)source).getPartA().getTermsList().getFirst();
    }

    private Function reopen(Function source) throws Exception {
        var file = dir.resolve("noise.ssproj").toFile();
        ProjectIO.output(file, source).save();
        return ProjectIO.open(file).getFirst().getFunction();
    }

    @ParameterizedTest
    @ValueSource(strings = {"SaltAndPepper", "Uniform", "Gaussian", "Lorentz", "Exponential", "Rayleigh"})
    void bothEditorsMatchTheNamedControlsAndReopenTheSameDraws(String kind) throws Exception {
        var curve = (NoiseFunctionTerm1D)fresh(kind, "1D");
        var image = (NoiseFunctionTerm2D)fresh(kind, "2D");
        for (DataGenerator generator : List.of(curve, image)) {
            SwingUtilities.invokeAndWait(() -> {
                var edits = fields(generator);
                var center = switch (kind) {
                    case "Lorentz" -> "Center";
                    case "Uniform", "Gaussian" -> "μ";
                    default -> "Mean";
                };
                enter(edits.getFirst(), center, kind.equals("Exponential") ? "-2" : "2");
                if (edits.size() > 2) {
                    var spread = switch (kind) {
                        case "SaltAndPepper" -> "Amplitude";
                        case "Gaussian" -> "σ";
                        default -> "Half-Width";
                    };
                    enter(edits.get(1), spread, "0.5");
                }
                if (kind.equals("SaltAndPepper")) enter(edits.get(2), "Fraction", "0.25");
                enter(edits.getLast(), "Seed", "7329");
            });
            var edited = signal(generator);
            var values = edited.getReal();
            var random = new Random(7329);
            for (double x : values) {
                if (kind.equals("Gaussian")) {
                    assertEquals(2 + .5 * random.nextGaussian(), x);
                    continue;
                }
                double u = random.nextDouble();
                switch (kind) {
                    case "SaltAndPepper" -> assertEquals(u < .125 ? 1.5 : u > .875 ? 2.5 : 2, x);
                    case "Uniform" -> assertEquals(u, x - 1.5, 1e-15);
                    case "Exponential" -> assertEquals(u, -Math.expm1(x / 2), 1e-15);
                    case "Rayleigh" -> assertEquals(u, -Math.expm1(-Math.PI * x * x / 16), 1e-15);
                    case "Lorentz" -> assertEquals(u, .5 + Math.atan((x - 2) / .5) / Math.PI, 1e-15);
                    default -> fail(kind);
                }
            }
            var copy = reopen(edited);
            assertArrayEquals(values, copy.getReal());
            assertArrayEquals(values, copy.clone().getReal());
            assertEquals(generator.getParameters(), firstTerm(copy).getParameters());
            assertEquals(curve.getEquation(null), firstTerm(copy).getEquation(null));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"SaltAndPepper", "Uniform", "Gaussian", "Lorentz", "Exponential", "Rayleigh"})
    void equationsKeepSmallParametersDistinctFromZero(String kind) throws Exception {
        var t = (NoiseFunctionTerm1D)fresh(kind, "1D");
        t.setCenter(.0004);
        if (t.hasAmplitude()) t.setAmplitude(.0003);
        if (kind.equals("SaltAndPepper")) t.setParameter(.0002, 2);
        String equation = switch (kind) {
            case "SaltAndPepper" -> "Salt+Pepper～(μ=0.0004, A=0.0003, f=0.0002)";
            case "Uniform" -> "U～(μ=0.0004, h=0.0003)";
            case "Gaussian" -> "N～(μ=0.0004, σ=0.0003)";
            case "Lorentz" -> "Cauchy～(x₀=0.0004, γ=0.0003)";
            case "Rayleigh" -> "Rayleigh～(μ=0.0004)";
            case "Exponential" -> "Exp～(μ=0.0004)";
            default -> throw new AssertionError(kind);
        };
        assertEquals(equation.replace('.', DecimalFormatSymbols.getInstance().getDecimalSeparator()), t.getEquation(null));
    }

    @ParameterizedTest @ValueSource(strings = {"SaltAndPepper", "Gaussian", "Uniform", "Lorentz"})
    void signedControlsReflectTheSeededDrawsAboutTheCenter(String kind) throws Exception {
        var t = (NoiseFunctionTerm1D)fresh(kind, "1D");
        t.setCenter(2);
        t.setAmplitude(.5);
        var positive = t.create(512);
        t.setAmplitude(-.5);
        var negative = t.create(512);
        for (int i = 0; i < positive.length; i++)
            assertEquals(4., positive[i] + negative[i], 1e-12);
    }

    private static <T> T find(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container group) {
                T found = find(group, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    @ParameterizedTest @ValueSource(strings = {"1D", "2D"})
    void rayleighGuideStopsAtZeroAndCanMoveAwayAgain(String dimension) throws Exception {
        var term = fresh("Rayleigh", dimension);
        SwingUtilities.invokeAndWait(() -> {
            var panel = editor(term);
            var histogram = find(panel, HistogramInteractivePlot.class);
            var data = find(panel, Noise1DFunctionTermEditor.DataPlot.class);
            List<AnalyticInteractivePlot> plots = dimension.equals("1D") ? List.of(histogram, data) : List.of(histogram);
            for (var plot : plots) {
                panel.setCenter(.5);
                for (boolean outside : new boolean[]{true, false}) {
                    plot.setSize(plot.getPreferredSize());
                    var image = new BufferedImage(plot.getWidth(), plot.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    var g = image.createGraphics();
                    try { plot.paint(g); } finally { g.dispose(); }
                    plot.dragCenter(new MouseEvent(plot, MouseEvent.MOUSE_DRAGGED, 0, MouseEvent.BUTTON1_DOWN_MASK,
                            outside ? -500 : plot.getWidth() * 3 / 4,
                            outside ? plot.getHeight() + 500 : plot.getHeight() / 4, 0, false));
                    double value = (double)term.getParameter(0);
                    if (outside) assertEquals(0., value);
                    else assertTrue(value > 0);
                }
            }
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"SaltAndPepper", "Uniform", "Gaussian", "Lorentz", "Exponential", "Rayleigh"})
    void helpNamesTheControlsInBothEditors(String kind) throws Exception {
        var one = fresh(kind, "1D").getTypeModel();
        var two = fresh(kind, "2D").getTypeModel();
        assertEquals(one.getDocPath(), two.getDocPath());
        var kit = new HTMLEditorKit();
        var doc = kit.createDefaultDocument();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(one.getDocPath()), StandardCharsets.UTF_8)) {
            kit.read(reader, doc, 0);
        }
        String text = doc.getText(0, doc.getLength());
        for (String name : one.getParamNames()) assertTrue(text.contains(name), text);
        String key = switch (kind) {
            case "Uniform" -> "2h";
            case "Gaussian" -> "68%";
            case "Lorentz" -> "median";
            case "Exponential" -> "reflects";
            case "Rayleigh" -> "a√(π/2)";
            case "SaltAndPepper" -> "12.5%";
            default -> throw new AssertionError(kind);
        };
        assertTrue(text.contains(key), text);
    }

    @Test void signedExponentialHasTheSameSeededMagnitudesAndNoInfiniteRate() throws Exception {
        var t = (ExponentialNoiseFunctionTerm1D)fresh("Exponential", "1D");
        t.setCenter(2);
        var positive = t.create(256);
        t.setCenter(-2);
        assertEquals("−Exp～(μ=2)", t.getEquation(null));
        var negative = t.create(256);
        for (int i = 0; i < positive.length; i++) assertEquals(-positive[i], negative[i]);
        for (double zero : new double[]{0., -0.}) {
            t.setCenter(zero);
            assertEquals("0", t.getEquation(null));
            for (double value : t.create(256)) assertTrue(value == 0);
        }
    }

    @ParameterizedTest @ValueSource(doubles = {-2, 0, -0.0, .0004})
    void legacyRayleighProjectsDisplayTheActualMeanWithoutChangingSamples(double original) throws Exception {
        for (String dimension : List.of("1D", "2D")) {
            var old = fresh("Rayleigh", dimension);
            // Write the signed value stored by earlier builds, bypassing current editors.
            old.getParamBlock().set(original, 0);
            var input = signal(old);
            var values = input.getReal();
            var copy = reopen(input);
            assertArrayEquals(values, copy.getReal());
            var restored = firstTerm(copy);
            assertEquals(Math.abs(original), restored.getParameter(0));
            SwingUtilities.invokeAndWait(() -> {
                var mean = fields(restored).getFirst();
                assertEquals(Math.abs(original), mean.getValue());
                mean.setText("-1");
                assertThrows(ParseException.class, mean::commitEdit);
                assertEquals(Math.abs(original), restored.getParameter(0));
                enter(mean, "Mean", "0");
                assertNull(mean.getPreviousValue());
                enter(mean, "Mean", "0.5");
                assertEquals(.5, restored.getParameter(0));
            });
        }
    }
}
