package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.Arrays;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.DataFunctionTerm2D;
import signals.operation.SquaredMagnitudeOp;

class MathSampledPlacementTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"64,32,true,0","64,32,false,0","32,64,true,0","32,64,false,0",
                "64,32,true,1","64,32,false,1","32,64,true,1","32,64,false,1"})
    void resizedOddHeightKeepsTheRequestedPhysicalCenter(int w,int h,boolean centered,int mode) {
        double[] real=new double[w*h],imag=new double[w*h];
        Arrays.fill(real,2);Arrays.fill(imag,-3);
        Function2D source=image(real,imag,w,h,centered);
        DataFunctionTerm2D r=(DataFunctionTerm2D)source.getPartA().getTermsList().get(0);
        DataFunctionTerm2D i=(DataFunctionTerm2D)source.getPartB().getTermsList().get(0);
        int cx=(centered?0:w/2)+3,cy=(centered?0:h/2)-2;
        for(int height:new int[]{8,9,17}){
            for(var t:new DataFunctionTerm2D[]{r,i}){
                t.setMode(mode);t.setCenterX(cx);t.setCenterY(cy);t.setWidth(15);t.setHeight(height);
            }
            source.setPartA(source.getPartA());source.setPartB(source.getPartB());
            Function power=new SquaredMagnitudeOp(new ParameterBlock()).create(source);
            for(int row=0;row<h;row++)for(int col=0;col<w;col++){
                int dx=x(col,w,centered)-cx,dy=y(row,h,centered)-cy,k=row*w+col;
                boolean visible=Math.abs(dx)<=7 && dy>=-(height/2) && dy<height-height/2;
                assertEquals(visible?2:0,source.getReal()[k],1e-9,"real "+col+","+row+" height "+height);
                assertEquals(visible?-3:0,source.getImaginary()[k],1e-9);
                assertEquals(visible?13:0,power.getReal()[k],1e-9);
            }
        }
    }

    private static double hat(double u,int peak){return Math.max(0,1-Math.abs(u-peak));}

    @ParameterizedTest @CsvSource({"64,32,true","64,32,false","32,64,true","32,64,false"})
    void scalingDifferentOffCenterPeaksPreservesBothBilinearFootprints(int w,int h,boolean centered){
        double[] real=new double[w*h],imag=new double[w*h];
        int rx=w/2+3,ry=h/2-4,ix=w/2-5,iy=h/2+2;
        real[ry*w+rx]=2;imag[iy*w+ix]=-3;
        Function2D f=image(real,imag,w,h,centered);
        var a=(DataFunctionTerm2D)f.getPartA().getTermsList().get(0);
        var b=(DataFunctionTerm2D)f.getPartB().getTermsList().get(0);
        for(int step:new int[]{1,-1}){
            int wide=w+step*w/4,tall=h+step*h/4,dx=3,dy=-2;
            for(var term:new DataFunctionTerm2D[]{a,b}){
                term.setMode(Constants.SCALE_AND_PAD_MODE);term.setWidth(wide);term.setHeight(tall);
                term.setCenterX((centered?0:w/2)+dx);term.setCenterY((centered?0:h/2)+dy);
            }
            f.setPartA(f.getPartA());f.setPartB(f.getPartB());
            Function power=new SquaredMagnitudeOp(new ParameterBlock()).create(f);
            for(int row=0;row<h;row++)for(int col=0;col<w;col++){
                double u=(col-(w/2+dx-wide/2)+.5)*w/wide-.5;
                double v=(row-(h/2-dy-tall/2)+.5)*h/tall-.5;
                double er=2*hat(u,rx)*hat(v,ry),ei=-3*hat(u,ix)*hat(v,iy);
                int k=row*w+col;
                assertEquals(er,f.getReal()[k],1e-5);assertEquals(ei,f.getImaginary()[k],1e-5);
                assertEquals(er*er+ei*ei,power.getReal()[k],1e-4);
            }
        }
    }

    @ParameterizedTest @CsvSource({"true","false"})
    void scalingASampledSignalKeepsEachChannelsOwnPeak(boolean centered){
        int n=64;double[] real=new double[n],imag=new double[n];real[27]=2;imag[38]=-3;
        Function1D f=(Function1D)FunctionFactory.createFunction1D(real,imag,centered,"separate peaks");
        for(int half:new int[]{21,39}){
            int center=(centered?0:n/2)+4;
            for(var part:new FunctionPart1D[]{f.getPartA(),f.getPartB()}){
                DataFunctionTerm1D t=(DataFunctionTerm1D)part.getTermsList().get(0);
                t.setMode(Constants.SCALE_AND_PAD_MODE);t.setCenter(center);t.setWidth(half);
            }
            f.setPartA(f.getPartA());f.setPartB(f.getPartB());
            for(int k=0;k<n;k++){
                double u=(x(k,n,centered)-center+half)*(n-1.)/(2*half-1);
                assertEquals(2*hat(u,27),f.getReal()[k],1e-12);
                assertEquals(-3*hat(u,38),f.getImaginary()[k],1e-12);
            }
        }
    }

    @ParameterizedTest @CsvSource({"64,true","64,false"})
    void movedCropOutsideGridLeavesNoEndpointAndPartialOverlapKeepsItsData(int n,boolean centered) {
        double[] real=new double[n],imag=new double[n];
        for(int k=0;k<n;k++){real[k]=.25+k*.3;imag[k]=-1-.2*k;}
        Function1D source=(Function1D)FunctionFactory.createFunction1D(real,imag,centered,"sampled");
        DataFunctionTerm1D a=(DataFunctionTerm1D)source.getPartA().getTermsList().get(0);
        DataFunctionTerm1D b=(DataFunctionTerm1D)source.getPartB().getTermsList().get(0);
        int left=x(0,n,centered), right=x(n-1,n,centered);
        for(int center:new int[]{left+1,right-1,right+8,left-8,left+5}){
            for(var t:new DataFunctionTerm1D[]{a,b}){t.setMode(Constants.CROP_MODE);t.setWidth(4);t.setCenter(center);}
            source.setPartA(source.getPartA());source.setPartB(source.getPartB());
            for(int k=0;k<n;k++){
                boolean visible=Math.abs(x(k,n,centered)-center)<=4;
                assertEquals(visible?real[k]:0,source.getReal()[k],0,"real at "+k+" center "+center);
                assertEquals(visible?imag[k]:0,source.getImaginary()[k],0);
            }
        }
    }
}
