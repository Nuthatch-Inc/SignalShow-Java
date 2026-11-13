package signals.core;

import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import signals.functionterm.*;
import signals.gui.Colors;
import signals.operation.RealOp;
import signals.operation.SquaredMagnitudeOp;

/** Headless execution of the production expression, component and operator paths. */
public class SignalShowGratingProbe {
    private static FunctionPart2D part(FunctionTerm1D x,FunctionTerm1D y) {
        var term=new XYFunctionTerm2D(new ParameterBlock().addSource(x).addSource(y));
        return new FunctionPart2D(new ArrayList<>(List.of(term)),CombineTermsRule.getDefaultRule());
    }
    public static void main(String[] args) {
        // Normalize printed punctuation only for the exact expression comparisons.
        java.util.Locale.setDefault(java.util.Locale.Category.FORMAT,java.util.Locale.US);
        Core core=Core.get();core.functionCreationOptions=new FunctionCreationOptions();
        core.displayOptions=new DisplayOptions();core.colors=new Colors();
        int cases=0,pixels=0;double max=0;
        for(boolean centered:new boolean[]{false,true})for(int order:new int[]{1,2,3})for(int direction:new int[]{1,-1}) {
            int w=direction==1?64:32,h=direction==1?32:64;
            int c=direction==1?3:-5,deg=direction==1?45:-90,width=16;
            var pb=new ParameterBlock().add(2.).add((double)c).add((double)width).add((double)deg);
            AnalyticFunctionTerm1D re,im;
            if(order==1){re=new CosineFunctionTerm1D(pb);im=new SineFunctionTerm1D((ParameterBlock)pb.clone());}
            else {pb.add(order);re=new ChirpFunctionTerm1D(pb);im=new SineChirpFunctionTerm1D((ParameterBlock)pb.clone());}
            var one=new ConstantFunctionTerm1D(new ParameterBlock().add(1.));
            var a=part(re,one);var b=part(im,one);
            String shift=c>0?"(x - 3) / 16":"(x + 5) / 16";
            String arg=(order==1?"2π("+shift+")":"π("+shift+")^"+order)+(deg>0?" + 0.25π":" - 0.5π");
            if(!a.getEquation().equals("2 × cos["+arg+"] × 1[y]") || !b.getEquation().equals("2 × sin["+arg+"] × 1[y]"))
                throw new AssertionError(a.getEquation()+" ; "+b.getEquation());
            var source=new RealImagFunction2D(a,b,"grating",w,h,centered);
            var real=new RealOp(new ParameterBlock()).create(source);
            var power=new SquaredMagnitudeOp(new ParameterBlock()).create(source);
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                double u=(x-(centered?w/2:0)-c)/(double)width;
                double rad=(order==1?2*Math.PI*u:Math.PI*Math.pow(u,order))+deg*Math.PI/180.;
                int k=y*w+x;
                max=Math.max(max,Math.abs(source.getReal()[k]-2*Math.cos(rad)));
                max=Math.max(max,Math.abs(source.getImaginary()[k]-2*Math.sin(rad)));
                max=Math.max(max,Math.abs(real.getReal()[k]-2*Math.cos(rad)));
                max=Math.max(max,Math.abs(real.getImaginary()[k]));
                max=Math.max(max,Math.abs(power.getReal()[k]-4));
                max=Math.max(max,Math.abs(power.getImaginary()[k]));pixels++;
            }
            cases++;
        }
        if(!(max<1e-10))throw new AssertionError(max);
        System.out.printf("%d complex grating/chirp configurations; %d pixels; both printed components, Real and Intensity verified; maximum error %.4g%n",cases,pixels,max);
    }
}
