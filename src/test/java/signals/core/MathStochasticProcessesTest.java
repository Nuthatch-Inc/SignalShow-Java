package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import signals.functionterm.PoissonProcessFunctionTerm1D.Sampling;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.operation.SquaredMagnitudeOp;

class MathStochasticProcessesTest extends MathAuditSupport {
    @ParameterizedTest
    @ValueSource(doubles={.1,.5,1,2})
    void poissonProcessHasIndependentPoissonOccupancyAtOrdinaryRates(double rate) {
        PoissonProcessFunctionTerm1D term=process(-2,rate,17);
        // P(N([x,x+1))>0)=1-exp(-rate); disjoint unit bins are independent.
        double p=1-Math.exp(-rate);
        for(int seed:new int[]{17,91})for(boolean centered:new boolean[]{false,true}) {
            term.setSeed(seed);double[] samples=term.create(65536,centered);
            long occupied=0,adjacent=0;
            for(int k=0;k<samples.length;k++) {
                assertTrue(samples[k]==0||samples[k]==-2,"one amplitude per occupied sample");
                if(samples[k]!=0)occupied++;
                if(k>0&&samples[k]!=0&&samples[k-1]!=0)adjacent++;
            }
            assertEquals(p,occupied/(double)samples.length,.01,"occupied fraction at rate "+rate);
            assertEquals(p*p,adjacent/(double)(samples.length-1),.01,"adjacent-bin independence at rate "+rate);
            assertArrayEquals(samples,term.create(65536,centered),0,"seed reproducibility");
        }
    }

    @ParameterizedTest @ValueSource(ints={0,1,12345,100000})
    void sequenceRetainsJavaSamplesWhileCoordinatesSurviveCropsAndReordering(int seed) {
        var process = process(2, .7, seed);
        double[] sequence = process.create(95, true);
        var random = new Random(seed);
        for (double value : sequence) assertEquals(random.nextDouble() < -Math.expm1(-.7) ? 2 : 0, value);
        assertArrayEquals(sequence, process.create(95, false));

        for (var mode : List.of(Sampling.COORDINATE, Sampling.REAL, Sampling.IMAGINARY)) {
            process.setSampling(mode);
            double[] centered = process.create(95, true);
            double[] corner = process.create(48, false);
            assertArrayEquals(corner, Arrays.copyOfRange(centered,47,95));
            assertArrayEquals(centered, Arrays.copyOfRange(process.create(128,true),17,112));
            double[] scrambled = {47,0,-19,37,-19,-47,-1,1};
            double[] values = process.create(scrambled);
            for (int i=0; i<values.length; i++) assertEquals(centered[47+(int)scrambled[i]],values[i]);
            process.setSeed(seed+1);
            assertFalse(Arrays.equals(centered, process.create(95,true)));
            process.setSeed(seed);
        }
    }

    @ParameterizedTest @ValueSource(doubles={0,.1,.7,2,1000})
    void complexEventsShareOneOccupiedBinWithUniformPhase(double rate) {
        var term = process(-2,rate,12345);
        int n = 131072;
        term.setSampling(Sampling.COORDINATE);
        double[] occupied = term.create(n,true);
        term.setSampling(Sampling.REAL);
        double[] real = term.create(n,true);
        term.setSampling(Sampling.IMAGINARY);
        double[] imaginary = term.create(n,true);
        double cosine=0, sine=0, square=0;
        int count=0, adjacent=0;
        for (int k=0; k<n; k++) {
            double magnitude=Math.hypot(real[k],imaginary[k]);
            if (occupied[k]==0) {
                assertEquals(0, magnitude);
            } else {
                assertEquals(-2, occupied[k]);
                assertEquals(2, magnitude, 1e-12);
                count++;
                if (k>0 && occupied[k-1]!=0) adjacent++;
                cosine+=real[k]/2;
                sine+=imaginary[k]/2;
                square+=real[k]*real[k]/4;
            }
        }
        double p=1-Math.exp(-rate);
        assertEquals(p, count/(double)n, .01);
        assertEquals(p*p, adjacent/(double)(n-1), .01);
        if (rate==0) assertEquals(0,count);
        else {
            assertEquals(0, cosine/count, .025);
            assertEquals(0, sine/count, .025);
            assertEquals(.5, square/count, .025);
        }
    }

    @ParameterizedTest
    @CsvSource({"128,64,true", "128,64,false", "64,128,true", "64,128,false"})
    void editedShotNoiseRatesPropagateThroughComplexImageAndIntensity(int w,int h,boolean centered) {
        PoissonProcessFunctionTerm1D xProcess=process(1.4,.1,17),yProcess=process(-.8,.5,29);
        ConstantFunctionTerm1D one=(ConstantFunctionTerm1D)new ConstantFunctionTerm1D().getDefaultInstance();
        RealImagFunction2D source=new RealImagFunction2D(
                part(new XYFunctionTerm2D(new ParameterBlock().addSource(xProcess).addSource(one))),
                part(new XYFunctionTerm2D(new ParameterBlock().addSource(one).addSource(yProcess))),"shot noise",w,h,centered);
        OperatorSystem2D intensity=unary(source,new SquaredMagnitudeOp(new ParameterBlock()));
        for(double rate:new double[]{.1,.5,2}) {
            xProcess.setWidth(rate);source.setPartA(source.getPartA());
            double[] xs=xProcess.create(w,centered),ys=yProcess.create(h,centered);
            double[] r=new double[w*h],i=new double[w*h],power=new double[w*h];
            for(int row=0;row<h;row++)for(int col=0;col<w;col++) {
                int k=row*w+col;r[k]=xs[col];i[k]=ys[h-1-row];power[k]=r[k]*r[k]+i[k]*i[k];
            }
            assertImage(source,r,i,w,h,centered);
            assertImage(intensity.getFunction(),power,new double[w*h],w,h,centered);
            assertImage(source.clone(),r,i,w,h,centered);
        }
    }

    @ParameterizedTest
    @CsvSource({"256,128,true", "256,128,false", "128,256,true", "128,256,false"})
    void uniformRandomPhaseCreatesUnitMagnitudeComplexImages(int w,int h,boolean centered) {
        RandomPhaseFunctionTerm2D term=(RandomPhaseFunctionTerm2D)new RandomPhaseFunctionTerm2D().getDefaultInstance();
        double[] phase=term.create(w,h,centered),amplitude=new double[w*h];Arrays.fill(amplitude,1.7);
        double cosine=0,sine=0,square=0;
        for(double angle:phase) {
            assertTrue(angle>=-Math.PI&&angle<=Math.PI);cosine+=Math.cos(angle);sine+=Math.sin(angle);square+=angle*angle;
        }
        assertEquals(0,cosine/phase.length,.02);assertEquals(0,sine/phase.length,.02);
        assertEquals(Math.PI*Math.PI/3,square/phase.length,.08);
        Function source=FunctionFactory.createMagPhaseFunction2D(amplitude,phase,centered,"random phase",w,h);
        double[] expected=new double[w*h];Arrays.fill(expected,1.7*1.7);
        assertImage(new SquaredMagnitudeOp(new ParameterBlock()).create(source),expected,new double[w*h],w,h,centered);
        assertArrayEquals(phase,term.create(w,h,centered),0);
    }

    private static PoissonProcessFunctionTerm1D process(double amplitude,double rate,int seed) {
        PoissonProcessFunctionTerm1D term=(PoissonProcessFunctionTerm1D)new PoissonProcessFunctionTerm1D().getDefaultInstance();
        term.setAmplitude(amplitude);term.setWidth(rate);term.setSeed(seed);return term;
    }
    private static FunctionPart2D part(FunctionTerm2D term) {
        return new FunctionPart2D(new ArrayList<>(List.of(term)),CombineTermsRule.getDefaultRule());
    }
}
