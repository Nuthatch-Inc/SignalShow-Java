package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;
import signals.operation.FourierTransformOp;

class ImpulseEditingWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = prior; }

    private static ParameterEditor field(Container panel, String name) {
        for (Component c : panel.getComponents()) {
            if (c instanceof ParameterEditor p && p.getAccessibleContext().getAccessibleName().startsWith(name)) return p;
            if (c instanceof Container child) {
                var result = field(child, name);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static EditAnalyticFunctionTerm1DPanel editor(AnalyticFunctionTerm1D term, int n) {
        var panel = new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
        panel.setIndices(Indices.indices1D(n, true));
        panel.setFunctionTerm(term);
        panel.setDefaultWidth(true);
        return panel;
    }

    @ParameterizedTest @ValueSource(ints={32, 128, 256, 512})
    void newPairsAndDragsLandOnTheGrid(int n) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int offset = switch (n) { case 32 -> 3; case 128 -> 6; case 256 -> 8; default -> 11; };
            for (boolean odd : new boolean[]{false,true}) {
                var type = odd ? new DeltaPairOddFunctionTerm1D() : new DeltaPairEvenFunctionTerm1D();
                var term = (AnalyticFunctionTerm1D)type.getDefaultInstance();
                var panel = editor(term,n);
                checkPair(term.create(n,true),0,offset,odd);
                panel.setCenter(3.17);
                panel.setWidth(4.175);
                checkPair(term.create(n,true),3,4,odd);
                // A deliberate half-sample center and odd full separation still give two hits.
                field(panel,"x₀").setText("1.5");
                field(panel,"Separation").setText("5");
                checkPair(term.create(n,true),1.5,2.5,odd);
                panel.setCenter(-3.2);
                checkPair(term.create(n,true),-3.5,2.5,odd);
                panel.setWidth(4.27);
                checkPair(term.create(n,true),-3.5,4.5,odd);
            }
        });
    }

    private static void checkPair(double[] actual, double center, double radius, boolean odd) {
        double[] expected = new double[actual.length];
        expected[(int)(actual.length/2 + center-radius)] = 1;
        expected[(int)(actual.length/2 + center+radius)] = odd ? -1 : 1;
        assertArrayEquals(expected,actual);
    }

    @Test void dragDeltaToASampleButKeepTheExactTypedCoordinate() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var delta = (DeltaFunctionTerm1D)new DeltaFunctionTerm1D().getDefaultInstance();
            var panel = editor(delta,32);
            panel.setCenter(-3.25);
            assertEquals(1,delta.create(32,true)[13]);
            assertEquals("δ[x + 3]",delta.getEquation(new String[]{"x"}));
            field(panel,"x₀").setText("-3.25");
            assertArrayEquals(new double[32],delta.create(32,true));
            assertEquals("δ[x + 3.25]",delta.getEquation(new String[]{"x"}));
            assertArrayEquals(new double[]{0,1,0},delta.create(new double[]{-4,-3.25,-3}));
        });
    }

    private static CombFunctionTerm1D comb(double c, double b) {
        return new CombFunctionTerm1D(new ParameterBlock().add(-2.).add(c).add(b));
    }

    @Test void combSamplesAndEquationUseTheSameRoundedCoordinates() {
        var term = comb(-1.5,3.5);
        assertArrayEquals(new double[]{-2,0,-2,-2,0,0},term.create(new double[]{3,2,-1,-5,.25,0}));
        assertEquals("-2 × (1/4)COMB[(x + 1) / 4]",term.getEquation(new String[]{"x"}));
        assertEquals(term.getEquation(new String[]{"x"}),comb(-1.5,-4.49).getEquation(new String[]{"x"}));
        assertArrayEquals(new double[3],comb(0,.25).create(new double[]{-1,0,1}));
        assertEquals("0",comb(0,.25).getEquation(new String[]{"r"}));
        assertArrayEquals(new double[]{0,-2,0},comb(3,3).create(new double[]{-1e-18,0,1e-18}));
    }

    @Test void distantCombsUseTheRemainderOfEachCoordinate() {
        long center = (1L << 53) - 4;
        for (long c : new long[]{center, -center}) {
            var actual = comb(c,3).create(256,true);
            for (int i=0; i<256; i++)
                assertEquals((i - 128 - c) % 3 == 0 ? -2 : 0,actual[i]);
        }
    }

    @Test void aSavedCombRetainsTheEnteredValuesAndItsPredictedSpectrum(@TempDir Path dir) throws Exception {
        Core.getFunctionCreationOptions().setZeroCentered1D(true);
        var input = FunctionFactory.createFunction1D(comb(-1.5,3.5),32,false,"periodic");
        var op = new FourierTransformOp(null);
        var operations = new ArrayList<Operation>(List.of(op));
        var calc = new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(),CombineOpsRule.FUNCTION},operations),
                new ArrayList<>(List.of(input)),operations);
        var file = dir.resolve("impulses.ssproj").toFile();
        ProjectIO.output(file,calc).save();
        var doc = ProjectIO.open(file);
        var restored = (Function1D)doc.getFirst();
        assertFalse(restored.isZeroCentered());
        assertEquals("periodic", restored.getDescriptor());
        var term = (CombFunctionTerm1D)restored.getPartA().getTermsList().getFirst();
        assertEquals(-1.5, term.getCenter());
        assertEquals(3.5, term.getWidth());
        var fft = doc.getLast().getFunction();
        for (int k=0; k<32; k++) {
            assertEquals(k%4==3 ? -2 : 0, restored.getReal()[k]);
            double magnitude = k%8==0 ? -16/Math.sqrt(32) : 0;
            assertEquals(magnitude * Math.cos(2*Math.PI*k/32), fft.getReal()[k],1e-12);
            assertEquals(magnitude * Math.sin(2*Math.PI*k/32), fft.getImaginary()[k],1e-12);
        }
    }
}
