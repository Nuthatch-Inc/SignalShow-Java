package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.FourierTransformOp;
import signals.operation.RotateOp2D;
import signals.operation.Transforms;

/** Match the plot and the saved text to observed bin positions and amplitudes. */
class TransformLabelTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"32,1,true", "32,1,false", "31,1,true", "31,1,false",
            "16,8,true", "16,8,false", "7,5,true", "7,5,false"})
    void describeDirectionAndActualSampleCount(int w, int h, boolean centered) {
        int n = w * h, fx = w / 4, fy = h == 1 ? 0 : -1;
        double[] r = new double[n], i = new double[n];
        for (int k = 0; k < n; k++) {
            double angle = 2 * Math.PI * ((double)fx * x(k % w, w, centered) / w
                    + (double)fy * y(k / w, h, centered) / h);
            r[k] = Math.cos(angle);
            i[k] = Math.sin(angle);
        }
        Function input = h == 1 ? FunctionFactory.createFunction1D(r, i, centered, "tone")
                : FunctionFactory.createFunction2D(r, i, centered, "tone", w, h);
        var op = new FourierTransformOp(new ParameterBlock());
        int[] norms = {Transforms.NORMALIZE_ROOT_N, Transforms.NORMALIZE_NONE, Transforms.NORMALIZE_N};
        String[] text = {"Divide by √" + n, "No Normalization", "Divide by " + n};
        double[] heights = {Math.sqrt(n), n, 1};
        for (boolean inverse : new boolean[]{false, true}) {
            op.setInverse(inverse);
            int peak = index(inverse ? -fx : fx, inverse ? -fy : fy, w, h, centered);
            for (int j = 0; j < norms.length; j++) {
                op.setNormalization(norms[j]);
                var result = op.create(input);
                for (int k = 0; k < n; k++) {
                    assertEquals(k == peak ? heights[j] : 0, result.getReal()[k], 1e-10);
                    assertEquals(0, result.getImaginary()[k], 1e-10);
                }
                String label = (inverse ? "Inverse FFT" : "FFT") + " [" + text[j] + "](tone)";
                assertEquals(label, result.getCompactDescriptor());
                assertEquals(label, result.getLongDescriptor());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"0,Nearest Neighbor","1,Bilinear","2,Bicubic","3,Bicubic (sharper)"})
    void savedAndNestedOperationsRetainTheirOwnSettings(int mode, String name, @TempDir Path dir) throws Exception {
        var turn = new RotateOp2D(new ParameterBlock());
        turn.angle = -.0004;
        turn.setCounterclockwise(true);
        turn.setSamplePivot(true);
        turn.setInterpolation(mode);
        var source = image(new double[128], new double[128], 16, 8, true);
        var fft = new FourierTransformOp(new ParameterBlock());
        fft.setInverse(true);
        var file = dir.resolve("turn.ssproj").toFile();
        ProjectIO.output(file, unary(unary(source, turn), fft)).save();
        var restored = assertInstanceOf(OperatorSystem2D.class, ProjectIO.open(file).getLast());
        String expected = "Inverse FFT [Divide by √128](Rotate [-0.0004°, positive counterclockwise, Center sample, "
                + name + "](math fixture))";
        assertEquals(expected, restored.getFunction().getLongDescriptor());
        assertEquals("Rotate [90°, positive clockwise, Image midpoint, Bilinear](math fixture)",
                new RotateOp2D(new ParameterBlock()).create(source).getLongDescriptor());
    }

    @Test void previousSavedSampleNameIsPreserved(@TempDir Path dir) throws Exception {
        var file = dir.resolve("sample.ssproj").toFile();
        String label = "FFT{ older input }";
        var original = FunctionFactory.createFunction1D(new double[]{0,2,3,4}, new double[4], true, label);
        ProjectIO.output(file, original).save();
        var copy = ProjectIO.open(file).getLast().getFunction();
        assertEquals(label, copy.getLongDescriptor());
        assertArrayEquals(original.getReal(), copy.getReal());
    }

    @Test void packagedFftHelpUsesTheSameNormalizationAndBinExamples() throws Exception {
        var kit = new HTMLEditorKit();
        var doc = kit.createDefaultDocument();
        String path = new FourierTransformOp(new ParameterBlock()).getTypeModel().getDocPath();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
            kit.read(reader, doc, 0);
        }
        String text = doc.getText(0, doc.getLength()).replaceAll("\\s+", " ");
        for (String phrase : new String[]{"bin 8", "√32", "Divide by N", "No Normalization",
                "16 by 8", "128", "negative", "positive", "FFT of Result"})
            assertTrue(text.contains(phrase), text);
    }
}
