package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.AutoCorrelateOp;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;
import signals.operation.TranslateOp2D;

class CircularProductWorkflowTest extends MathAuditSupport {
    private static Function signal(int h, boolean centered, String name, double[]... marks) {
        var real = new double[9 * h];
        var imag = real.clone();
        for (var point : marks) {
            real[(int)point[0]] = point[1];
            imag[(int)point[0]] = point[2];
        }
        return h == 1 ? FunctionFactory.createFunction1D(real, imag, centered, name)
                : FunctionFactory.createFunction2D(real, imag, centered, name, 9, h);
    }

    private static void check(Function result, int h, boolean centered, double[]... marks) {
        var expected = signal(h, centered, "expected", marks);
        assertEquals(centered, result.isZeroCentered());
        assertArrayEquals(expected.getReal(), result.getReal(), 1e-10);
        assertArrayEquals(expected.getImaginary(), result.getImaginary(), 1e-10);
    }

    // Hand-counted storage indices for A at (3,2), B at (2,1), A+B,
    // A-B, B-A and zero. The 1D examples use just their X positions.
    @ParameterizedTest
    @CsvSource({"7,true,16,24,0,23,39,31", "7,false,39,47,32,46,8,54",
                "1,true,7,6,0,5,3,4", "1,false,3,2,5,1,8,0"})
    void lessonChecksBothSignsConjugationAndAmplitude(int h, boolean centered, int a, int b,
            int sum, int difference, int opposite, int zero) {
        double[] point = {a, 2, 3}, reference = {b, 1, -2};
        var left = signal(h, centered, "A", point);
        var right = signal(h, centered, "B", reference);
        var convolve = new ConvolveOp(new ParameterBlock());
        var correlate = new CorrelateOp(new ParameterBlock());
        var auto = new AutoCorrelateOp(new ParameterBlock());
        check(convolve.create(left, right), h, centered, new double[]{sum, 8, -1});
        check(correlate.create(left, right), h, centered, new double[]{difference, -4, 7});
        check(correlate.create(right, left), h, centered, new double[]{opposite, -4, -7});
        var both = signal(h, centered, "both", point, reference);
        var result = auto.create(both);
        assertEquals("AutoCorrelate [circular, unnormalized](both)", result.getLongDescriptor());
        assertEquals("Convolve [circular, unnormalized](A, B)", convolve.create(left, right).getCompactDescriptor());
        assertEquals("Correlate [circular, unnormalized](A, reference=B)", correlate.create(left, right).getCompactDescriptor());
        check(result, h, centered, new double[]{zero, 18, 0}, new double[]{difference, -4, 7},
                new double[]{opposite, -4, -7});
    }

    private static OperatorSystem2D correlate(FunctionProducer a, FunctionProducer b) {
        var op = new CorrelateOp(new ParameterBlock());
        var operations = new ArrayList<Operation>(List.of(op));
        int f = CombineOpsRule.FUNCTION;
        return new OperatorSystem2D(new CombineOpsRule(new int[]{f, op.getPriority(), f}, operations),
                new ArrayList<>(List.of(a, b)), operations);
    }

    private static void peak(Function signal, int expected, double energy) {
        double[] real = signal.getReal(), imag = signal.getImaginary();
        int best = 0;
        for (int k = 1; k < real.length; k++) {
            if (Math.hypot(real[k], imag[k]) > Math.hypot(real[best], imag[best])) best = k;
        }
        assertEquals(expected, best);
        assertEquals(energy, real[best], 1e-9);
        assertEquals(0, imag[best], 1e-9);
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void shiftedOddImagePeaksAtItsDisplacementAfterReopenAndEdit(boolean centered, @TempDir Path folder)
            throws Exception {
        int w = 95, h = 63;
        double[] r = new double[w * h], j = new double[w * h];
        r[0] = 2; j[0] = 3;
        r[w - 1] = 1; j[w - 1] = -2;
        r[w * h - 1] = -1; j[w * h - 1] = 2;
        var source = FunctionFactory.createFunction2D(r, j, centered, "reference image", w, h);
        var translate = new TranslateOp2D(new ParameterBlock());
        translate.setShiftAmountX(17);
        translate.setShiftAmountY(-13);
        translate.setWrapAround(true);
        var moved = unary(source, translate);
        var graph = correlate(moved, source);
        var file = folder.resolve("displacement.ssproj").toFile();
        ProjectIO.output(file, graph).save();
        var opened = (OperatorSystem2D)ProjectIO.open(file).getLast();
        var target = (OperatorSystem2D)opened.getInputList().getFirst();
        var original = opened.getInputList().getLast();
        assertSame(original, target.getInputList().getFirst());
        var first = opened.getFunction();
        // The zero sample is column 47, row 31 or column 0, row 62.
        peak(first, centered ? 44*w+64 : 12*w+17, 23);
        assertEquals("Correlate [circular, unnormalized](Translate [17 samples right, 13 samples down, "
                + "wrap around](reference image), reference=reference image)", first.getCompactDescriptor());
        var op = (TranslateOp2D)target.getOpList().getFirst();
        op.setShiftAmountX(-4);
        op.setShiftAmountY(3);
        target.freeMemory();
        peak(opened.getFunction(), centered ? 28*w+43 : 59*w+91, 23);
        assertTrue(opened.getFunction().getLongDescriptor().contains("4 samples left, 3 samples up"));
        assertTrue(first.getLongDescriptor().contains("17 samples right, 13 samples down"));
        peak(first, centered ? 44*w+64 : 12*w+17, 23);
        assertArrayEquals(r, original.getFunction().getReal());
        assertArrayEquals(j, original.getFunction().getImaginary());
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void existingSampledResultsKeepTheirOwnEquations(boolean image, @TempDir Path folder) throws Exception {
        for (String name : List.of("Convolve{A, B}", "Aligned{Correlate{A, B}}", "Autocorrelation {A}")) {
            var sample = signal(image ? 7 : 1, true, name, new double[]{3, 8, -1});
            var file = folder.resolve("snapshot-" + name.length() + ".ssproj").toFile();
            ProjectIO.output(file, sample).save();
            var copy = ProjectIO.open(file).getLast().getFunction();
            assertEquals(name, copy.getCompactDescriptor());
            assertArrayEquals(sample.getReal(), copy.getReal());
            assertArrayEquals(sample.getImaginary(), copy.getImaginary());
        }
    }

    @Test void visibleHelpUsesDiscreteCircularSumsAndTheSameLagSignOnBothAxes() throws Exception {
        for (var op : List.of(new ConvolveOp(), new CorrelateOp(), new AutoCorrelateOp())) {
            var kit = new HTMLEditorKit();
            var doc = kit.createDefaultDocument();
            String path = op.getTypeModel().getDocPath();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
                kit.read(reader, doc, 0);
            }
            String help = doc.getText(0, doc.getLength()).replaceAll("\\s+", " ");
            assertTrue(help.toLowerCase(java.util.Locale.ROOT).contains("circular"), help);
            assertTrue(help.contains("9 by 7"), help);
            if (op instanceof ConvolveOp) {
                assertTrue(help.contains("B[x − u]") && help.contains("B[x − u, y − v]"), help);
                assertTrue(help.contains("8 − i at (−4, 3)"), help);
            } else {
                String reference = op instanceof CorrelateOp ? "B" : "A";
                assertTrue(help.contains("conj(" + reference + "[u − x])"), help);
                assertTrue(help.contains("conj(" + reference + "[u − x, v − y])"), help);
                assertTrue(help.contains("−4 + 7i"), help);
                if (op instanceof AutoCorrelateOp) assertTrue(help.contains("13 + 5 = 18"), help);
            }
            if (op instanceof BinaryOperation) assertTrue(help.contains("Align coordinates"), help);
        }
    }
}
