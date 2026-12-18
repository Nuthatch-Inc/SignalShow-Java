package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.*;

class PlotPrecisionWorkflowTest extends MathAuditSupport {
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

    @ParameterizedTest @ValueSource(doubles={.001,-.001,.000001,-1e-9,1e-100})
    void autofitGivesASmallSignalTheSameScreenHeightAsAUnitSignal(double amplitude) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var line = new PlotGraphic(new Dimension(800,450));
            double[] x = {0,1,2};
            line.add(x,new double[]{0,amplitude,0},"small");
            line.autofit();
            var math = new PlottingMath(300,300,10);
            math.setWindow(new double[]{0,2},line.getYExtrema());
            assertTrue(Math.abs(math.mathToPlotY(amplitude)-math.mathToPlotY(0))>235);
            math.createTicksY(false);
            assertTrue(math.getTicksYLabels().size()>1);
            for (String tick:math.getTicksYLabels()) assertTrue(tick.length()<15, tick);
            assertEquals(amplitude,math.plotToMathY(math.mathToPlotY(amplitude)), Math.abs(amplitude)*1e-14);
            line.lockScale(x, new double[]{0,amplitude,0});
            var y = line.getYExtrema();
            assertTrue(y[1]-y[0]<2*Math.abs(amplitude));
        });
    }

    @Test void zeroAndFlatWindowsStillHaveFiniteScales() {
        for (double value:new double[]{0, 3, -5, 1e-309, .0001, Double.MIN_VALUE}) {
            var math = new PlottingMath(300,300,10);
            math.setWindow(new double[]{-5,5},PlottingMath.contrastAdjustExtrema(new double[]{value,value},1));
            assertTrue(Double.isFinite(math.mathToPlotY(value)));
            math.createTicksY(false);
            assertTrue(math.getTicksYLabels().size()<25);
        }
    }

    @Test void draggingUpdatesTheSpinnerAndItsNextStepWithoutDisplayRounding() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = (GaussianFunctionTerm1D)new GaussianFunctionTerm1D().getDefaultInstance();
            var panel = editor(term,128);
            var amp = field(panel,"A₀");
            panel.setAmplitude(.0004);
            assertEquals(.0004,term.getAmplitude());
            assertEquals(.0004,amp.getValue());
            assertEquals(.1004,amp.getNextValue());
            amp.setText("0.5");
            panel.setAmplitude(.0004);
            assertEquals(.0004,term.getAmplitude());
            panel.setWidth(4./3);
            panel.setCenter(-2./3);
            assertEquals(4./3,term.getWidth());
            assertEquals(-2./3,term.getCenter());
            double peak = .0004*Math.exp(-Math.PI/4);
            assertEquals(peak,term.create(128,true)[64],1e-18);
            panel.setAmplitude(Double.NaN);
            panel.setAmplitude(100001);
            assertEquals(.0004,term.getAmplitude());
            assertEquals(.0004,amp.getValue());
        });
    }

    @ParameterizedTest @ValueSource(ints={0,1,2,5})
    void gaussianLessonAndEquation(int exponent) throws Exception {
        var term = (GaussianFunctionTerm1D)new GaussianFunctionTerm1D().getDefaultInstance();
        term.setAmplitude(.001);
        term.setWidth(16);
        term.setParameter(exponent,3);
        var samples = term.create(128,true);
        assertEquals(.001*Math.exp(exponent==0 ? -Math.PI : 0), samples[64]);
        assertEquals(.001*Math.exp(-Math.PI),samples[48]);
        assertEquals(samples[48],samples[80]);
        double v = switch (exponent) {case 0 -> 1; case 1 -> .5; case 2 -> .25; default -> 1./32;};
        assertEquals(.001*Math.exp(-Math.PI*v),samples[56]);
        assertEquals(samples[56],samples[72]);
        assertEquals("0.001 × GAUS[x/16"+(exponent==2 ? "" : "; "+exponent)+"]",
                term.getEquation(new String[]{"x"}));
    }

    @Test void changingAnApertureKeepsFractionalCoordinatesAndHeight() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = (RectApertureFunctionTerm2D)new RectApertureFunctionTerm2D().getDefaultInstance();
            var panel = new EditAnalyticFunctionTermPanel2D(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(32,32,true);
            panel.setFunctionTerm(term);
            panel.setAmplitude(.0004);
            panel.setCenterX(1./3);
            panel.setCenterY(-2./3);
            panel.setWidth(4./3);
            panel.setHeight(5./3);
            assertEquals(.0004,term.getAmplitude());
            assertEquals(1./3,term.getCenterX());
            assertEquals(-2./3,term.getCenterY());
            assertEquals(4./3,term.getWidth());
            assertEquals(5./3,term.getHeight());
        });
    }
}
