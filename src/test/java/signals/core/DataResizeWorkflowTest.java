package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.Arrays;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import signals.functionterm.DataFunctionTerm2D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.ReImFunction2DToolBar;
import signals.io.ComplexIO;
import signals.operation.FourierTransformOp;

class DataResizeWorkflowTest extends MathAuditSupport {
    private static DataFunctionTerm2D data(FunctionPart2D part) {
        return (DataFunctionTerm2D) part.getTermsList().getFirst();
    }

    private static <T> T control(Component c, String name, Class<T> type) {
        if (c instanceof JLabel label && type.isInstance(label.getLabelFor())
                && label.getText().trim().equals(name + ":")) return type.cast(label.getLabelFor());
        if (c instanceof Container parent) for (Component child : parent.getComponents()) {
            var found = control(child, name, type);
            if (found != null) return found;
        }
        return null;
    }

    private static void enter(Component panel, String name, int value) {
        var field = control(panel, name, ParameterEditor.class);
        assertNotNull(field, name);
        field.setText(Integer.toString(value));
        assertDoesNotThrow(field::commitEdit);
        assertEquals(value, ((Number) field.getValue()).doubleValue(), name);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void changingBothDataTermsKeepsAConstantAtDcAcrossReopen(boolean centered, @TempDir Path dir) throws Exception {
        double[] real = new double[32 * 16], imag = new double[real.length];
        Arrays.fill(real, 3);
        Arrays.fill(imag, 4);
        var text = dir.resolve("field.txt").toFile();
        ComplexIO.write(text, image(real, imag, 32, 16, centered));
        var signal = (Function2D) ComplexIO.read(text);
        var fft = unary(signal, new FourierTransformOp(new ParameterBlock()));
        assertEquals(5 * Math.sqrt(32 * 16), fft.getFunction().getMagnitude()[index(0, 0, 32, 16, centered)], 1e-10);
        var core = Core.get();
        var borders = core.borders;
        var generators = core.dataGeneratorCollections;
        try {
            core.borders = new Borders();
            core.dataGeneratorCollections = new DataGeneratorCollections();
            SwingUtilities.invokeAndWait(() -> {
                var bar = new ReImFunction2DToolBar(signal, false) {
                    Component panel;
                    @Override public void setContent(Component c, String tab) {
                        if (panel instanceof Deconstructable old) old.deconstruct();
                        panel = c;
                    }
                    @Override protected void refreshLibrary() {}
                };
                try {
                    bar.editPartA();
                    control(bar.panel, "Width", JComboBox.class).setSelectedItem(64);
                    control(bar.panel, "Height", JComboBox.class).setSelectedItem(32);
                    for (int channel = 0; channel < 2; channel++) {
                        if (channel == 1) bar.editPartB();
                        enter(bar.panel, "Width", 64);
                        enter(bar.panel, "Height", 32);
                        if (!centered) {
                            enter(bar.panel, "X-Center", 32);
                            enter(bar.panel, "Y-Center", 16);
                        }
                    }
                } finally {
                    bar.setContent(null, null);
                    bar.deconstruct();
                }
            });
        } finally {
            core.borders = borders;
            core.dataGeneratorCollections = generators;
        }
        assertConstant(signal, fft.getFunction(), centered);
        var project = dir.resolve("resized.ssproj").toFile();
        ProjectIO.output(project, fft).save();
        var graph = ProjectIO.open(project);
        var reopened = (Function2D) graph.getFirst().getFunction();
        assertArrayEquals(real, data(reopened.getPartA()).getOriginalData());
        assertArrayEquals(imag, data(reopened.getPartB()).getOriginalData());
        assertConstant(reopened, graph.getLast().getFunction(), centered);
        var exported = dir.resolve("fitted.txt").toFile();
        ComplexIO.write(exported, reopened);
        assertImage(ComplexIO.read(exported), reopened.getReal(), reopened.getImaginary(), 64, 32, centered);
    }

    private static void assertConstant(Function2D signal, Function fft, boolean centered) {
        assertEquals(64, signal.getDimensionX());
        assertEquals(32, signal.getDimensionY());
        assertEquals(centered, signal.isZeroCentered());
        double[] dc = new double[64 * 32];
        dc[index(0, 0, 64, 32, centered)] = Math.sqrt(dc.length);
        for (int k = 0; k < dc.length; k++) {
            assertEquals(3, signal.getReal()[k]);
            assertEquals(4, signal.getImaginary()[k]);
            assertEquals(3 * dc[k], fft.getReal()[k], 1e-10);
            assertEquals(4 * dc[k], fft.getImaginary()[k], 1e-10);
        }
    }

    // Bilinear interpolation reproduces this whole surface, including the xy term.
    private static double ramp(double x, double y) { return 2 + x / 8 - 7 * y / 8 + x * y / 64; }

    private static double at(int pixel, int size, int samples) {
        double x = ((2 * pixel + 1.0) * samples - size) / (2 * size);
        return Math.max(0, Math.min(samples - 1, x));
    }

    @ParameterizedTest @CsvSource({"1,1,8,8", "1,5,7,16", "5,1,16,7", "5,4,6,4", "7,3,14,5", "95,63,129,78",
            "8,5,1,19", "1,11,1,5", "12,1,6,1", "5,4,1,1", "6,8,7,9"})
    void fitAndCropPreserveVisibleEdgesAndOnlyPadOutside(int w, int h, int width, int height) {
        double[] source = new double[w * h];
        for (int k = 0; k < source.length; k++) source[k] = ramp(k % w, k / w);
        for (boolean centered : new boolean[]{true, false}) {
            var term = data(image(source, new double[source.length], w, h, centered).getPartA());
            term.setAmplitude(-1.5);
            for (int mode : new int[]{Constants.CROP_MODE, Constants.SCALE_AND_PAD_MODE}) {
                term.setMode(mode);
                for (int shift : new int[]{0, 1, -2}) {
                    int tw = Math.max(1, width - Math.abs(shift)), th = Math.max(1, height - Math.abs(shift));
                    term.setWidth(tw);
                    term.setHeight(th);
                    term.setCenterX((centered ? 0 : width / 2) + shift);
                    term.setCenterY((centered ? 0 : height / 2) - shift);
                    double[] expected = new double[width * height];
                    for (int k = 0; k < expected.length; k++) {
                        int col = k % width, row = k / width;
                        int u = col - width / 2 - shift + tw / 2;
                        int v = height - 1 - row - height / 2 + shift + th / 2;
                        if (u < 0 || u >= tw || v < 0 || v >= th) continue;
                        boolean crop = mode == Constants.CROP_MODE;
                        expected[k] = -1.5 * ramp(crop ? at(col, width, w) : at(u, tw, w),
                                crop ? at(row, height, h) : at(th - 1 - v, th, h));
                    }
                    assertArrayEquals(expected, term.create(width, height, centered), 1e-12,
                            "mode " + mode + " shift " + shift + " centered " + centered);
                }
            }
        }
    }

    @Test void preserveActualZerosAndAvoidOverflowOnOppositeSignedExtremes() {
        var term = data(image(new double[]{0, 1, 1, 0}, new double[4], 4, 1, true).getPartA());
        term.setWidth(8);
        assertArrayEquals(new double[]{0, .25, .75, 1, 1, .75, .25, 0}, term.create(8, 1, true));
        var extremes = data(image(new double[]{1e308, -1e308}, new double[2], 2, 1, true).getPartA());
        extremes.setWidth(1);
        assertEquals(0, extremes.create(1, 1, true)[0]);
    }
}
