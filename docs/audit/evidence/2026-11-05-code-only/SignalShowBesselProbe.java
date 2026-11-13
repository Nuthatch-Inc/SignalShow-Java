import signals.functionterm.BesselFunctionTerm1D;
import java.awt.image.renderable.ParameterBlock;
public class SignalShowBesselProbe {
 public static void main(String[] args) {
  for(int n:new int[]{0,1,2,3,4,5,6,8,10}) {
   double max=0,where=0,ew=0,got=0,target=0,ec=0;
   for(double width:new double[]{8,16,32,64})for(double center:new double[]{0,.25,.5}){
    var t=new BesselFunctionTerm1D(new ParameterBlock().add(1.).add(center).add(width).add(n));
    double[] xx=new double[65];for(int i=0;i<xx.length;i++)xx[i]=i-32;
    double[] result=t.create(xx);
    for(int i=0;i<xx.length;i++){
     double arg=Math.PI*Math.abs((xx[i]-center)/width),expected=0;int samples=256;
     for(int j=0;j<samples;j++){double theta=(j+.5)*Math.PI/samples;expected+=Math.cos(n*theta-arg*Math.sin(theta))/samples;}
     double error=Math.abs(expected-result[i]);
     if(error>max){max=error;where=xx[i];ew=width;ec=center;got=result[i];target=expected;}
    }
   }
   System.out.printf("order %d maxError %.9g at x=%.1f center=%.2f width=%.0f Java=%.9g expected=%.9g%n",n,max,where,ec,ew,got,target);
  }
 }
}
