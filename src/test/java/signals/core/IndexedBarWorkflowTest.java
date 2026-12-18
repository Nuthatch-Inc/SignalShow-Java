package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.core.Constants.Part;
import signals.core.Constants.PlotStyle;
import signals.gui.Borders;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.gui.plot.*;

class IndexedBarWorkflowTest extends MathAuditSupport {
    private Borders old;
    @BeforeEach void prepare() { old = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = old; }

    @ParameterizedTest @CsvSource({"16,true,4", "16,false,4", "32,true,-16", "32,false,-1",
            "17,true,8", "17,true,-8", "17,false,-1", "17,false,0", "1,true,0"})
    void draggingThroughBothHalvesOfThePaintedFftPeakSelectsItsActualBin(int n, boolean centered, int k) throws Exception {
        double[] real = new double[n], imag = new double[n];
        for (int j = 0; j < n; j++) {
            double angle = 2 * Math.PI * k * (j - (centered ? n / 2 : 0)) / n;
            real[j] = Math.cos(angle);
            imag[j] = Math.sin(angle);
        }
        var tone = FunctionFactory.createFunction1D(real, imag, centered, "Tone");
        int first = centered ? -n / 2 : 0, last = first + n - 1;
        int bin = centered ? k : Math.floorMod(k, n);
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ReImFunction1DToolBar(tone) {
                Function1DOverviewPanel panel;
                @Override public void setContent(Component c, String tab) { panel = (Function1DOverviewPanel)c; }
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.plotFFT();
                DisplayCursorPanel[] parts = field(toolbar.panel, "plots");
                key(parts[FunctionOverviewPanel.MAG], JComponent.WHEN_FOCUSED, "ENTER");
                PlotCursorPanel view = field(toolbar.panel, "largePlotPanel");
                JComboBox<?> styles = field(toolbar.panel, "styleChooser");
                var plot = view.getGraphic();
                paint(plot, 640);
                double[] original = plot.getXExtrema().clone();
                styles.setSelectedItem(PlotStyle.HISTOGRAM);
                for (int width : new int[]{640, 473}) {
                    var pixels = paint(plot, width);
                    PlottingMath math = field(plot, "plottingMath");
                    var series = plot.getDataSequences().getFirst();
                    GeneralPath fill = field(series, "fillGraphic");
                    assertEquals(Math.sqrt(n), series.getYData()[bin - first], 1e-10);
                    int row = (int)Math.round(math.mathToPlotY(.8 * Math.sqrt(n)));
                    int left = 0, right = pixels.getWidth() - 1;
                    while (left < right && !fill.contains(left, row)) left++;
                    while (right > left && !fill.contains(right, row)) right--;
                    assertTrue(right > left + 6, "There must be a visible peak");
                    view.cursorActionCode();
                    for (double fraction : new double[]{.75, .25}) {
                        int pixel = (int)Math.round(left + fraction * (right - left));
                        assertEquals(series.getColor().getRGB(), pixels.getRGB(pixel, row));
                        drag(plot, pixel, row);
                        assertEquals(bin, plot.getCursorLocation());
                        List<JLabel> labels = field(view, "labels");
                        assertTrue(labels.getFirst().getText().contains("(" + bin + ", "), labels.getFirst().getText());
                    }
                    JPanel buttons = field(view, "toolBar");
                    String step = bin == last ? "LEFT" : "RIGHT";
                    key(buttons, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, step);
                    assertEquals(bin == last ? Math.max(first, bin - 1) : bin + 1, plot.getCursorLocation());
                    for (String label : math.getTicksXLabels()) {
                        int value = Integer.parseInt(label);
                        assertTrue(value >= first && value <= last, label);
                    }
                    assertTrue(math.mathToPlotX(first - .5) >= 19.99);
                    assertTrue(math.mathToPlotX(last + .5) < width - 19);
                }
                styles.setSelectedItem(PlotStyle.SMOOTH);
                assertArrayEquals(original, plot.getXExtrema(), "restore the line scale immediately");
            } finally {
                if (toolbar.panel != null) toolbar.panel.deconstruct();
                toolbar.deconstruct();
            }
        });
    }

    @ParameterizedTest @CsvSource({"8,true,1", "9,false,1", "8,false,0.00001", "9,true,0.00001"})
    void signedTimeSamplesKeepBothOuterEdgesAndTheirActualHeight(int n, boolean centered, double scale) throws Exception {
        double[] real = new double[n];
        for (int i = 0; i < n; i++) real[i] = scale * (i % 2 == 0 ? -2 : 3);
        var input = FunctionFactory.createFunction1D(real, new double[n], centered, "Steps");
        SwingUtilities.invokeAndWait(() -> {
            var panel = new PlotCursorPanel(new Dimension(640, 320));
            try {
                panel.showToolBar();
                panel.addPlot(new SourceData1D(input, Part.REAL_PART));
                PlotGraphic plot = panel.getGraphic();
                paint(plot, 640);
                panel.setPlotStyle(0, PlotStyle.HISTOGRAM);
                for (int width : new int[]{640, 497}) {
                    paint(plot, width);
                    PlottingMath math = field(plot, "plottingMath");
                    GeneralPath fill = field(plot.getDataSequences().getFirst(), "fillGraphic");
                    for (int i = 0; i < n; i++) {
                        int x = i - (centered ? n / 2 : 0);
                        double y = math.mathToPlotY(real[i] / 2);
                        assertTrue(Math.abs(y - math.mathToPlotY(0)) > 40);
                        assertTrue(fill.contains(math.mathToPlotX(x - .4), y));
                        assertTrue(fill.contains(math.mathToPlotX(x + .4), y));
                        assertFalse(fill.contains(math.mathToPlotX(x), math.mathToPlotY(-real[i] / 2)));
                    }
                }
            } finally { panel.deconstruct(); }
        });
    }

    private static void key(JComponent target, int condition, String key) {
        var name = target.getInputMap(condition).get(KeyStroke.getKeyStroke(key));
        var action = target.getActionMap().get(name);
        assertTrue(action.isEnabled());
        action.actionPerformed(new ActionEvent(target, ActionEvent.ACTION_PERFORMED, key));
    }

    private static BufferedImage paint(PlotGraphic graph, int width) {
        if (graph.getWidth() != width) {
            graph.setSize(width, 320);
            graph.sizeChanged();
        }
        var image = new BufferedImage(width, 320, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        try { graph.paint(g); } finally { g.dispose(); }
        return image;
    }

    private static void drag(PlotGraphic graph, int x, int y) {
        paint(graph, graph.getWidth());
        PlottingMath math = field(graph, "plottingMath");
        int start = (int)Math.round(math.mathToPlotX(graph.getCursorLocation()));
        graph.dispatchEvent(new MouseEvent(graph, MouseEvent.MOUSE_PRESSED, 1, 0, start, y, 1, false));
        graph.dispatchEvent(new MouseEvent(graph, MouseEvent.MOUSE_DRAGGED, 2, MouseEvent.BUTTON1_DOWN_MASK, x, y, 0, false));
        graph.dispatchEvent(new MouseEvent(graph, MouseEvent.MOUSE_RELEASED, 3, 0, x, y, 1, false));
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object obj, String name) {
        for (Class<?> t = obj.getClass(); t != null; t = t.getSuperclass()) try {
            Field field = t.getDeclaredField(name);
            field.setAccessible(true);
            return (T)field.get(obj);
        } catch (NoSuchFieldException ignored) {
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
        throw new AssertionError(name);
    }
}
