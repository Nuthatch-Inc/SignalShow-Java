package signals.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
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

class FrequencyPeakWorkflowTest {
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
    private static double[][] tone(int w, int h, boolean centered, int u, int v) {
        double[][] z = new double[2][w*h];
        for (int i = 0; i < w*h; i++) {
            int x = i % w - (centered ? w/2 : 0);
            int y = h - 1 - i / w - (centered ? h/2 : 0);
            double phase = 2*Math.PI*((double)u*x/w + (double)v*y/h);
            z[0][i] = Math.cos(phase);
            z[1][i] = Math.sin(phase);
        }
        return z;
    }

    private static void layout(Container panel) {
        panel.doLayout();
        for (Component child : panel.getComponents()) if (child instanceof Container c) layout(c);
    }

    private static Color painted(ImageDisplayPanel display, int w, int h, boolean centered, int u, int v) {
        var axes = display.getComponent(0);
        int side = axes.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        int width = Math.max(1, side*w/Math.max(w,h)), height = Math.max(1, side*h/Math.max(w,h));
        int col = centered ? w/2 + u : Math.floorMod(u, w);
        int row = h - 1 - (centered ? h/2 + v : Math.floorMod(v, h));
        int x = (centered ? (side-width)/2 : 0) + (int)((col+.5)*width/w);
        int y = (centered ? (side-height)/2 : side-height) + (int)((row+.5)*height/h);
        var image = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        axes.paint(g);
        g.dispose();
        return new Color(image.getRGB(x, y));
    }

    @ParameterizedTest
    @CsvSource({"1024,64,true,0,0", "1024,64,false,0,0", "127,255,true,0,0", "257,129,false,-4,7",
            "512,64,true,8,0", "64,512,false,0,-24", "32,16,true,8,0", "9,7,false,-4,3"})
    void strongestToneAndItsBandRemainVisibleOnResize(int w, int h, boolean centered, int u, int v) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var z = tone(w, h, centered, u, v);
            var input = FunctionFactory.createFunction2D(z[0], z[1], centered, "Tone", w, h);
            var filter = new FilteringDemo2D(input);
            var locations = new FrequencyLocation2D(input);
            double radius = Math.hypot(u, v);
            for (int width : new int[]{1180, 613, 1180}) {
                for (JPanel demo : new JPanel[]{filter, locations}) {
                    demo.setSize(width, width == 613 ? 485 : 690);
                    layout(demo);
                }
                var overlay = painted(filter.frequencyPanel, w, h, centered, u, v);
                assertEquals(255, overlay.getGreen(), 1, "Cyan spectrum");
                assertEquals(255, overlay.getBlue(), 1);
                assertEquals(255, overlay.getRed(), 1, "Red gain at the same bin");
                var band = painted(locations.frequencyDisplayPanel, w, h, true, u, v);
                assertEquals(radius <= 8 ? 255 : 205, band.getBlue(), 1, "Low");
                assertEquals(radius > 8 && radius <= 24 ? 255 : 205, band.getGreen(), 1, "Mid");
                assertEquals(radius > 24 ? 255 : 205, band.getRed(), 1, "High");
            }
            filter.hpFilterButton.doClick(0);
            assertEquals(Color.CYAN, painted(filter.frequencyPanel, w, h, centered, u, v));
            if (radius == 8) {
                locations.innerRadiusEditor.setNumber(7.5);
                var moved = painted(locations.frequencyDisplayPanel, w, h, true, u, v);
                assertEquals(255, moved.getGreen());
                assertEquals(205, moved.getBlue());
                assertArrayEquals(z[0], locations.bandfiltered[0], 1e-10);
                assertArrayEquals(z[1], locations.bandfiltered[1], 1e-10);
            }
        });
    }

    @Test void weakToneSurvivesAboveThePreviewFloorAndRawBinsSurviveBelowIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 127, h = 63;
            var a = tone(w, h, true, 1, 0);
            var b = tone(w, h, true, 2, 0);
            for (int i = 0; i < w*h; i++) {
                a[0][i] = 1 + a[0][i]*1e-11 + b[0][i]*1e-14;
                a[1][i] = a[1][i]*1e-11 + b[1][i]*1e-14;
            }
            var input = FunctionFactory.createFunction2D(a[0], a[1], true, "Weak tones", w, h);
            var filter = new FilteringDemo2D(input);
            var locations = new FrequencyLocation2D(input);
            locations.setSize(1180, 690);
            layout(locations);
            int dc = h/2*w + w/2;
            assertEquals(1e-14, filter.transform.getReal()[dc+2]/Math.sqrt(w*h), 5e-16);
            assertEquals(1e-14, locations.fdreal[dc+2]/(w*h), 5e-16);
            assertEquals(1.0/12, filter.logMagnitudeTransform[dc+1], 1e-5);
            assertEquals(0, filter.logMagnitudeTransform[dc+2]);
            assertEquals(2, Arrays.stream(filter.logMagnitudeTransform).filter(band -> band > 0).count());
            // The blue overlay leaves 205/255 of the base intensity in red.
            assertEquals(205.0/12, painted(locations.frequencyDisplayPanel, w, h, true, 1, 0).getRed(), 1);
            assertEquals(0, painted(locations.frequencyDisplayPanel, w, h, true, 2, 0).getRed());
        });
    }

    @Test void silenceShowsOnlyTheFilterAndTint() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 95, h = 63;
            var input = FunctionFactory.createFunction2D(new double[w*h], new double[w*h], true, "Blank", w, h);
            var filter = new FilteringDemo2D(input);
            var locations = new FrequencyLocation2D(input);
            for (JPanel demo : new JPanel[]{filter, locations}) {
                demo.setSize(613, 485);
                layout(demo);
            }
            assertEquals(Color.RED, painted(filter.frequencyPanel, w, h, true, 0, 0));
            parameter(filter, 0).setNumber(0);
            assertEquals(Color.BLACK, painted(filter.frequencyPanel, w, h, true, 0, 0));
            assertEquals(new Color(0, 0, 50), painted(locations.frequencyDisplayPanel, w, h, true, 0, 0));
        });
    }

    @ParameterizedTest @CsvSource({"8,9", "9,8"})
    void twoTonesInOnePixelShowTheLargerTonesGainAndBand(int strong, int weak) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 1024, h = 32;
            var a = tone(w, h, true, strong, 0);
            var b = tone(w, h, true, weak, 0);
            for (int i = 0; i < w*h; i++) {
                a[0][i] += .5*b[0][i];
                a[1][i] += .5*b[1][i];
            }
            var input = FunctionFactory.createFunction2D(a[0], a[1], true, "Neighboring tones", w, h);
            var filter = new FilteringDemo2D(input);
            var locations = new FrequencyLocation2D(input);
            parameter(filter, 2).setNumber(8.5);
            for (JPanel demo : new JPanel[]{filter, locations}) {
                demo.setSize(1180, 690);
                layout(demo);
            }
            // At four bins per pixel both occupy columns 520 through 523.
            var gain = painted(filter.frequencyPanel, w, h, true, 8, 0);
            assertEquals(strong == 8 ? Color.WHITE : Color.CYAN, gain);
            var band = painted(locations.frequencyDisplayPanel, w, h, true, 8, 0);
            assertEquals(strong == 8 ? 255 : 205, band.getBlue(), 1);
            assertEquals(strong == 9 ? 255 : 205, band.getGreen(), 1);
            // The lower frequency passes even when its stronger neighbor hides it.
            checkOutput(tone(w, h, true, 8, 0), filter, strong == 8 ? 1 : .5);
        });
    }

    @ParameterizedTest @CsvSource({"true,0", "true,1", "false,0", "false,1"})
    void aNarrowDcMaskRemainsVisibleOnAnEmptyOrFlatSpectrum(boolean centered, int amplitude) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 1024, h = 64;
            var impulse = new double[w*h];
            impulse[(centered ? h - 1 - h/2 : h - 1)*w + (centered ? w/2 : 0)] = amplitude;
            var input = FunctionFactory.createFunction2D(impulse, new double[w*h], centered, "Impulse", w, h);
            var filter = new FilteringDemo2D(input);
            var locations = new FrequencyLocation2D(input);
            parameter(filter, 2).setNumber(.5);
            locations.innerRadiusEditor.setNumber(.5);
            for (int width : new int[]{1180, 613}) {
                for (JPanel demo : new JPanel[]{filter, locations}) {
                    demo.setSize(width, width == 613 ? 485 : 690);
                    layout(demo);
                }
                assertEquals(amplitude == 0 ? Color.RED : Color.WHITE,
                        painted(filter.frequencyPanel, w, h, centered, 0, 0));
                var tint = painted(locations.frequencyDisplayPanel, w, h, true, 0, 0);
                assertTrue(tint.getBlue() > tint.getGreen() && tint.getBlue() > tint.getRed());
            }
            checkOutput(tone(w, h, centered, 0, 0), filter, (double) amplitude / (w*h));
        });
    }

    private static ParameterEditor maximum(ImageDisplayPanel display) {
        var key = (Container) display.getComponent(1);
        return Arrays.stream(key.getComponents()).filter(ParameterEditor.class::isInstance)
                .map(ParameterEditor.class::cast)
                .filter(editor -> "Grayscale maximum".equals(editor.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow();
    }

    @Test void outputChangesAndResizingPreserveAnEditedFrequencyRange() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 512, h = 64;
            var z = tone(w, h, false, -1, 0);
            var input = FunctionFactory.createFunction2D(z[0], z[1], false, "Tone", w, h);
            var demo = new FilteringDemo2D(input);
            var max = maximum(demo.frequencyPanel);
            max.setNumber(2);
            demo.imagButton.doClick(0);
            for (int width : new int[]{613, 1180, 613}) {
                demo.setSize(width, width == 613 ? 485 : 690);
                layout(demo);
                assertEquals(2., max.getValue());
                var tone = painted(demo.frequencyPanel, w, h, false, -1, 0);
                assertEquals(127.5, tone.getBlue(), 1);
                assertEquals(127.5, tone.getRed(), 1);
            }
            // A new filter really has a different gain and gets a new range.
            parameter(demo, 0).setNumber(3);
            assertEquals(3., max.getValue());
            assertEquals(85, painted(demo.frequencyPanel, w, h, false, -1, 0).getBlue(), 1);
        });
    }

    @Test void switchingWithAnUnfinishedExponentRestoresTheLastCommittedWidth() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 64;
            var z = tone(w, 1, true, 5, 0);
            var model = new FilteringModel1D(FunctionFactory.createFunction1D(z[0], z[1], true, "Tone"));
            var demo = model.createView();
            var width = parameter(demo, 2);
            width.setNumber(3.5);
            width.setText("6");
            width.setText("6e");
            demo.hpFilterButton.doClick(0);
            assertEquals(3.5, demo.filterTerm.getWidth());
            checkOutput(z, demo, 1);
            checkOutput(z, model.createView(), 1);
        });
    }

    private static ParameterEditor parameter(FilteringDemo demo, int i) {
        return (ParameterEditor) demo.filterParamPanel.getComponent(2*i + 1);
    }

    private static FilteringDemo open(FilteringModel model) {
        return model instanceof FilteringModel2D plane ? plane.createView() : ((FilteringModel1D) model).createView();
    }

    @ParameterizedTest @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void complementaryFiltersKeepEditsAndReopenWithTheSameGain(boolean twoD, boolean gaussian) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 64, h = twoD ? 8 : 1;
            var z = tone(w, h, true, 5, 0);
            FilteringModel model = twoD
                    ? new FilteringModel2D(FunctionFactory.createFunction2D(z[0], z[1], true, "Tone", w, h))
                    : new FilteringModel1D(FunctionFactory.createFunction1D(z[0], z[1], true, "Tone"));
            var demo = open(model);
            if (gaussian) demo.gaussianFilterButton.doClick(0);
            for (boolean band : new boolean[]{false, true}) {
                var pass = band ? demo.bpFilterButton : demo.lpFilterButton;
                var reject = band ? demo.brFilterButton : demo.hpFilterButton;
                pass.doClick(0);
                if (band) assertEquals(32., demo.filterTerm.getWidth(), "A different width definition starts fresh");
                var values = band ? new double[]{.75, .25, 4.5, 1.5, 4} : new double[]{.75, .25, 3.5, 4};
                int count = gaussian ? values.length : values.length - 1;
                for (int i = 0; i < count; i++) if (i != 2) parameter(demo, i).setNumber(values[i]);
                // A valid live edit may not have lost keyboard focus yet.
                var width = parameter(demo, 2);
                var editor = (JSpinner.NumberEditor) width.getEditor();
                width.setText(editor.getFormat().format(values[2]));
                pass.doClick(0);
                (gaussian ? demo.gaussianFilterButton : demo.idealFilterButton).doClick(0);
                assertEquals(values[2], demo.filterTerm.getWidth());
                double ratio = (5 - .25) / 3.5;
                double gain = gaussian ? .75 * Math.exp(-Math.PI * Math.pow(ratio, 4)) : 0;
                if (band) gain = gaussian ? .75 * (Math.exp(-Math.PI*Math.pow(.25/1.5, 4))
                        + Math.exp(-Math.PI*Math.pow(9.25/1.5, 4))) : .75;
                checkOutput(z, demo, gain);
                reject.doClick(0);
                checkOutput(z, demo, .75 - gain);
                var copy = open((FilteringModel) model.clone());
                for (int i = 0; i < count; i++) {
                    assertEquals(values[i], ((Number)parameter(copy, i).getValue()).doubleValue());
                }
                checkOutput(z, copy, .75 - gain);
                pass.doClick(0);
                checkOutput(z, demo, gain);
                checkOutput(z, open(model), gain);
            }
        });
    }

    private static void checkOutput(double[][] z, FilteringDemo demo, double gain) {
        var real = demo.reconstructed.getReal();
        var imaginary = demo.reconstructed.getImaginary();
        for (int i = 0; i < real.length; i++) {
            assertEquals(gain*z[0][i], real[i], 1e-10);
            assertEquals(gain*z[1][i], imaginary[i], 1e-10);
        }
    }
}
