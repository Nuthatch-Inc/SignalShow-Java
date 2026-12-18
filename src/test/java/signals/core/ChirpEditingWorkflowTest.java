package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.action.NewComplexChirp1DAction;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.ComplexReImFunction1DToolBar;
import signals.operation.SignumOp;

class ChirpEditingWorkflowTest extends MathAuditSupport {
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

    private RealImagFunction1D chirp() {
        var action = new NewComplexChirp1DAction() {
            RealImagFunction1D signal;
            @Override public void addReImFunction1D(FunctionTerm1D real, FunctionTerm1D imaginary, String name) {
                signal = new RealImagFunction1D(part(real), part(imaginary), name, 256, true);
                signal.setType(Constants.FunctionType.COMPLEX);
            }
        };
        action.actionPerformed(null);
        return action.signal;
    }

    private static FunctionPart1D part(FunctionTerm1D term) {
        return new FunctionPart1D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
    }

    private static OperatorSystem1D signs(Function1D signal) {
        var sign = new SignumOp();
        var ops = new ArrayList<Operation>(List.of(sign));
        var rule = new CombineOpsRule(new int[]{sign.getPriority(), CombineOpsRule.FUNCTION}, ops);
        return new OperatorSystem1D(rule, new ArrayList<>(List.of(signal)), ops);
    }

    private static ParameterEditor field(Component root, String label) {
        if (root instanceof ParameterEditor p && p.getAccessibleContext().getAccessibleName().startsWith(label)) return p;
        if (root instanceof Container parent) {
            for (Component child : parent.getComponents()) {
                var result = field(child, label);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static void edit(RealImagFunction1D signal, boolean real, double amplitude, double center,
            double width, double phase, int order) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ComplexReImFunction1DToolBar(signal) {
                Component visible;
                @Override public void setContent(Component c, String tab) { visible = c; }
                @Override protected void refreshLibrary() {}
            };
            try {
                if (real) toolbar.editPartA(); else toolbar.editPartB();
                var widthField = field(toolbar.visible, "α");
                widthField.setText("0");
                assertThrows(ParseException.class, widthField::commitEdit);
                var exponent = field(toolbar.visible, "n");
                exponent.setText("2.5");
                assertThrows(ParseException.class, exponent::commitEdit);
                var labels = List.of("A₀", "x₀", "α", "ϕ₀ (°)", "n");
                List<Number> values = List.of(amplitude, center, width, phase, order);
                for (int i = 0; i < labels.size(); i++) {
                    var parameter = field(toolbar.visible, labels.get(i));
                    parameter.setText(values.get(i).toString());
                    assertDoesNotThrow(parameter::commitEdit);
                }
                if (real) toolbar.editPartB(); else toolbar.editPartA();
                for (int i = 0; i < labels.size(); i++)
                    assertEquals(values.get(i), field(toolbar.visible, labels.get(i)).getValue());
            } finally { toolbar.deconstruct(); }
        });
    }

    @Test void exactNodesRemainZeroThroughSignumAndLargeIntegerPowers() throws Exception {
        var signal = chirp();
        var calculation = signs(signal);
        for (int x = -128; x < 128; x += 16) {
            assertEquals((x / 16 & 1) == 0 ? 1 : -1, signal.getReal()[x + 128]);
            assertEquals(0, calculation.getFunction().getImaginary()[x + 128]);
        }
        for (int n : new int[]{2, 8}) {
            edit(signal, true, 1, 0, 1, 0, n);
            var signs = calculation.getFunction();
            for (int i = 0; i < 256; i++) {
                assertEquals((i & 1) == 0 ? 1 : -1, signal.getReal()[i]);
                assertEquals(0, signal.getImaginary()[i], 0);
                assertEquals(0, signs.getImaginary()[i]);
            }
        }
    }

    @Test void shiftedOddPowerStaysLinkedAcrossSavedEditsAndOriginChanges() throws Exception {
        var source = chirp();
        source.setDimension(95);
        var calculation = signs(source);
        calculation.getFunction();
        edit(source, false, 2, .5, 3.5, -90, 3);
        assertTrue(source.getEquation().contains("cos[π((x - 0.5) / 3.5)^3 - π/2]"), source.getEquation());
        assertTrue(source.getEquation().contains("sin[π((x - 0.5) / 3.5)^3 - π/2]"));
        var file = directory.resolve("cubic.ssproj").toFile();
        ProjectIO.output(file, calculation).save();
        var reopened = ProjectIO.open(file);
        var copy = (RealImagFunction1D) reopened.getFirst();
        assertEquals(Constants.FunctionType.COMPLEX, copy.getType());
        assertEquals(ChirpFunctionTerm1D.class, copy.getPartA().getTermsList().getFirst().getClass());
        assertEquals(SineChirpFunctionTerm1D.class, copy.getPartB().getTermsList().getFirst().getClass());
        assertArrayEquals(source.getReal(), copy.getReal());
        assertArrayEquals(source.getImaginary(), copy.getImaginary());
        for (boolean centered : new boolean[]{true, false}) {
            copy.setZeroCentered(centered);
            var signs = reopened.getLast().getFunction();
            for (int i = 0; i < 95; i++) {
                int numerator = 2 * x(i, 95, centered) - 1;
                int r = Math.floorMod(numerator * numerator * numerator, 686);
                // (2x−1)^3 / 343 half turns, then a −90° rotation.
                double re = r % 343 == 0 ? 0 : 2 * Math.sin(Math.PI * r / 343);
                double im = -2 * Math.cos(Math.PI * r / 343);
                assertEquals(re, copy.getReal()[i], 3e-15);
                assertEquals(im, copy.getImaginary()[i], 3e-15);
                assertEquals(Math.signum(re), signs.getReal()[i]);
                assertEquals(Math.signum(im), signs.getImaginary()[i]);
            }
        }
        var frozen = copy.clone();
        edit(copy, true, 1, 0, 1, 90, 2);
        assertArrayEquals(new double[95], reopened.getLast().getFunction().getReal());
        assertArrayEquals(source.getReal(), frozen.getPartA().create(95, true));
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void quadraticPhaseGivesTheExpectedMidpointFrequency(boolean centered) throws Exception {
        var signal = chirp();
        signal.setDimension(95);
        signal.setZeroCentered(centered);
        edit(signal, true, 1.25, .5, 16, 22.5, 2);
        double[] re = signal.getReal(), im = signal.getImaginary();
        for (int i = 0; i < 94; i++) {
            double turns = Math.atan2(im[i+1] * re[i] - re[i+1] * im[i],
                    re[i+1] * re[i] + im[i+1] * im[i]) / (2 * Math.PI);
            assertEquals((x(i, 95, centered) + .5 - .5) / 256, turns, 2e-15);
            assertEquals(1.25, signal.getMagnitude()[i], 2e-15);
        }
    }

    @Test void exactQuarterTurnDoesNotAbsorbItsNeighbors() {
        var cosine = new ChirpFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(3.).add(70.).add(2));
        double[] one = {1};
        assertEquals(0, cosine.create(one)[0], 0);
        cosine.setInitialPhase(Math.nextDown(70.));
        assertTrue(cosine.create(one)[0] > 0);
        cosine.setInitialPhase(Math.nextUp(70.));
        assertTrue(cosine.create(one)[0] < 0);
        cosine.setWidth(2);
        cosine.setInitialPhase(Math.nextDown(45.));
        assertTrue(cosine.create(one)[0] > 0);
        cosine.setInitialPhase(Math.nextUp(45.));
        assertTrue(cosine.create(one)[0] < 0);
        var sine = new SineChirpFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(1.).add(0.).add(2));
        sine.setCenter(0x1p-56);
        assertTrue(sine.create(one)[0] > 0);
        sine.setCenter(-0x1p-56);
        assertTrue(sine.create(one)[0] < 0);
        sine.setCenter(0);
        sine.setWidth(Math.nextDown(16.));
        assertTrue(sine.create(new double[]{16})[0] < 0);
        sine.setWidth(Math.nextUp(16.));
        assertTrue(sine.create(new double[]{16})[0] > 0);
    }

    @ParameterizedTest @CsvSource({"3.5,8", "1,10", "3.5,13", "3.5,16", "16,10"})
    void largePowersRetainTheirFractionOfATurn(double width, int n) {
        var cosine = new ChirpFunctionTerm1D(new ParameterBlock().add(1.).add(.5).add(width).add(90.).add(n));
        var sine = new SineChirpFunctionTerm1D(new ParameterBlock().add(1.).add(.5).add(width).add(90.).add(n));
        var re = cosine.create(4096, true);
        var im = sine.create(4096, true);
        var denominator = BigInteger.valueOf((long)(2 * width)).pow(n);
        // Compute the entire integer power before extracting its fraction of a full turn.
        for (int x : new int[]{-2048, -2001, -1234, -187, -93, -3, 0, 1, 4, 90, 125, 1701, 2047}) {
            var numerator = BigInteger.valueOf(2L * x - 1).pow(n);
            var r = numerator.mod(denominator.shiftLeft(1));
            double radians = Math.PI * (r.doubleValue() / denominator.doubleValue());
            double real = r.mod(denominator).signum() == 0 ? 0 : -Math.sin(radians);
            assertEquals(real, re[x + 2048], 2e-15);
            assertEquals(Math.cos(radians), im[x + 2048], 2e-15);
        }
    }

    @Test void zeroAndReciprocalPowersRetainTheirDomains() {
        var sine = new SineChirpFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(1.).add(0.).add(-1));
        double[] result = sine.create(new double[]{-2, 0, 2});
        assertEquals(-1, result[0]);
        assertTrue(Double.isNaN(result[1]));
        assertEquals(1, result[2]);
        sine.setOrder(0);
        assertArrayEquals(new double[3], sine.create(new double[]{-2, 0, 2}), 0);
        sine.setWidth(16);
        sine.setOrder(256);
        assertEquals(Math.PI * 0x1p-256, sine.create(new double[]{8})[0], 1e-90);
    }

    @Test void helpExplainsPhaseUnitsAndQuadraticSymmetry() throws Exception {
        var path = new ChirpFunctionTerm1D().getTypeModel().getDocPath();
        for (String file : List.of(path, "/functiondoc/complexchirp.html")) {
            var kit = new HTMLEditorKit();
            var document = kit.createDefaultDocument();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(file), StandardCharsets.UTF_8)) {
                kit.read(reader, document, 0);
            }
            String text = document.getText(0, document.getLength()).replaceAll("\\s+", " ");
            for (var clue : List.of("ϕ", "degrees", "radians", "n = 2", "−1", "symmetric about the center"))
                assertTrue(text.contains(clue), text);
            if (file.contains("complex")) assertTrue(text.contains("0.1951"), text);
        }
    }

    private FunctionPart2D radial(FunctionTerm1D term) {
        var angle = new ConstantFunctionTerm1D().getDefaultInstance();
        var profile = new PolarFunctionTerm2D(new ParameterBlock().addSource(term).addSource(angle));
        return new FunctionPart2D(new ArrayList<>(List.of(profile)), CombineTermsRule.getDefaultRule());
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void radialQuarterTurnsUsePixelCoordinatesOnly(boolean centered) throws Exception {
        var cosine = new ChirpFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(8.).add(0.).add(2));
        var sine = new SineChirpFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(8.).add(0.).add(2));
        var source = new RealImagFunction2D(radial(cosine), radial(sine), "radial", 33, 19, centered);
        source.setType(Constants.FunctionType.COMPLEX);
        var file = directory.resolve("radial.ssproj").toFile();
        ProjectIO.output(file, unary(source, new SignumOp())).save();
        var reopened = ProjectIO.open(file);
        var signs = reopened.getLast().getFunction();
        for (int i = 0; i < 33*19; i++) {
            int x = x(i % 33, 33, centered), y = y(i / 33, 19, centered);
            int r = (x * x + y * y) % 128;
            double re = r == 32 || r == 96 ? 0 : Math.cos(Math.PI * r / 64);
            double im = r == 0 || r == 64 ? 0 : Math.sin(Math.PI * r / 64);
            assertEquals(re, source.getReal()[i], 1e-15);
            assertEquals(im, source.getImaginary()[i], 1e-15);
            assertEquals(Math.signum(re), signs.getReal()[i]);
            assertEquals(Math.signum(im), signs.getImaginary()[i]);
        }
        double[] neighbors = cosine.create(new double[]{Math.nextDown(Math.sqrt(32)), Math.nextUp(Math.sqrt(32))});
        assertTrue(neighbors[0] > 0 && neighbors[1] < 0);
    }
}
