package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.PhaseUnwrapper1D;

class MathPhaseUnwrapWorkflowTest extends MathAuditSupport {
    @ParameterizedTest @ValueSource(ints={0,16,31})
    void varyingPhaseIncrementsAreIntegratedOnBothSidesOfAnchor(int anchor) {
        int n=32;
        double[] truth=new double[n],real=new double[n],imag=new double[n];
        for(int i=0;i<n;i++){
            truth[i]=.73+.09*i+.025*i*i+.4*Math.sin(.5*i);
            real[i]=Math.cos(truth[i]);imag[i]=Math.sin(truth[i]);
        }
        Function source=FunctionFactory.createFunction1D(real,imag,true,"phase chirp");
        double[] phase=source.getPhase();
        double[] actual=PhaseUnwrapper1D.unwrapItoh(phase,anchor);
        double offset=phase[anchor]-truth[anchor];
        for(int i=0;i<n;i++)assertEquals(truth[i]+offset,actual[i],1e-10,"index "+i);
    }

    @ParameterizedTest
    @CsvSource({"64,32,true","64,32,false","32,64,true","32,64,false"})
    void aContinuousPhaseSurfaceIsRecoveredIncludingItsFourEdges(int w,int h,boolean centered) {
        double[] truth=new double[w*h],real=new double[w*h],imag=new double[w*h];
        for(int row=0;row<h;row++)for(int col=0;col<w;col++) {
            int i=row*w+col;
            truth[i]=.81+.42*x(col,w,centered)-.29*y(row,h,centered)+.6*Math.sin(.23*col+.19*row);
            real[i]=Math.cos(truth[i]);imag[i]=Math.sin(truth[i]);
        }
        Function source=image(real,imag,w,h,centered);
        double[] actual=source.getUnwrappedPhase();
        int ref=w*(h/2)+w/2;
        double cycles=Math.rint((actual[ref]-truth[ref])/(2*Math.PI));
        for(int i=0;i<truth.length;i++)assertEquals(truth[i]+cycles*2*Math.PI,actual[i],1e-9,"pixel "+i);
    }

    @ParameterizedTest @CsvSource({"32,16","16,32"})
    void branchCutPixelsAndBordersPreserveTheMeasuredComplexPhasor(int w,int h) {
        double[] real=new double[w*h],imag=new double[w*h];
        for(int row=0;row<h;row++)for(int col=0;col<w;col++) {
            int k=row*w+col;
            double phase=.52+.25*col+Math.atan2(row-.41*h-.15,col-.53*w-.2)
                                    -Math.atan2(row-.64*h-.3,col-.29*w-.37);
            real[k]=Math.cos(phase);imag[k]=Math.sin(phase);
        }
        double[] actual=image(real,imag,w,h,true).getUnwrappedPhase();
        for(int k=0;k<actual.length;k++) {
            assertEquals(real[k],Math.cos(actual[k]),1e-9,"cos at pixel "+k);
            assertEquals(imag[k],Math.sin(actual[k]),1e-9,"sin at pixel "+k);
        }
    }
}
