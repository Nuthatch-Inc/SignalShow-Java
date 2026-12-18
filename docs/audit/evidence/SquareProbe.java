import signals.functionterm.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.Arrays;
public class SquareProbe {
  static volatile double[] sink;
  public static void main(String...args) {
    double[] grid=new double[65536];
    for(int i=0;i<grid.length;i++)grid[i]=i-grid.length/2;
    for (int n : new int[]{128, 65536}) for(double p : new double[]{32,4,7.5}){
      var term=new SquareWaveFunctionTerm1D(new ParameterBlock().add(1.).add(p==7.5?.25:0.).add(p).add(p==7.5?30.:0.));
      double[] x=Arrays.copyOfRange(grid,(grid.length-n)/2,(grid.length+n)/2);
      long[] t=new long[13];
      int iterations=262144/n;
      for(int run=-6;run<t.length;run++) {
        long start=System.nanoTime();
        for(int j=0;j<iterations;j++) sink=term.create(x);
        if(run>=0)t[run]=(System.nanoTime()-start)/iterations;
      }
      Arrays.sort(t);
      System.out.printf("N=%d period %.1f median %d ns zero %d sum %.1f%n",n,p,t[t.length/2],Arrays.stream(sink).filter(xi->xi==0).count(),Arrays.stream(sink).sum());
    }
  }
}
