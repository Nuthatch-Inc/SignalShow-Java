package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import javax.media.jai.Interpolation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.RotateOp2D;
import signals.operation.SquaredMagnitudeOp;

class MathRotationInterpolationTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"64,32,true,0","64,32,false,0","32,64,true,0","32,64,false,0",
            "64,32,true,1","64,32,false,1","32,64,true,1","32,64,false,1"})
    void ordinaryAnglesPreserveComplexAffineProfilesAndZeroBackground(int w,int h,boolean centered,int interpolation) {
        double[] real=new double[w*h],imag=new double[w*h];
        for(int row=0;row<h;row++) for(int col=0;col<w;col++) {
            real[row*w+col]=real(col,row);imag[row*w+col]=imag(col,row);
        }
        Function2D source=image(real,imag,w,h,centered);
        RotateOp2D rotate=new RotateOp2D(new ParameterBlock());rotate.setInterpolation(interpolation);
        OperatorSystem2D rotated=unary(source,rotate),intensity=unary(rotated,new SquaredMagnitudeOp(new ParameterBlock()));
        // Rotate is an image-center operation in Java, independently of the signal origin.
        double cx=(w-1)/2.0,cy=(h-1)/2.0;
        for(int angle:new int[]{30,-45,135}) {
            rotate.setValue(0,angle);rotated.freeMemory();intensity.freeMemory();
            Function2D result=(Function2D)rotated.getFunction();Function power=intensity.getFunction();
            assertEquals(w,result.getDimensionX());assertEquals(h,result.getDimensionY());assertEquals(centered,result.isZeroCentered());
            double cos=Math.cos(Math.toRadians(angle)),sin=Math.sin(Math.toRadians(angle));int interior=0,background=0;
            for(int row=0;row<h;row++) for(int col=0;col<w;col++) {
                double sx=cx+cos*(col-cx)+sin*(row-cy),sy=cy-sin*(col-cx)+cos*(row-cy);
                int k=row*w+col;
                if(sx>=2 && sx<w-3 && sy>=2 && sy<h-3) {
                    if(interpolation==Interpolation.INTERP_NEAREST) {
                        // Float-angle transforms may choose either neighbor at an exact half-pixel tie.
                        // These ties do not establish a wrong geometric result.
                        if(Math.abs(sx-Math.floor(sx)-.5)<1e-5 || Math.abs(sy-Math.floor(sy)-.5)<1e-5) continue;
                        sx=Math.floor(sx+.5);sy=Math.floor(sy+.5);
                    }
                    // Linear interpolation reproduces affine profiles; JAI quantizes subpixel weights.
                    double er=real(sx,sy),ei=imag(sx,sy),tolerance=interpolation==Interpolation.INTERP_NEAREST?1e-10:.001;
                    assertEquals(er,result.getReal()[k],tolerance,"real at "+col+","+row+" angle "+angle);
                    assertEquals(ei,result.getImaginary()[k],tolerance,"imag at "+col+","+row+" angle "+angle);
                    assertEquals(er*er+ei*ei,power.getReal()[k],.006);interior++;
                } else if(sx < -2 || sx>w+1 || sy < -2 || sy>h+1) {
                    assertEquals(0,result.getReal()[k],0);assertEquals(0,result.getImaginary()[k],0);background++;
                }
            }
            assertTrue(interior>w*h/5,"substantial rotated image interior checked");
            assertTrue(background>w*h/10,"uncovered canvas checked");
            assertArrayEquals(new double[w*h],power.getImaginary(),0);
            assertImage(source,real,imag,w,h,centered);
        }
    }
    @ParameterizedTest
    @CsvSource({"64,32,true,2","64,32,false,2","32,64,true,3","32,64,false,3",
                "64,32,true,3","64,32,false,3","32,64,true,2","32,64,false,2"})
    void cubicRotationReconstructsComplexProfilesAndZeroBackground(int w,int h,boolean centered,int type) {
        double[] real=new double[w*h],imag=new double[w*h];
        for (int row=0;row<h;row++) for (int col=0;col<w;col++){
            real[row*w+col]=.6+.3*Math.sin(.83*col)*Math.cos(.37*row);
            imag[row*w+col]=-.4+.4*Math.cos(.47*col+.29*row);
        }
        real[(h/2-3)*w+w/2+4]+=1; imag[(h/2+2)*w+w/2-3]-=.8;
        Function2D source=image(real,imag,w,h,centered);
        RotateOp2D rotate=new RotateOp2D(new ParameterBlock());rotate.setInterpolation(type);
        double a=type==Interpolation.INTERP_BICUBIC?-.5:-1;
        for(int angle:new int[]{29,-43}){
            rotate.setValue(0,angle);Function result=rotate.create(source);
            Function power=new SquaredMagnitudeOp(new ParameterBlock()).create(result);
            double cos=Math.cos(Math.toRadians(angle)),sin=Math.sin(Math.toRadians(angle));
            for(int row=0;row<h;row++) for(int col=0;col<w;col++){
                double dx=col-(w-1)/2.0,dy=row-(h-1)/2.0;
                double u=(w-1)/2.0+cos*dx+sin*dy,v=(h-1)/2.0-sin*dx+cos*dy;
                // JAI may clip a few extra pixels where its transformed source
                // bounds meet the canvas; these samples are not specified here.
                if (u>=-1 && u<w && v>=-1 && v<h && (u<3 || v<3 || u>w-4 || v>h-4)) continue;
                int x=(int)Math.floor(u),y=(int)Math.floor(v),k=row*w+col;
                double er=0,ei=0;
                if(x>=1 && x+2<w && y>=1 && y+2<h){
                    for(int yy=y-1;yy<=y+2;yy++)for(int xx=x-1;xx<=x+2;xx++){
                        double weight=cubic(u-xx,a)*cubic(v-yy,a);
                        er+=weight*real[yy*w+xx];ei+=weight*imag[yy*w+xx];
                    }
                }
                // JAI uses an 8-bit subpixel table; compare against the continuous cubic.
                assertEquals(er,result.getReal()[k],.012,"real "+col+","+row+" at "+angle);
                assertEquals(ei,result.getImaginary()[k],.012,"imag "+col+","+row+" at "+angle);
                assertEquals(er*er+ei*ei,power.getReal()[k],.04);
            }
        }
    }
    private static double cubic(double distance,double a) {
        double t=Math.abs(distance);
        if(t<=1)return (a+2)*t*t*t-(a+3)*t*t+1;
        if(t<2)return a*(t*t*t-5*t*t+8*t-4);
        return 0;
    }
    private static double real(double x,double y) {return .3+.02*x-.03*y;}
    private static double imag(double x,double y) {return -.5+.01*x+.04*y;}
}
