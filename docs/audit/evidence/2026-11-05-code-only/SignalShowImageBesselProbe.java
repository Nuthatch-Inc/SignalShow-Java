import java.awt.image.renderable.ParameterBlock;
import signals.functionterm.*;
public class SignalShowImageBesselProbe {
 public static void main(String[] args){
  int w=256,h=128;
  for(boolean centered:new boolean[]{true,false})for(boolean radial:new boolean[]{true,false})for(int n:new int[]{3,4,5,6,8}){
   double width=32,center=radial?64:30; var b=new BesselFunctionTerm1D(new ParameterBlock().add(1.).add(center).add(width).add(n));
   var one=new ConstantFunctionTerm1D(new ParameterBlock().add(1.)); var p=new PolarFunctionTerm2D(new ParameterBlock().addSource(radial?b:one).addSource(radial?one:b));
   double[] a=p.create(w,h,centered); double max=0,where=0,got=0,ex=0;int count=0,px=0,py=0;
   for(int row=0;row<h;row++)for(int col=0;col<w;col++) {int x=col-(centered?w/2:0),y=h-1-row-(centered?h/2:0);double u=radial?Math.hypot(x,y):(x==0&&y==0?90:Math.toDegrees(Math.atan2(y,x)));double arg=Math.PI*Math.abs((u-center)/width);if(arg>=1)continue;
    double truth=0;for(int k=0;k<64;k++){double t=(k+.5)*Math.PI/64;truth+=Math.cos(n*t-arg*Math.sin(t))/64;}
    double error=Math.abs(a[row*w+col]-truth);if(error>.05)count++;if(error>max){max=error;where=u;got=a[row*w+col];ex=truth;px=x;py=y;}
   }
   System.out.printf("order=%d centered=%s %s peakError=%.7g measured=%.7g expected=%.2g coord=%.8g at (%d,%d); errors>0.05: %d%n",n,centered,radial?"radial":"angular",max,got,ex,where,px,py,count);
  }
 }
}
