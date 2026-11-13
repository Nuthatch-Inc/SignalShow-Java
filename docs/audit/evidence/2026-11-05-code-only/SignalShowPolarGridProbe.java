import java.util.Arrays;
import signals.core.PolarFunctionMath;
import signals.gui.plot.Indices;
public class SignalShowPolarGridProbe {
 public static void main(String[] args) {
  final int w=64,h=32;
  for(boolean centered:new boolean[]{true,false}){
   double[] r=PolarFunctionMath.reflect(Indices.sliceRadius(w,h,centered),w,h,centered);
   double[] a=Indices.angleIndices(w,h,centered); int k=0;while(r[k]!=0)k++;
   int expect=centered?(h/2-1)*w+w/2:(h-1)*w;
   if(k!=expect || a[k]!=90)throw new AssertionError("polar origin");
   System.out.printf("centered=%s radiusZero=(col %d,row %d) angleAtRadiusZero=%.0f topLeft=[%.3f,%.3f] bottomLeft=[%.3f,%.3f]%n",centered,k%w,k/w,a[k],r[0],a[0],r[(h-1)*w],a[(h-1)*w]);
  }
 }
}
