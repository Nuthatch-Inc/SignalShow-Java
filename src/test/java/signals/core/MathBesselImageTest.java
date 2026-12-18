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
    @ParameterizedTest
    @CsvSource({"0,4", "1,4", "2,4", "5,4", "15,4", "0,-4", "1,-4", "2,-4", "5,-4", "15,-4"})
    void signedAndRadialArgumentsFollowIndependentIntegrals(int order, double width) {
        var p = new ParameterBlock().add(-1.25).add(3.).add(width).add(order);
        double[] x = {-28, -13, -1, 1, 2.999, 3, 3.001, 5, 7, 19, 34};
        double[] signed = new SignedBesselFunctionTerm1D(p).create(x);
        double[] radial = new BesselFunctionTerm1D(p).create(x);
        for (int k = 0; k < x.length; k++) {
            double z = Math.PI * (x[k] - 3) / width;
            assertEquals(-1.25 * integral(order, z), signed[k], 5e-6, "signed at " + x[k]);
            assertEquals(-1.25 * integral(order, Math.abs(z)), radial[k], 5e-6, "radial at " + x[k]);
        }
    }

    @ParameterizedTest @CsvSource({"true", "false"})
    void shiftedSignedProfileKeepsTheInnerAndOuterRingsOpposite(boolean centered) {
        var signed = new SignedBesselFunctionTerm1D(new ParameterBlock().add(1.).add(8.).add(4.).add(1));
        var one = new ConstantFunctionTerm1D(new ParameterBlock().add(1.));
        var polar = new PolarFunctionTerm2D(new ParameterBlock().addSource(signed).addSource(one));
        int w = 95, h = 63;
        double[] pixels = polar.create(w, h, centered);
        for (int radius : new int[]{6, 8, 10}) {
            assertEquals(integral(1, Math.PI * (radius - 8) / 4),
                    pixels[index(radius, 0, w, h, centered)], 4e-6);
        }
        assertTrue(polar.getEquation(null).contains("J1[π × ((r - 8) / 4)]"));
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
