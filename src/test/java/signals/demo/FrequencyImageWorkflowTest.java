package signals.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.text.ParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoublePredicate;
import javax.swing.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import signals.core.Core;
import signals.core.DisplayOptions;
import signals.core.FunctionCreationOptions;
import signals.core.FunctionFactory;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.ParameterEditor;
import signals.gui.plot.ImageDisplayPanel;
import signals.gui.plot.ImageRadiusDisplayPanel.RadiusImageAxesPanel;

class FrequencyImageWorkflowTest {
    private final Map<Field, Object> previous = new HashMap<>();

    private void install(String name, Object value) throws Exception {
        Field field = Core.class.getDeclaredField(name);
        field.setAccessible(true);
        previous.put(field, field.get(Core.get()));
        field.set(Core.get(), value);
    }

    @BeforeEach void setUp() throws Exception {
        install("functionCreationOptions", new FunctionCreationOptions());
        install("displayOptions", new DisplayOptions());
        install("colors", new Colors());
        install("borders", new Borders());
    }

    @AfterEach void restore() throws Exception {
        for (var entry : previous.entrySet()) entry.getKey().set(Core.get(), entry.getValue());
    }

    // Each signed tone has independent phase and amplitude. Include both cutoff circles.
    private static double[][] tones(int w, int h, boolean centered, DoublePredicate include) {
        int[][] bins = {{0,0}, {0,1}, {0,-1}, {-1,0}, {2,1}, {0,-3}, {3,0}, {-4,0}, {3,-3}};
        double[][] result = new double[2][w * h];
        for (int j = 0; j < bins.length; j++) {
            int u = bins[j][0], v = bins[j][1];
            if (Math.abs(u) > w/2 || Math.abs(v) > h/2 || !include.test(Math.hypot(u, v))) continue;
            for (int row = 0; row < h; row++) for (int col = 0; col < w; col++) {
                int x = col - (centered ? w/2 : 0), y = h - 1 - row - (centered ? h/2 : 0);
                double phase = 2 * Math.PI * ((double)u*x/w + (double)v*y/h) + .37*(j+1);
                result[0][row*w+col] += Math.cos(phase) / (j+1);
                result[1][row*w+col] += Math.sin(phase) / (j+1);
            }
        }
        return result;
    }

    private static void same(double[][] expected, double[][] actual) {
        assertArrayEquals(expected[0], actual[0], 1e-10, "Real");
        assertArrayEquals(expected[1], actual[1], 1e-10, "Imaginary");
    }

    @ParameterizedTest
    @CsvSource({"9,7,true", "9,7,false", "10,7,true", "9,8,false", "10,8,true", "9,1,false", "1,7,true"})
    void dcAndSignedTonesStayInTheirOwnBands(int w, int h, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[][] input = tones(w, h, centered, r -> true);
            var model = new FrequencyLocation2DModel(
                    FunctionFactory.createFunction2D(input[0], input[1], centered, "Tones", w, h));
            var demo = model.createView();
            demo.innerRadiusEditor.setNumber(1);
            demo.outerRadiusEditor.setNumber(3);
            same(tones(w,h,centered,r -> r > 0 && r <= 1), demo.lpfiltered);
            same(tones(w,h,centered,r -> r > 1 && r <= 3), demo.bandfiltered);
            same(tones(w,h,centered,r -> r > 3), demo.hpfiltered);
            demo.dcCheckBox.doClick(0);
            same(tones(w,h,centered,r -> r <= 1), demo.lpfiltered);
            demo.lfCheckBox.doClick(0);
            demo.imagButton.doClick(0);
            var reopened = model.clone().createView();
            assertTrue(reopened.imagButton.isSelected());
            same(tones(w,h,centered,r -> r == 0), reopened.lpfiltered);
        });
    }

    @Test void cutoffsCannotCommitAnIgnoredValue() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var model = new FrequencyLocation2DModel(FunctionFactory.createFunction2D(
                    new double[512], new double[512], true, "Cutoffs", 32, 16));
            var demo = model.createView();
            var inner = demo.innerRadiusEditor;
            var outer = demo.outerRadiusEditor;
            inner.setText("3");
            assertDoesNotThrow(inner::commitEdit);
            outer.setText("4");
            assertDoesNotThrow(outer::commitEdit);
            assertNull(inner.getNextValue());
            assertNull(outer.getPreviousValue());
            for (String invalid : new String[]{"0", "4", "8"}) {
                inner.setText(invalid);
                assertThrows(ParseException.class, inner::commitEdit);
            }
            outer.setText("3");
            assertThrows(ParseException.class, outer::commitEdit);
            var copy = model.clone().createView();
            assertEquals(3, copy.innerRadius);
            assertEquals(4, copy.outerRadius);
            copy.outerRadiusEditor.setNumber(8);
            assertEquals(4.0, copy.innerRadiusEditor.getNextValue());
        });
    }

    @ParameterizedTest @CsvSource({"32,16,0", "32,16,1", "9,7,1", "31,15,1"})
    void impulseAndEmptyInputHaveUniformFiniteSpectrumPreviews(int w, int h, int amplitude) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] data = new double[w*h];
            data[(h/3)*w+2] = amplitude;
            var demo = new FilteringDemo2D(FunctionFactory.createFunction2D(
                    data, new double[w*h], true, "Impulse", w, h));
            for (double value : demo.logMagnitudeTransform) assertEquals(amplitude, value);
        });
    }

    @Test void compactDesktopKeepsBothImagesAndEveryParameterReachable() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var source = FunctionFactory.createFunction2D(new double[512], new double[512], true, "Grid", 32, 16);
            var locations = new FrequencyLocation2D(source);
            var filtering = new FilteringDemo2D(source);
            filtering.gaussianFilterButton.doClick(0);
            filtering.brFilterButton.doClick(0);
            assertEquals(5, Arrays.stream(filtering.filterParamPanel.getComponents())
                    .filter(ParameterEditor.class::isInstance).count());
            for (int width : new int[]{613, 1180, 613}) {
                for (JPanel demo : new JPanel[]{locations, filtering}) {
                    demo.setSize(width, width == 613 ? 485 : 690);
                    layout(demo);
                    checkVisible(demo);
                }
            }
        });
    }

    @ParameterizedTest @CsvSource({"32,16", "17,33", "33,17"})
    void coloredRingsFollowTheDisplayedSampleCentersAndStopAtThePaddedEdge(int w, int h) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var demo = new FrequencyLocation2D(FunctionFactory.createFunction2D(
                    new double[w*h], new double[w*h], false, "Grid", w, h));
            demo.innerRadiusEditor.setNumber(2.35);
            demo.outerRadiusEditor.setNumber(4.35);
            var axes = (RadiusImageAxesPanel) demo.frequencyDisplayPanel.getComponent(0);
            for (int width : new int[]{1180, 613, 1180}) {
                demo.setSize(width, 485);
                layout(demo);
                int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
                var overlay = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
                var g = overlay.createGraphics();
                axes.drawRadii(g);
                g.dispose();
                // The preview first fits the rectangle into a 256-pixel square.
                double dx = (256*w/Math.max(w,h)) * side / (256.0*w);
                double dy = (256*h/Math.max(w,h)) * side / (256.0*h);
                for (int u : new int[]{-7, -5, -4, -2, 0, 2, 4, 5, 7}) {
                    for (int v : new int[]{-5, -2, 0, 2, 5}) {
                        double r = Math.hypot(u, v);
                        Color band = r <= 2.35 ? Color.BLUE : r <= 4.35 ? Color.GREEN : Color.RED;
                        int x = (int)((side - w*dx)/2 + (w/2 + .5 + u)*dx);
                        int y = (int)((side + h*dy)/2 - (h/2 + .5 + v)*dy);
                        var color = new Color(overlay.getRGB(x, y), true);
                        // The antialiased outline can darken the band near a cutoff.
                        int high = color.getRed(), mid = color.getGreen(), low = color.getBlue();
                        Color visible = high > mid && high > low ? Color.RED
                                : mid > high && mid > low ? Color.GREEN
                                : low > high && low > mid ? Color.BLUE : null;
                        assertEquals(band, visible, "bin " + u + "," + v);
                    }
                }
                assertEquals(0, overlay.getRGB(4, 4), "No band in the blank margin");
            }
        });
    }

    private static void layout(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container child) layout(child);
    }

    private static void checkVisible(JComponent root) {
        if (root instanceof ImageDisplayPanel || root instanceof JRadioButton || root instanceof JCheckBox
                || root instanceof JLabel || root instanceof ParameterEditor || root instanceof ImageDisplayPanel.ImageAxesPanel) {
            assertEquals(new Rectangle(root.getSize()), root.getVisibleRect(), root.getClass().getSimpleName());
            if (root instanceof JLabel || root instanceof AbstractButton) {
                assertTrue(root.getWidth() >= root.getPreferredSize().width, root::toString);
            }
            if (root instanceof ParameterEditor spin) {
                assertNotNull(spin.getAccessibleContext().getAccessibleName());
            }
        }
        for (Component child : root.getComponents()) if (child instanceof JComponent jc) checkVisible(jc);
    }
}
