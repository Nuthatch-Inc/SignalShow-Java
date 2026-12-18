package signals.gui.plot;

import static org.junit.jupiter.api.Assertions.*;

import java.text.FieldPosition;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlotTickTest {
    @ParameterizedTest @ValueSource(doubles={4.8e9, 4.8e-9})
    void largeAndSmallHistogramRangesHaveReadableTickWidths(double bound) {
        var plot = new PlottingMath(570, 360, 20);
        plot.formatter = NumberFormat.getNumberInstance(Locale.ROOT);
        plot.setWindow(new double[]{-bound, bound}, new double[]{0, 1});
        plot.createTicksX();
        assertTrue(plot.getTicksXLabels().size() >= 4);
        for (String label : plot.getTicksXLabels()) {
            assertTrue(label.length() <= 7, label);
            double value = Double.parseDouble(label);
            assertTrue(Math.abs(value) > 0 && Math.abs(value) <= bound);
        }
    }

    // Fail fast if a future zero step keeps adding labels. Never fill the test JVM's heap.
    private PlottingMath plot(int size) {
        var plot = new PlottingMath(size, size, 0);
        plot.formatter = new NumberFormat() {
            int count;
            final NumberFormat delegate = NumberFormat.getNumberInstance(Locale.ROOT);
            @Override public StringBuffer format(double number, StringBuffer result, FieldPosition field) {
                if (++count > 64) throw new AssertionError("Tick generation failed to advance");
                return delegate.format(number, result, field);
            }
            @Override public StringBuffer format(long number, StringBuffer result, FieldPosition field) {
                return format((double) number, result, field);
            }
            @Override public Number parse(String text, ParsePosition position) {
                return delegate.parse(text, position);
            }
        };
        return plot;
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void twoByTwoGridsShowBothCoordinates(boolean centered) {
        var plot = plot(256);
        double[] bounds = centered ? new double[]{-1, 0} : new double[]{0, 1};
        plot.setWindow(bounds, bounds);
        plot.createTicksX(bounds);
        plot.createTicksY(bounds);
        var labels = List.of("0", centered ? "-1" : "1");
        assertEquals(labels, plot.getTicksXLabels());
        assertEquals(labels, plot.getTicksYLabels());
        assertEquals(centered ? List.of(255, 0) : List.of(0, 255), plot.getTicksXLocations());
        assertEquals(centered ? List.of(0, 255) : List.of(255, 0), plot.getTicksYLocations());
    }

    @Test void noDuplicateTicksWhileALayoutHasOnlyOnePixel() {
        var plot = plot(1);
        double[] bounds = {-1, 1};
        plot.setWindow(bounds, bounds);
        plot.createTicksX(bounds);
        plot.createTicksY(bounds);
        assertEquals(List.of(0), plot.getTicksXLocations());
        assertEquals(List.of(0), plot.getTicksYLocations());
        plot.createTicksX();
        plot.createTicksY(false);
        assertTrue(plot.getTicksXLocations().isEmpty());
        assertEquals(List.of(0), plot.getTicksYLocations());
        plot.createTicksY(true);
        assertEquals(List.of(0), plot.getTicksYLocations());
    }

    @ParameterizedTest @ValueSource(ints = {1, 3, 127, 128, 255, 256, 512, 1024})
    void sampleLabelsRespectBothEndpointsAndIgnorePanelPadding(int samples) {
        for (int padding : new int[]{0, 10}) {
            for (int side : new int[]{215, 256, 400}) {
                var p = new PlottingMath(side, side, padding);
                p.formatter = NumberFormat.getNumberInstance(Locale.ROOT);
                for (int start : new int[]{-samples / 2, 0}) {
                    double[] bounds = samples == 1 ? new double[]{-.5,.5} : new double[]{start,start + samples - 1};
                    p.setWindow(bounds, bounds);
                    p.createTicksX(bounds);
                    p.createTicksY(bounds);
                    int step = (int)Math.ceil(Math.max(Math.abs(bounds[0]), Math.abs(bounds[1])) / 4);
                    var expected = new java.util.HashSet<String>();
                    for (int i = start; i < start + samples; i++) {
                        if (i % step == 0) expected.add(Integer.toString(i));
                    }
                    assertEquals(expected, new java.util.HashSet<>(p.getTicksXLabels()));
                    assertEquals(expected, new java.util.HashSet<>(p.getTicksYLabels()));
                    for (var locations : List.of(p.getTicksXLocations(), p.getTicksYLocations())) {
                        assertEquals(expected.size(), locations.size());
                        for (int location : locations)
                            assertTrue(location >= padding && location < side - padding);
                    }
                }
            }
        }
    }
}
