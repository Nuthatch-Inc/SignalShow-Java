package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.*;
import signals.operation.SquaredMagnitudeOp;

class MathBesselImageTest extends MathAuditSupport {
    // Independent midpoint quadrature of the integer-order integral, not a recurrence.
    private static double integral(int n,double z) {
        double sum=0;
        for(int i=0;i<128;i++){
            double t=Math.PI*(i+.5)/128;
            sum+=Math.cos(n*t-z*Math.sin(t));
        }
        return sum/128;
    }
    @ParameterizedTest @CsvSource({"true,true","false,true","true,false","false,false"})
    void polarBesselHasNoFalseBrightPixelsNearItsCenter(boolean centered,boolean radial){
        int w=256,h=128,n=5;
        double c=radial?64:30,b=32;
        var term=new BesselFunctionTerm1D(new ParameterBlock().add(1.).add(c).add(b).add(n));
        var one=new ConstantFunctionTerm1D(new ParameterBlock().add(1.));
        var polar=new PolarFunctionTerm2D(new ParameterBlock().addSource(radial?term:one).addSource(radial?one:term));
        double[] pixels=polar.create(w,h,centered),zero=new double[w*h];
        Function power=new SquaredMagnitudeOp(new ParameterBlock()).create(image(zero,pixels,w,h,centered));
        // Sample the lobe, crossing and off-axis pixels close to the angular/radial center.
        int[][] points={{1,1},{1,63},{1,64},{31,56},{55,32},{97,56},{52,30},{2,2},{32,16},{64,0},{0,0}};
        for(int[] pt:points){
            int x=pt[0],y=pt[1]; if(centered && y>=h/2) continue;
            double u=radial?Math.hypot(x,y):x==0&&y==0?90:Math.toDegrees(Math.atan2(y,x));
            double value=integral(n,Math.PI*Math.abs((u-c)/b));int k=index(x,y,w,h,centered);
            assertEquals(value,pixels[k],4e-6,"component at ("+x+","+y+")");
            assertEquals(value*value,power.getReal()[k],4e-6,"Intensity at ("+x+","+y+")");
        }
    }
    @ParameterizedTest @CsvSource({"0","1","2","5","6","10","20"})
    void ordersAgreeWithIndependentIntegralAcrossTheTurningPoint(int n){
        double[] angles={0,.0001,.25,.99,1,2.5,4,5,6,9,10,11,19,20,21,32};
        var term=new BesselFunctionTerm1D(new ParameterBlock().add(-2.).add(0.).add(Math.PI).add(n));
        double[] values=term.create(angles);
        for(int k=0;k<angles.length;k++)assertEquals(-2*integral(n,angles[k]),values[k],8e-6,"argument "+angles[k]);
    }
}
