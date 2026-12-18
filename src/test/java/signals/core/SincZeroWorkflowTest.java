package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;
import signals.operation.InvertOp;
import signals.operation.SignumOp;

class SincZeroWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void setup() { prior = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = prior; }

    private static ParameterEditor field(Container parent, String name) {
        for (var c : parent.getComponents()) {
            if (c instanceof ParameterEditor p && p.getAccessibleContext().getAccessibleName().startsWith(name)) return p;
            if (c instanceof Container child) {
                var result = field(child, name);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static AnalyticFunctionTerm1D term(boolean squared) {
        var type = squared ? new SincSquaredFunctionTerm1D() : new SincFunctionTerm1D();
        return (AnalyticFunctionTerm1D) type.getDefaultInstance();
    }

    private static void checkCurve(Function1D source, Function reciprocal, boolean squared) {
        double[] samples = source.getReal(), signs = new SignumOp().create(source).getReal();
        boolean start = samples.length == 256;
        int crossings = 0;
        for (int i = 0; i < samples.length; i++) {
            double x = i - (source.isZeroCentered() ? samples.length / 2 : 0);
            double u = start ? x / 16 : (x - .5) / 3.5;
            double s = u == 0 ? 1 : u == Math.rint(u) ? 0 : Math.sin(Math.PI*u)/(Math.PI*u);
            double expected = (start ? 1 : 2) * (squared ? s*s : s);
            assertEquals(expected, samples[i], 1e-14);
            assertEquals(Math.signum(expected), signs[i]);
            if (s == 0) {
                crossings++;
                assertEquals(0, samples[i]);
                assertEquals(0, reciprocal.getReal()[i]);
            } else {
                assertEquals(1, expected * reciprocal.getReal()[i], 1e-12);
            }
        }
        assertEquals(start ? 15 : source.isZeroCentered() ? 14 : 13, crossings);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void defaultAndFractionalWidthsSurviveShiftedOriginAndProjectReopen(boolean squared, @TempDir Path dir)
            throws Exception {
        for (int length : new int[]{256, 95}) {
            var term = term(squared);
            SwingUtilities.invokeAndWait(() -> {
                var editor = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
                editor.setIndices(Indices.indices1D(length, true));
                editor.setFunctionTerm(term);
                editor.setDefaultWidth(true);
                var width = field(editor, "b");
                assertEquals(Math.sqrt(length), width.getValue());
                if (length == 95) {
                    field(editor, "A₀").setNumber(2);
                    field(editor, "x₀").setNumber(.5);
                    for (String invalid : new String[]{"0", "-3.5"}) {
                        width.setText(invalid);
                        assertThrows(ParseException.class, width::commitEdit);
                    }
                    width.setText("3.5");
                    assertDoesNotThrow(width::commitEdit);
                }
            });
            var source = (Function1D) FunctionFactory.createFunction1D(term, length, true, "Pulse");
            String expression = (squared ? "SINC²" : "SINC") + (length == 256 ? "[x/16]" : "[(x - 0.5) / 3.5]");
            assertTrue(source.getEquation().contains(expression), source::getEquation);
            var invert = new InvertOp();
            var ops = new ArrayList<Operation>(List.of(invert));
            var calculation = new OperatorSystem1D(new CombineOpsRule(new int[]{invert.getPriority(), 1}, ops),
                    new ArrayList<>(List.of(source)), ops);
            checkCurve(source, calculation.getFunction(), squared);
            source.setZeroCentered(false);
            checkCurve(source, calculation.getFunction(), squared);
            var file = dir.resolve("pulse.ssproj").toFile();
            ProjectIO.output(file, calculation).save();
            var project = ProjectIO.open(file);
            var copy = (Function1D) project.getFirst();
            assertFalse(copy.isZeroCentered());
            assertEquals(source.getEquation(), copy.getEquation());
            checkCurve(copy, project.getLast().getFunction(), squared);
        }
    }

    @Test void neighboringSamplesKeepTheirSignsWithoutADeadZone() {
        var pulse = term(false);
        pulse.setCenter(.5);
        pulse.setWidth(3.5);
        var near = pulse.create(new double[]{Math.nextDown(4.0), 4, Math.nextUp(4.0)});
        assertTrue(near[0] > 0);
        assertEquals(0, near[1]);
        assertTrue(near[2] < 0);

        // The translation is smaller than one ulp of the coordinate itself.
        double displacement = 0x1p-56;
        pulse.setCenter(displacement);
        pulse.setWidth(1);
        assertArrayEquals(new double[]{-displacement, displacement}, pulse.create(new double[]{-1, 1}), 1e-31);
        pulse.setCenter(0);
        pulse.setWidth(3 * 0x1p-60);
        // 2^60 divided by 3 is an odd integer plus one third.
        double expected = -Math.sqrt(3) * pulse.getWidth() / (2 * Math.PI);
        assertArrayEquals(new double[]{expected, 1, expected}, pulse.create(new double[]{-1, 0, 1}), 1e-32);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void rectangularProductsAndRingsRetainTheirZeros(boolean centered) {
        int w = 25, h = 19;
        for (boolean squared : new boolean[]{false, true}) {
            var pulse = term(squared);
            pulse.setWidth(5);
            var constant = new ConstantFunctionTerm1D().getDefaultInstance();
            var factors = new ParameterBlock().addSource(pulse).addSource(constant);
            for (var product : List.of(new XYFunctionTerm2D(factors), new PolarFunctionTerm2D(factors))) {
                var samples = product.create(w, h, centered);
                var inverse = new InvertOp().create(image(samples, new double[w*h], w, h, centered));
                for (int row = 0; row < h; row++) for (int col = 0; col < w; col++) {
                    int x = x(col,w,centered), y = y(row,h,centered);
                    double radius = product instanceof XYFunctionTerm2D ? Math.abs(x) : Math.hypot(x, y);
                    if (radius % 5 != 0) continue;
                    double value = radius == 0 ? 1 : 0;
                    assertEquals(value, samples[row*w+col]);
                    assertEquals(value, inverse.getReal()[row*w+col]);
                }
            }
        }
    }
}
