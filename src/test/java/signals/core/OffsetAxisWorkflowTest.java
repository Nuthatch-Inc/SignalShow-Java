package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.plot.Indices;
import signals.gui.plot.PlotGraphic;

class OffsetAxisWorkflowTest extends MathAuditSupport {
    @ParameterizedTest @CsvSource({"2,3,true,false", "-3,-2,true,false", "101,102,false,false",
            "-102,-101,false,false", ".84,.87,true,true", "-.87,-.84,false,true"})
    void offsetSignalsKeepTheirLabelsWithoutDrawingAFakeZero(double low, double high,
            boolean centered, boolean phase) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double factor = phase ? Math.PI : 1;
            double[] values = new double[17];
            Arrays.setAll(values, i -> factor * (i % 2 == 0 ? low : high));
            var plot = new PlotGraphic(new Dimension(640, 320)) {
                void verify(int width, int height) {
                    setSize(width, height);
                    sizeChanged();
                    var screen = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                    var graphics = screen.createGraphics();
                    try { paint(graphics); } finally { graphics.dispose(); }

                    int top = plottingMath.getOffset(), bottom = height - top - 1;
                    boolean above = high < 0;
                    assertTrue(above ? xAxis.getY1() < 0 : xAxis.getY1() > height);
                    assertEquals(plottingMath.mathToPlotY(0), xAxis.getY1(), 1e-7);
                    assertEquals(above ? top : bottom, tickMarksX.getBounds2D().getCenterY(), 1e-7);
                    assertEquals(List.of(top, bottom), ticksYLocations);
                    int first = centered ? -values.length / 2 : 0;
                    assertTrue(tickMarksY.getBounds2D().getMaxX() <= plottingMath.mathToPlotX(first) + 1e-8);
                    for (int i = first; i < first + values.length; i++) {
                        double pixel = plottingMath.mathToPlotX(i);
                        assertEquals(i, plottingMath.plotToMathX(pixel), 1e-10);
                    }
                    var suffix = phase ? "π" : "";
                    assertEquals(List.of(StringConversions.parameter(high) + suffix,
                            StringConversions.parameter(low) + suffix), ticksYLabels);

                    // Test the lettering separately from the trace and axes.
                    // Each index must be visible in the top or bottom margin.
                    var ink = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                    var pen = ink.createGraphics();
                    try {
                        drawTickMarks(pen);
                        var font = pen.getFontMetrics();
                        int start = above ? 0 : bottom + 6, end = above ? top - 5 : height;
                        for (int i = 0; i < ticksXLocations.size(); i++) {
                            int center = ticksXLocations.get(i);
                            int count = 0;
                            for (int y = start; y < end; y++) {
                                for (int x = center - 14; x <= center + 14; x++) {
                                    if (ink.getRGB(x, y) != 0) count++;
                                }
                            }
                            assertTrue(count >= font.stringWidth(ticksXLabels.get(i)), ticksXLabels.get(i));
                        }
                    } finally { pen.dispose(); }
                }
            };
            plot.setPiScaledYAxis(phase);
            plot.add(Indices.indices1D(values.length, centered), values, "Offset");
            plot.verify(640, 320);
            plot.verify(360, 174);
        });
    }
}
