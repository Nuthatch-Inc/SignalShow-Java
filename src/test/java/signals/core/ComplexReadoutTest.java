package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.text.html.HTMLEditorKit;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.*;

/** Compare the component-wise operations with polar quantities on the same data. */
class ComplexReadoutTest extends MathAuditSupport {
    private static final double[] R = {-3, 3, -3, 3, -1, 0, 0, 0};
    private static final double[] I = {4, -4, -4, 4, 0, 1, -1, 0};

    private static Function source(boolean image, boolean centered) {
        return image ? FunctionFactory.createFunction2D(R.clone(), I.clone(), centered, "z", 4, 2)
                : FunctionFactory.createFunction1D(R.clone(), I.clone(), centered, "z");
    }

    private static UnaryOperation find(boolean image, String name) throws Exception {
        var catalog = new DataGeneratorCollections();
        var list = image ? catalog.getUnary2DList() : catalog.getUnary1DList();
        var match = list.stream().filter(c -> name.equals(StringProcess.classNameConvert(c.getName()))).toList();
        assertEquals(1, match.size(), name);
        var op = (UnaryOperation)match.getFirst().getConstructor().newInstance().getDefaultInstance();
        assertEquals(name, op.getTypeModel().getName(), "expression and chooser must agree");
        assertTrue(op.getOpIcon().getIconWidth() > 0, name);
        return op;
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void extractionKeepsSignedCoefficientsAndSavesTheActiveChannel(boolean image, @TempDir Path dir) throws Exception {
        for (String name : List.of("Real", "Imaginary")) {
            var op = find(image, name);
            boolean real = name.equals("Real");
            String descriptor = real ? "Re{z}" : "Im{z}";
            var file = dir.resolve(name+".ssproj").toFile();
            for (boolean centered : new boolean[]{false,true}) {
                var input = source(image,centered);
                ArrayList<Operation> ops = new ArrayList<>(List.of(op));
                var rule = new CombineOpsRule(new int[]{op.getPriority(),CombineOpsRule.FUNCTION},ops);
                ArrayList<FunctionProducer> sources = new ArrayList<>(List.of(input));
                OperatorSystem system = image ? new OperatorSystem2D(rule,sources,ops) : new OperatorSystem1D(rule,sources,ops);
                ProjectIO.output(file,system).save();
                var copy = (OperatorSystem)ProjectIO.open(file).getLast();
                for (var s : List.of(system,system.clone(),copy)) {
                    var output = s.getFunction();
                    assertEquals(descriptor,output.getLongDescriptor());
                    assertEquals(centered,output.isZeroCentered());
                    assertArrayEquals(real ? R : I,output.getReal());
                    assertArrayEquals(new double[8],output.getImaginary());
                    if (image) assertImage(output,real ? R : I,new double[8],4,2,centered);
                    var original = s.getInputList().getFirst().getFunction();
                    assertArrayEquals(R,original.getReal());
                    assertArrayEquals(I,original.getImaginary());
                }
            }
        }
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void pointwiseLabelsAndHelpDistinguishBothChannels(boolean image) throws Exception {
        var input = source(image,true);
        double a = Math.atan(4.0/3);
        double[] zeros = new double[R.length];
        record Reading(String name, String label, String clue, double[] real, double[] imaginary) {}
        for (var row : List.of(
                new Reading("Absolute Value", "Absolute Value [per component](z)", "3 + 4i",
                        new double[]{3,3,3,3,1,0,0,0},new double[]{4,4,4,4,0,1,1,0}),
                new Reading("Magnitude","|z|","length",new double[]{5,5,5,5,1,1,1,0},zeros),
                new Reading("Squared Magnitude","|z|²","25",new double[]{25,25,25,25,1,1,1,0},zeros),
                new Reading("Signum","Signum [per component](z)","−1 + i",
                        new double[]{-1,1,-1,1,-1,0,0,0},new double[]{1,-1,-1,1,0,1,-1,0}),
                new Reading("Conjugate","(z)*","−3 − 4i",R,new double[]{-4,4,4,-4,0,-1,1,0}),
                new Reading("Phase","Phase [radians](z)","0.0000000001",
                        new double[]{Math.PI-a,-a,a-Math.PI,a,-Math.PI,Math.PI/2,-Math.PI/2,0},zeros),
                new Reading("Real","Re{z}","−3",R,zeros),
                new Reading("Imaginary","Im{z}","coefficient",I,zeros))) {
            var op = find(image,row.name());
            var result = op.create(input);
            assertEquals(row.label(),result.getLongDescriptor());
            assertArrayEquals(row.real(),result.getReal(),1e-14);
            assertArrayEquals(row.imaginary(),result.getImaginary(),1e-14);
            var kit = new HTMLEditorKit();
            var doc = kit.createDefaultDocument();
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(op.getTypeModel().getDocPath()),
                    StandardCharsets.UTF_8)) {
                kit.read(reader,doc,0);
            }
            String text = doc.getText(0,doc.getLength()).replaceAll("\\s+", " ");
            assertTrue(text.contains(row.clue()),text);
        }
        assertArrayEquals(R,input.getReal());
        assertArrayEquals(I,input.getImaginary());
    }
}
