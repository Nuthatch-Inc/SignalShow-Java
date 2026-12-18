package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.AnalyticFunctionTerm1D;
import signals.functionterm.BesselFunctionTerm1D;
import signals.functionterm.HanningWindowFunctionTerm1D;
import signals.functionterm.SquareWaveFunctionTerm1D;
import signals.functionterm.SignedBesselFunctionTerm1D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;
import signals.gui.datagenerator.EditAnalyticFunctionTerm1DPanel;
import signals.gui.datagenerator.GUIEvent;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.plot.Indices;

class MathBesselControlsTest extends MathAuditSupport {
    @Test void settingOrderKeepsTheSpinnerAndProjectIntegerType() {
        var term = (BesselFunctionTerm1D)new BesselFunctionTerm1D().getDefaultInstance();
        AnalyticFunctionTerm1D analytic = term;
        assertTrue(analytic.hasOrder());
        analytic.setOrder(3);
        assertEquals(3, term.getOrder());
        assertThrows(IllegalArgumentException.class, () -> analytic.setOrder(-1));
        assertEquals(3, term.getOrder());
        for (double order : new double[]{0, 1, 2, 5, 100000}) {
            term.setOrder(order);
            assertTrue(term.hasValidOrder());
            assertEquals((int)order, term.getOrder());
            assertInstanceOf(Integer.class, term.getParameter(3));
            assertEquals((int)order, term.getSpinnerModels()[3].getValue());
        }
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, .5, 1.25, 100001, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})
    void invalidOrderPreservesThePreviousValue(double bad) {
        var term = (BesselFunctionTerm1D)new BesselFunctionTerm1D().getDefaultInstance();
        assertThrows(IllegalArgumentException.class, () -> term.setOrder(bad));
        assertThrows(IllegalArgumentException.class, () -> term.setParameter(bad, 3));
        assertEquals(0, term.getOrder());
    }

    @ParameterizedTest
    @ValueSource(doubles = {4, -4})
    void hannHasHalfHeightAtHalfTheDistanceToEitherEdge(double width) {
        var block = new ParameterBlock().add(2.).add(5.).add(width);
        var term = new HanningWindowFunctionTerm1D(block);
        double[] x = {0, 1, 3, 5, 7, 9, 10};
        assertArrayEquals(new double[]{0, 0, 1, 2, 1, 0, 0}, term.create(x), 1e-12);
    }

    @ParameterizedTest @ValueSource(doubles = {0, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidWidthsDoNotProduceSilentGaps(double width) {
        var settings = new ParameterBlock().add(1.).add(0.).add(width);
        var hann = new HanningWindowFunctionTerm1D(settings);
        var bessel = new BesselFunctionTerm1D(settings.add(1));
        var signed = new SignedBesselFunctionTerm1D(settings);
        for (var term : new AnalyticFunctionTerm1D[]{hann, bessel, signed}) {
            assertThrows(IllegalArgumentException.class, () -> term.create(new double[]{-2, 0, 2}));
        }
    }

    @Test void invalidOrderInARawParameterBlockCannotEnterTheRecurrence() {
        var term = new SignedBesselFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(4.).add(-1));
        assertFalse(term.hasValidOrder());
        assertThrows(IllegalArgumentException.class, () -> term.create(new double[]{1}));
        term.setParameter(1., 3);
        assertEquals(1, term.getOrder());
        assertInstanceOf(Integer.class, term.getParameter(3));
        term.getParamBlock().set(Integer.MAX_VALUE, 3);
        assertFalse(term.hasValidOrder());
        assertThrows(IllegalArgumentException.class, term::getOrder);
    }

    @Test void highOrdersAreZeroOnlyWhenTheArgumentIsSmallEnough() {
        var term = new SignedBesselFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(Math.PI).add(1024));
        // At the turning point the same order is large enough to measure.
        double[] x = {0, 1, 256, -256, 1024, -1024};
        double expected = 0;
        for (int i = 0; i < 4096; i++) {
            double t = Math.PI * (i + .5) / 4096;
            expected += Math.cos(1024 * (t - Math.sin(t))) / 4096;
        }
        assertTrue(expected > .04);
        assertArrayEquals(new double[]{0, 0, 0, 0, expected, expected}, term.create(x), 1e-9);
        term.setOrder(100000);
        assertArrayEquals(new double[x.length], term.create(x), 0);
    }

    @Test void menuChoicesAndControlsKeepTheirDistinctMeanings() throws Exception {
        var priorBorders = Core.get().borders;
        var priorMenus = Core.get().dataGeneratorCollections;
        try {
            Core.get().borders = new Borders();
            var menus = Core.get().dataGeneratorCollections = new DataGeneratorCollections();
            SwingUtilities.invokeAndWait(() -> {
                var types = menus.getFunctionTerm1DList();
                var search = menus.getFunctionTerm1DMap();
                assertEquals(types.indexOf(BesselFunctionTerm1D.class) + 1, types.indexOf(SignedBesselFunctionTerm1D.class));
                assertTrue(search.get("signed").contains(SignedBesselFunctionTerm1D.class));
                assertTrue(search.get("radial").contains(BesselFunctionTerm1D.class));
                var selector = new DataGeneratorSelectorPanel(types, search);
                var editor = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
                editor.setIndices(Indices.indices1D(95, true));
                for (String name : new String[]{"Bessel", "Signed Bessel"}) {
                    selector.displayExactMatch(name);
                    selector.selectFirst();
                    assertEquals(name, selector.getList().getSelectedValue().toString());
                    var term = (BesselFunctionTerm1D)selector.getSelectedItem().getDefaultInstance();
                    boolean signed = term instanceof SignedBesselFunctionTerm1D;
                    assertEquals(name.equals("Signed Bessel"), signed);
                    assertEquals(signed ? 1 : 0, term.getOrder());
                    editor.setFunctionTerm(term);
                    var order = control(editor, "Order (n)");
                    assertNotNull(order);
                    order.setText("5");
                    assertEquals(5, term.getOrder());
                    assertInstanceOf(Integer.class, term.getParameter(3));
                    order.setText("1.5");
                    assertEquals(5, term.getOrder());
                }
                selector.displayExactMatch("Square Wave");
                selector.selectFirst();
                var square = (SquareWaveFunctionTerm1D)selector.getSelectedItem().getDefaultInstance();
                editor.setFunctionTerm(square);
                var period = control(editor, "X₀");
                assertNotNull(period);
                period.setText("4");
                assertDoesNotThrow(period::commitEdit);
                for (String invalid : new String[]{"0", "-4"}) {
                    period.setText(invalid);
                    assertThrows(java.text.ParseException.class, period::commitEdit);
                    assertEquals(4, square.getWidth());
                }
                period.setText("0.5");
                assertDoesNotThrow(period::commitEdit);
                assertEquals(.5, square.getWidth());

                selector.displayExactMatch("Hanning Window");
                selector.selectFirst();
                var hann = (HanningWindowFunctionTerm1D)selector.getSelectedItem().getDefaultInstance();
                editor.setFunctionTerm(hann);
                var halfWidth = control(editor, "Half-width (b)");
                assertNotNull(halfWidth);
                halfWidth.setText("4");
                assertEquals(4, hann.getWidth());
                assertArrayEquals(new double[]{0, .5, 1, .5, 0}, hann.create(new double[]{-4, -2, 0, 2, 4}), 1e-12);
            });
        } finally {
            Core.get().borders = priorBorders;
            Core.get().dataGeneratorCollections = priorMenus;
        }
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void reopenedProfileCanChangeOrderWithoutChangingArgument(boolean signed, @TempDir Path dir) throws Exception {
        var p = new ParameterBlock().add(1.).add(0.).add(4.).add(1);
        var term = signed ? new SignedBesselFunctionTerm1D(p) : new BesselFunctionTerm1D(p);
        var f = FunctionFactory.createFunction1D(term, 95, true, "wave");
        var file = dir.resolve("lesson.ssproj").toFile();
        ProjectIO.output(file, f).save();
        var g = assertInstanceOf(Function1D.class, ProjectIO.open(file).getFirst());
        var copy = assertInstanceOf(BesselFunctionTerm1D.class, g.getPartA().getTermsList().getFirst());
        assertEquals(term.getClass(), copy.getClass());
        assertEquals(1, copy.getOrder());
        assertArrayEquals(f.getReal(), g.getReal());
        assertEquals(signed ? -.5668240889 : .5668240889, g.getReal()[45], 2e-6);
        copy.setOrder(2);
        g.setPartA(g.getPartA());
        assertEquals(g.getReal()[45], g.getReal()[49], 1e-12);
        assertNotEquals(f.getReal()[45], g.getReal()[45]);
        ProjectIO.output(file, g).save();
        var edited = assertInstanceOf(Function1D.class, ProjectIO.open(file).getFirst());
        assertArrayEquals(g.getReal(), edited.getReal());
        assertEquals(2, ((BesselFunctionTerm1D)edited.getPartA().getTermsList().getFirst()).getOrder());
    }

    private static ParameterEditor control(Container parent, String label) {
        for (Component child : parent.getComponents()) {
            if (child instanceof ParameterEditor field
                    && field.getAccessibleContext().getAccessibleName().startsWith(label)) return field;
            if (child instanceof Container nested) {
                ParameterEditor match = control(nested, label);
                if (match != null) return match;
            }
        }
        return null;
    }
}
