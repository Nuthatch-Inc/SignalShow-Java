package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Random;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;

class PoissonNoiseWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=prior; }
    @TempDir Path dir;

    private static PoissonNoiseFunctionTerm1D poisson(double mean) {
        var term=(PoissonNoiseFunctionTerm1D)new PoissonNoiseFunctionTerm1D().getDefaultInstance();
        term.setSeed(7329);
        term.setCenter(mean);
        return term;
    }

    @ParameterizedTest @ValueSource(doubles={0,.0004,.5,1,4,50,500,700})
    void ordinaryProjectsKeepTheirSeededCounts(double mean) {
        // The earlier inversion was well conditioned for these examples.
        var rand=new Random(7329);
        double[] actual=poisson(mean).create(4096);
        for(double count:actual) {
            double target=rand.nextDouble()*Math.exp(mean), sum=1, weight=1;
            int k=0;
            while(sum<=target && k<1500) {
                weight=weight*mean/++k;
                sum+=weight;
            }
            assertEquals(k,count);
        }
    }

    @ParameterizedTest @ValueSource(doubles={.125,4,709,710,1000,100000})
    void countsHaveTheRequestedMeanVarianceAndSupport(double mean) {
        double[] values=poisson(mean).create(131072);
        double average=Arrays.stream(values).average().orElseThrow();
        double variance=0;
        for(double x:values) {
            assertTrue(x>=0 && x==Math.floor(x));
            variance+=(x-average)*(x-average);
        }
        assertEquals(mean,average,5*Math.sqrt(mean/values.length));
        assertEquals(mean,variance/values.length,5*Math.sqrt((mean+2*mean*mean)/values.length));
        assertArrayEquals(Arrays.copyOf(values,128),poisson(mean).create(128));
    }

    @Test void pictureAndCurveUseTheSameCountsAfterEditingAndReopening() throws Exception {
        var picture=(PoissonNoiseFunctionTerm2D)new PoissonNoiseFunctionTerm2D().getDefaultInstance();
        picture.getFunctionTerm1D().setSeed(7329);
        var curve=poisson(4);
        SwingUtilities.invokeAndWait(()->{
            var one=editor(curve);
            var two=new EditNoiseFunctionTerm2DPanel(new GUIEventBroadcaster(),GUIEvent.Descriptor.MODIFIED);
            two.setIndices(64,32,true);
            two.setFunctionTerm(picture);
            for(var panel:new EditAnalyticFunctionTermPanel[]{one,two}) {
                var rate=find(panel,ParameterEditor.class);
                assertTrue(rate.getAccessibleContext().getAccessibleName().startsWith("λ"));
                rate.setText("0.0004");
                assertTrue((panel==one?curve.getEquation(null):picture.getEquation(null)).contains("0"+java.text.DecimalFormatSymbols.getInstance().getDecimalSeparator()+"0004"));
                rate.setText("1000");
                rate.setText("-2");
                assertEquals(1000,panel==one?curve.getCenter():picture.getCenter());
                rate.setText("100000");
                assertEquals(100000,panel==one?curve.getCenter():picture.getCenter());
            }
        });
        var part=new FunctionPart2D(new java.util.ArrayList<>(java.util.List.of((FunctionTerm2D)picture)),CombineTermsRule.getDefaultRule());
        var zero=new FunctionPart2D(new java.util.ArrayList<>(java.util.List.of((FunctionTerm2D)new ZeroFunctionTerm2D().getDefaultInstance())),CombineTermsRule.getDefaultRule());
        var image=new RealImagFunction2D(part,zero,"noise",64,32,true);
        var signal=FunctionFactory.createFunction1D(curve,2048,true,"noise");
        var expected=curve.create(2048);
        for(Function f:new Function[]{signal,image}) {
            assertArrayEquals(expected,f.getReal());
            var file=dir.resolve("noise.ssproj").toFile();
            ProjectIO.output(file,f).save();
            assertArrayEquals(expected,ProjectIO.open(file).getFirst().getFunction().getReal());
            var original=Files.readAllBytes(file.toPath());
            if(f==signal) curve.setCenter(-1);
            else picture.setCenter(100001);
            assertThrows(IOException.class,()->ProjectIO.output(file,f).save());
            assertArrayEquals(original,Files.readAllBytes(file.toPath()));
        }
    }

    @ParameterizedTest @ValueSource(doubles={-1,100001,Double.NaN,Double.POSITIVE_INFINITY})
    void rejectInvalidMeansBeforeBuildingTheTable(double mean) {
        assertThrows(IllegalArgumentException.class,()->poisson(mean).create(16));
    }

    private static <T> T find(Container parent,Class<T> type) {
        for(Component child:parent.getComponents()) {
            if(type.isInstance(child)) return type.cast(child);
            if(child instanceof Container inner) {
                T result=find(inner,type);
                if(result!=null) return result;
            }
        }
        return null;
    }
    static EditAnalyticFunctionTerm1DPanel editor(NoiseFunctionTerm1D term) {
        var panel=new EditAnalyticFunctionTerm1DPanel(new GUIEventBroadcaster(),GUIEvent.Descriptor.MODIFIED);
        panel.setIndices(Indices.indices1D(128,true));
        panel.setFunctionTerm(term);
        return panel;
    }
    static void paint(JComponent plot) {
        var size=plot.getPreferredSize();
        plot.setSize(size);
        var image=new BufferedImage(size.width,size.height,BufferedImage.TYPE_INT_ARGB);
        var g=image.createGraphics();
        try { plot.paint(g); } finally { g.dispose(); }
    }

    @ParameterizedTest @ValueSource(doubles={0,.0004,4,709,100000})
    void drawEveryBinIncludingAnAllZeroHistogram(double mean) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var term=poisson(mean);
            var histogram=find(editor(term),HistogramInteractivePlot.class);
            assertNotNull(histogram);
            paint(histogram);
        });
    }
}
