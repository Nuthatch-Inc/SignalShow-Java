package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ModeSelector;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;

class ProfileWidthWorkflowTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    @BeforeEach void setupEditorServices() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }
    @AfterEach void restoreEditorServices() {
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    @Test void dataCanBeTheFirstSelectionWithoutChangingTheModel() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(Indices.indices1D(95,true));
            var term = (DataFunctionTerm1D) new DataFunctionTerm1D(null).getDefaultInstance();
            panel.setFunctionTerm(term);
            assertInstanceOf(DataFunctionTerm1DEditor.class,panel.getEditor());
            assertFalse(term.hasData());
        });
    }

    @Test void interpolationUsesOnlyContributingValues() {
        var block = new DataFunctionTerm1D().getDefaultParamBlock();
        block.addSource(new double[]{1,Double.NaN,2,-1e308,1e308});
        var term = new DataFunctionTerm1D(block);
        term.setMode(Constants.SCALE_AND_PAD_MODE);
        term.setWidth(4.5);
        var expected = new double[]{1,Double.NaN,Double.NaN,Double.NaN,2,-5e307,-1e308,0,1e308};
        var actual = term.create(Indices.indices1D(9,true),9,true);
        assertArrayEquals(expected,actual);
        assertArrayEquals(expected,term.create(9,true));
    }

    @ParameterizedTest
    @CsvSource({"5,15,true,0","4,15,false,1","11,7,true,-2","5,4,false,-1","1,5,true,0","5,1,true,0"})
    void factorChangesSpacingWithoutLosingTheAbsoluteWidth(int stored,int n,boolean centered,int offset,
            @org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        double[] values = java.util.stream.IntStream.rangeClosed(1,stored).asDoubleStream().toArray();
        var term = new DataFunctionTerm1D(new DataFunctionTerm1D().getDefaultParamBlock().addSource(values));
        term.setCenter(offset);
        term.setWidth(2.5);
        SwingUtilities.invokeAndWait(() -> {
            var panel = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(Indices.indices1D(n,centered));
            panel.setFunctionTerm(term);
            var modes = collect(panel,ModeSelector.class).getFirst();
            modes.setSelectedItem("scale by factor");
            assertTrue(term.usesFactor());
            var scale = collect(panel,ParameterEditor.class).get(2);
            assertTrue(scale.getAccessibleContext().getAccessibleName().startsWith("Scale"));
            assertEquals(1.0,term.getScaleFactor());
            for (double factor : new double[]{1, .5, 1.5, 2}) {
                scale.setText(Double.toString(factor));
                assertEquals(factor,term.getScaleFactor());
                double[] expected = new double[n];
                for (int i = 0; i < n; i++) {
                    // Interpolated samples are a sum of triangular unit pulses.
                    double x = x(i,n,centered) - offset;
                    for (int j=0; j<stored; j++) {
                        double delta = x / factor - x(j,stored,centered);
                        expected[i] += values[j] * Math.max(0,1-Math.abs(delta));
                    }
                }
                int count = (int)java.util.Arrays.stream(expected).filter(v -> v>0).count();
                assertEquals(count,term.positionsOnGrid(n,centered));
                if (n > 1) {
                    String caption = count + (count == 1 ? " sample" : " samples");
                    assertTrue(collect(panel,javax.swing.JLabel.class).stream().anyMatch(l -> caption.equals(l.getText())));
                }
                assertArrayEquals(expected,term.create(n,centered),1e-12);
                assertArrayEquals(expected,term.create(Indices.indices1D(n,centered),n,centered),1e-12);
            }
            panel.setWidth(term.unitHandleDistance()*3);
            assertEquals(3,term.getScaleFactor());
            modes.setSelectedIndex(Constants.SCALE_AND_PAD_MODE);
            assertFalse(term.usesFactor());
            assertEquals(2.5,term.getWidth());
            var width = collect(panel,ParameterEditor.class).get(2);
            assertTrue(width.getAccessibleContext().getAccessibleName().startsWith("Width"));
            width.setText("7");
            assertEquals(3.5,term.getWidth());
            modes.setSelectedItem("scale by factor");
            assertEquals(3,term.getScaleFactor());
        });
        var source = (RealImagFunction1D) FunctionFactory.createFunction1D(term,n,centered,"data");
        var file = dir.resolve("profile.ssproj").toFile();
        ProjectIO.output(file,source).save();
        var opened = (Function1D)ProjectIO.open(file).getFirst();
        for (Function1D copy : List.of(source.clone(),opened)) {
            var data = (DataFunctionTerm1D)copy.getPartA().getTermsList().getFirst();
            assertTrue(data.usesFactor());
            assertEquals(3,data.getScaleFactor());
            assertEquals(3.5,data.getWidth());
            assertArrayEquals(source.getReal(),copy.getReal());
            assertNotSame(term.getOriginalData(),data.getOriginalData());
            data.setScaleFactor(1);
            assertEquals(3,term.getScaleFactor());
        }
    }

    @Test void explicitCoordinatesAndResizingShareLinearInterpolation() {
        double[] in = {1, 3, 5};
        var positions = new double[]{-1, -.5, 0, .5, 1, 1.5, 2, 2.5, 3};
        assertArrayEquals(new double[]{0,.5,1,2,3,4,5,2.5,0},
                signals.operation.Interpolator.linearInterpolate(in,positions));
        assertArrayEquals(new double[]{1,2,3,4,5},signals.operation.Interpolator.linearInterpolate(in,5));
        assertArrayEquals(new double[]{3,2,1},signals.operation.Interpolator.linearInterpolate(in,1,0,3));
        assertArrayEquals(new double[]{1},signals.operation.Interpolator.linearInterpolate(in,1));
        assertArrayEquals(new double[]{3,3,3},signals.operation.Interpolator.linearInterpolate(new double[]{3},3));
        assertArrayEquals(new double[]{1,3,5},in);
    }

    @Test void countIncludesBothCropEndpointsAndClipsAtTheGridEdge() {
        var term = new DataFunctionTerm1D(new DataFunctionTerm1D().getDefaultParamBlock()
                .addSource(new double[]{1, 2, 3, 4, 5}));
        term.setWidth(2);
        assertEquals(5,term.positionsOnGrid(9,true));
        assertEquals(3,term.positionsOnGrid(9,false));
        term.setMode(Constants.SCALE_AND_PAD_MODE);
        assertEquals(4,term.positionsOnGrid(9,true));
        assertEquals(2,term.positionsOnGrid(9,false));
        term.setCenter(30);
        assertEquals(0,term.positionsOnGrid(9,true));
        assertThrows(IllegalArgumentException.class, () -> term.setScaleFactor(0));
        assertThrows(IllegalArgumentException.class, () -> term.setScaleFactor(Double.NaN));
    }

    @Test
    void changingTheGridEvaluatesThePreviewOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = new RectApertureFunctionTerm2D(new RectApertureFunctionTerm2D().getDefaultParamBlock()) {
                int evaluations;
                @Override public double[] create(int width, int height, boolean centered) {
                    evaluations++;
                    return super.create(width, height, centered);
                }
            };
            var view = new InteractiveFunctionTerm2DDisplay(null);
            view.setIndices(64, 32, true);
            view.setFunctionTerm(term);
            assertEquals(1, term.evaluations);
            view.setIndices(64, 32, false);
            assertEquals(2, term.evaluations);
            view.setIndices(128, 64, false);
            assertEquals(3, term.evaluations);
        });
    }

    @ParameterizedTest
    @CsvSource({"1,true", "1,false", "5,true", "5,false", "6,true", "6,false", "95,true", "95,false"})
    void displayedWidthControlsAllRequestedSamples(int width, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int n = 95;
            int center = centered ? 0 : n / 2;
            var p = new DataFunctionTerm1D().getDefaultParamBlock();
            p.addSource(new double[]{1, 2, 3, 4, 5});
            var term = new DataFunctionTerm1D(p);
            var panel = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(Indices.indices1D(n, centered));
            panel.setFunctionTerm(term);
            var fields = collect(panel, ParameterEditor.class);
            assertTrue(fields.get(2).getAccessibleContext().getAccessibleName().startsWith("Width"));
            fields.get(1).setText(Integer.toString(center));
            fields.get(2).setText(Integer.toString(width));
            assertEquals(width / 2.0, term.getWidth());
            var modes = collect(panel, ModeSelector.class).getFirst();
            modes.setSelectedIndex(Constants.SCALE_AND_PAD_MODE);
            double[] expected = new double[n];
            for (int j = 0; j < width; j++) {
                expected[n / 2 - width / 2 + j] = width == 1 ? 1 : 1 + j * 4.0 / (width - 1);
            }
            assertArrayEquals(expected, term.create(n, centered), 1e-12, "uniform grid");
            assertArrayEquals(expected, term.create(Indices.indices1D(n, centered), n, centered), 1e-12,
                    "physical coordinates");
            modes.setSelectedIndex(Constants.CROP_MODE);
            for (int k = 0; k < n; k++) {
                expected[k] = Math.abs(k - n / 2) <= width / 2 ? 1 + k * 4.0 / (n - 1) : 0;
            }
            assertArrayEquals(expected, term.create(n, centered), 1e-12, "inclusive crop");
        });
    }

    @ParameterizedTest
    @CsvSource({"false,true", "false,false", "true,true", "true,false"})
    void changingOriginPreservesApertureHandles(boolean letter, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AnalyticFunctionTerm2D prototype = letter ? new EApertureFunctionTerm2D() : new RectApertureFunctionTerm2D();
            var term = (AnalyticFunctionTerm2D) prototype.getDefaultInstance();
            term.setWidth(4); term.setHeight(2);
            term.setCenterX(8); term.setCenterY(6);
            var panel = new EditAnalyticFunctionTermPanel2D(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(64, 32, centered);
            panel.setFunctionTerm(term);
            var view = (InteractiveFunctionTerm2DDisplay) panel.getEditor();
            var controls = collect(panel, ParameterEditor.class);
            assertTrue(controls.get(3).getAccessibleContext().getAccessibleName().startsWith("Half-width"));
            assertTrue(controls.get(4).getAccessibleContext().getAccessibleName().startsWith("Half-height"));
            for (int size : new int[]{64, 128, 64}) {
                boolean origin = size == 64 ? centered : !centered;
                panel.setIndices(size, size / 2, origin);
                Rectangle2D cx = field(view, "centerBoxX"), cy = field(view, "centerBoxY");
                Rectangle2D wx = field(view, "widthBoxX"), wy = field(view, "widthBoxY");
                assertEquals(view.mathToPlotX(4), wx.getCenterX() - cx.getCenterX(), 1e-12);
                assertEquals(view.mathToPlotX(2), cy.getCenterY() - wy.getCenterY(), 1e-12);
                assertEquals(4, term.getWidth()); assertEquals(2, term.getHeight());
                if (!letter) {
                    double[] pixels = term.create(size, size / 2, origin);
                    assertEquals(45, java.util.Arrays.stream(pixels).sum());
                    assertEquals(1, pixels[index(12, 8, size, size / 2, origin)]);
                }
            }
        });
    }

    @ParameterizedTest
    @CsvSource({"true", "false"})
    void imageWidthsStillMeasureTheFullExtent(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var source = image(new double[16 * 8], new double[16 * 8], 16, 8, centered);
            var term = (DataFunctionTerm2D) source.getPartA().getTermsList().getFirst();
            var panel = new EditImageFunctionTermPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(64, 32, centered);
            panel.setFunctionTerm(term);
            var view = collect(panel, InteractiveFunctionTerm2DDisplay.class).getFirst();
            for (boolean origin : new boolean[]{centered, !centered}) {
                panel.setIndices(64, 32, origin);
                Rectangle2D cx = field(view, "centerBoxX"), cy = field(view, "centerBoxY");
                Rectangle2D wx = field(view, "widthBoxX"), wy = field(view, "widthBoxY");
                assertEquals(view.mathToPlotX(8), wx.getCenterX() - cx.getCenterX(), 1e-12);
                assertEquals(view.mathToPlotX(4), cy.getCenterY() - wy.getCenterY(), 1e-12);
            }
        });
    }

    private static <T> List<T> collect(Container parent, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) found.add(type.cast(child));
            else if (child instanceof Container nested) found.addAll(collect(nested, type));
        }
        return found;
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object object, String name) {
        try {
            Field f = object.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return (T) f.get(object);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
