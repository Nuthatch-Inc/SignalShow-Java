package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.ArrayUtilities;
import signals.operation.BooleanOperation;
import signals.operation.ParametricOperation;
import signals.operation.TranslateOp1D;
import signals.operation.TranslateOp2D;

class MathTranslationSamplesTest extends MathAuditSupport {
    // Scatter each source value directly to its new coordinates, using long
    // sums so the oracle handles any saved int without overflowing.
    private static double[] shifted(double[] input, int w, int h, int dx, int dy, boolean wrap) {
        double[] result = new double[input.length];
        for (int i = 0; i < input.length; i++) {
            long x = i % w + (long)dx, y = i / w - (long)dy;
            if (wrap || x >= 0 && x < w && y >= 0 && y < h)
                result[Math.floorMod(y, h) * w + Math.floorMod(x, w)] = input[i];
        }
        return result;
    }

    @ParameterizedTest
    @CsvSource({"1,1", "4,1", "95,1", "5,4", "4,5", "1,6", "95,64", "64,95"})
    void wholePeriodsLargeShiftsAndPartialOverlap(int w, int h) {
        double[] input = new double[w * h];
        for (int i = 0; i < input.length; i++) input[i] = i + .75;
        input[0] = -0.;
        var original = input.clone();
        for (int x : new int[]{0, 1, -1, w - 1, w, -w, w + 1, -99999, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            if (h == 1) {
                assertArrayEquals(shifted(input,w,h,x,0,true), ArrayUtilities.translate1D(input,x));
                assertArrayEquals(shifted(input,w,h,x,0,false), ArrayUtilities.translate1DLinear(input,x));
            }
            for (int y : new int[]{0, 1, -1, h - 1, h, -h, -h - 1, 100000, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
                assertArrayEquals(shifted(input,w,h,x,y,true), ArrayUtilities.translate2D(input,w,h,x,y));
                assertArrayEquals(shifted(input,w,h,x,y,false), ArrayUtilities.translate2DLinear(input,w,h,x,y));
            }
        }
        assertArrayEquals(original, input);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void resultLabelsDescribeTheRequestedShiftAndExistingSamplesKeepTheirLabels(boolean image,
            @TempDir Path folder) throws Exception {
        double[] r = new double[12], i = new double[12];
        for (int k = 0; k < r.length; k++) { r[k] = k + 1; i[k] = k - 3; }
        String old = "translate(grid)";
        Function snapshot = image ? FunctionFactory.createFunction2D(r, i, true, old, 4, 3)
                : FunctionFactory.createFunction1D(r, i, true, old);
        var file = folder.resolve("samples.ssproj").toFile();
        ProjectIO.output(file, snapshot).save();
        var source = ProjectIO.open(file).getLast().getFunction();
        assertEquals(old, source.getLongDescriptor());
        var op = image ? (UnaryOperation)new TranslateOp2D().getDefaultInstance()
                : (UnaryOperation)new TranslateOp1D().getDefaultInstance();
        assertEquals("Translate [0 samples, zero fill](translate(grid))", op.create(source).getCompactDescriptor());
        var params = (ParametricOperation)op;
        ((BooleanOperation)op).setSelected(true);
        if (image) {
            params.setValue(1, -2);
            assertEquals("Translate [2 samples down, wrap around](translate(grid))", op.create(source).getCompactDescriptor());
        }
        params.setValue(0, 15);
        String amount = image ? "15 samples right, 2 samples down" : "15 samples right";
        assertEquals("Translate [" + amount + ", wrap around](translate(grid))", op.create(source).getLongDescriptor());
        assertEquals(old, source.getCompactDescriptor());
        assertArrayEquals(r, source.getReal());
        assertArrayEquals(i, source.getImaginary());
    }

    @Test void bundledHelpExplainsTheTwoFillModesAndShiftDirections() throws Exception {
        var kit = new HTMLEditorKit();
        var doc = kit.createDefaultDocument();
        String path = new TranslateOp1D().getTypeModel().getDocPath();
        assertEquals(path, new TranslateOp2D().getTypeModel().getDocPath());
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
            kit.read(reader, doc, 0);
        }
        String help = doc.getText(0, doc.getLength());
        for (String clue : new String[]{"whole number", "Positive X", "positive Y", "zeros",
                                      "wrap around", "0, 1, 2, 3", "4, 1, 2, 3"})
            assertTrue(help.contains(clue), help);
    }
}
