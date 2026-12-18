package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.Arrays;
import java.util.Random;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.gui.plot.Indices;

class BinomialNoiseWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=prior; }
    @TempDir Path dir;

    private BinomialNoiseFunctionTerm1D term(int trials,double mean) {
        var t=(BinomialNoiseFunctionTerm1D)new BinomialNoiseFunctionTerm1D().getDefaultInstance();
        t.setParameter(trials,1);
        t.setCenter(mean);
        t.setSeed(7329);
        return t;
    }

    @ParameterizedTest @CsvSource({"1,0","1,0.5","32,8","33,4","40,20","75,72.5","100,99.9","100,100"})
    void independentTrialExpansionPredictsEverySample(int trials,double mean) {
        // Convolve one Bernoulli distribution at a time, then invert its sum.
        double p=mean/trials;
        var mass=new double[trials+1];
        mass[0]=1;
        for(int j=1;j<=trials;j++) {
            for(int k=j;k>0;k--) mass[k]=(1-p)*mass[k]+p*mass[k-1];
            mass[0]*=1-p;
        }
        var random=new Random(7329);
        var values=term(trials,mean).create(4096);
        for(double x:values) {
            int expected=0;
            if(trials<=32) {
                for(int j=0;j<trials;j++) if(random.nextDouble()<p) expected++;
            } else {
                double u=random.nextDouble(), sum=mass[0];
                while (sum<=u && expected<trials) sum+=mass[++expected];
            }
            assertEquals(expected,x);
        }
    }

    @ParameterizedTest @CsvSource({"1000,0.05","1000,999","100000,0","100000,1","100000,25000","100000,99999.75","100000,100000"})
    void nearEitherBoundaryAndAtALargeTrialCount(int n,double mean) {
        var t=term(n,mean);
        double[] values=t.create(65536);
        double variance=mean*(1-mean/n);
        double average=Arrays.stream(values).average().orElseThrow();
        assertEquals(mean,average,6*Math.sqrt(variance/values.length));
        double sampleVariance=0;
        for(double x:values) {
            assertTrue(x>=0 && x<=n && x==Math.floor(x));
            sampleVariance+=(x-average)*(x-average);
        }
        assertEquals(variance,sampleVariance/values.length,6*Math.sqrt((variance+2*variance*variance)/values.length));
        assertArrayEquals(Arrays.copyOf(values,128),t.create(128));
    }

    private static ParameterEditor field(Container panel,String name) {
        for(Component child:panel.getComponents()) {
            if(child instanceof ParameterEditor p && p.getAccessibleContext().getAccessibleName().startsWith(name)) return p;
            if(child instanceof Container inner) {
                var result=field(inner,name);
                if(result!=null) return result;
            }
        }
        return null;
    }

    @Test void trialCountChangesOnceWithoutClippingTheMeanOnTheFirstDigit() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var term=term(100,50);
            var events=new GUIEventBroadcaster();
            var editor=new EditAnalyticFunctionTerm1DPanel(events,GUIEvent.Descriptor.MODIFIED);
            editor.setIndices(Indices.indices1D(128,true));
            editor.setFunctionTerm(term);
            int[] count={0};
            GUIEventListener listener=e->{
                assertTrue(term.hasValidParameters(),"observer saw an invalid intermediate model");
                count[0]++;
            };
            events.addGUIEventListener(listener);
            var mean=field(editor,"Mean");
            var trials=field(editor,"Trials");
            try {
                for(String text:new String[]{"2","25","250"}) {
                    trials.setText(text);
                    assertEquals(50,term.getCenter());
                    assertEquals(100,term.getN());
                }
                assertEquals(0,count[0]);
                assertDoesNotThrow(trials::commitEdit);
                assertEquals(1,count[0]);
                assertEquals(250,term.getN());
                assertEquals(50,term.getCenter());
                assertEquals(.2,term.getP());
                assertEquals(250.,((SpinnerNumberModel)mean.getModel()).getMaximum());
                trials.setText("20");
                assertDoesNotThrow(trials::commitEdit);
                assertEquals(2,count[0]);
                assertEquals(20.,mean.getValue());
                assertEquals(1,term.getP());
                assertNull(mean.getNextValue());
                assertArrayEquals(new double[]{20,20},term.create(2));
                trials.setValue(trials.getNextValue());
                assertEquals(21,term.getN());
                assertEquals(20.,mean.getValue());
                assertEquals(20.1,mean.getNextValue());
                for(String text:new String[]{"0","1.5","100001","-1"}) {
                    trials.setText(text);
                    assertThrows(ParseException.class,trials::commitEdit);
                    assertEquals(21,term.getN());
                }
                mean.setText("22");
                assertThrows(ParseException.class,mean::commitEdit);
                assertEquals(20,term.getCenter());
                assertTrue(term.hasValidParameters());
            } finally { events.removeGUIEventListener(listener); }
        });
    }

    @ParameterizedTest @CsvSource({"8,false","100,false","100,true","1000,true"})
    void aDuplicateAndTwoProjectRoundTripsKeepTheSequence(int n,boolean legacy) throws Exception {
        var t=term(n,n*.25);
        if(legacy) t.useLegacySequence();
        double[] expected=t.create(128);
        if(legacy) {
            Random rand=new Random(7329);
            for(double sample:expected) {
                int count=0;
                for(int i=0;i<n;i++) if(rand.nextDouble()<=.25) count++;
                assertEquals(count,sample);
            }
        }
        Function source=FunctionFactory.createFunction1D(t,128,true,"counts");
        for(int pass=0;pass<2;pass++) {
            var file=dir.resolve("saved.ssproj").toFile();
            ProjectIO.output(file,source).save();
            source=(Function1D)ProjectIO.open(file).getFirst();
            assertArrayEquals(expected,source.getReal());
            source=source.clone();
            assertArrayEquals(expected,source.getReal());
        }
    }

    @ParameterizedTest @CsvSource({"0,0","8,-1","8,8.01","100001,2"})
    void impossibleCountsCannotReplaceAGoodFile(int n,double mean) throws Exception {
        var t=term(16,4);
        var f=FunctionFactory.createFunction1D(t,128,true,"counts");
        var file=dir.resolve("original.ssproj");
        ProjectIO.output(file.toFile(),f).save();
        byte[] bytes=Files.readAllBytes(file);
        t.setParameter(n,1);
        t.setCenter(mean);
        assertThrows(IllegalArgumentException.class,()->t.create(4));
        assertThrows(IOException.class,()->ProjectIO.output(file.toFile(),f).save());
        assertArrayEquals(bytes,Files.readAllBytes(file));
    }
}
