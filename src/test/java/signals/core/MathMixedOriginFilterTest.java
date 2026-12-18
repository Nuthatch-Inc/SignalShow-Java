package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.operation.*;

/** Java deliberately aligns storage slots; coordinate-preserving input placement is a separate convention. */
class MathMixedOriginFilterTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"32,1,true","32,1,false","32,16,true","16,32,false",
            "95,1,true","95,1,false","95,63,true","95,63,false","64,95,true","64,95,false"})
    void mixedOriginsKeepTheEstablishedFirstOperandGrid(int w,int h,boolean centered) {
        double[][] a=new double[2][w*h],b=new double[2][w*h];
        for (int i=0;i<w*h;i++) {
            a[0][i]=.7*Math.cos(.18*i)+.01*i;
            a[1][i]=.3*Math.sin(.11*i)-.02*(i%w);
        }
        int impulse=index(0,0,w,h,!centered);
        b[0][impulse]=1;
        Function left=function(a,w,h,centered),right=function(b,w,h,!centered);
        // Where does the reference's authored zero land on the first operand's grid?
        int dx=x(impulse%w,w,centered),dy=y(impulse/w,h,centered);
        for(boolean correlate:new boolean[]{false,true}){
            int sign=correlate?1:-1;
            double[][] expected=new double[2][w*h];
            for(int row=0;row<h;row++)for(int col=0;col<w;col++){
                int k=index(x(col,w,centered)+sign*dx,y(row,h,centered)+sign*dy,w,h,centered);
                expected[0][row*w+col]=a[0][k];expected[1][row*w+col]=a[1][k];
            }
            BinaryOperation op=correlate?new CorrelateOp(new ParameterBlock()):new ConvolveOp(new ParameterBlock());
            verify(chain(left,right,op,h),expected,w,h,centered);
        }
        verify(left,a,w,h,centered);verify(right,b,w,h,!centered);
    }
    @ParameterizedTest
    @CsvSource({"32,1,true","32,1,false","95,1,true","95,1,false",
            "64,32,true","64,32,false","95,63,true","95,63,false"})
    void arithmeticUsesArrayPositionsAndTheLeftInputsOrigin(int w, int h, boolean centered) {
        double[][] a = new double[2][w*h], b = new double[2][w*h];
        java.util.Arrays.fill(a[0], 2);
        java.util.Arrays.fill(a[1], -1);
        java.util.Arrays.fill(b[0], 1);
        int zero = index(0, 0, w, h, !centered);
        b[0][zero] = 3;
        b[1][zero] = 4;
        Function first = function(a,w,h,centered), second = function(b,w,h,!centered);
        // Input B's (3 + 4i) marker stays at its storage slot in all four results.
        var ops = List.of(new PlusOp(null), new MinusOp(null), new TimesOp(null), new DivideOp(null));
        double[][] background = {{3,-1}, {1,-1}, {2,-1}, {2,-1}};
        double[][] marker = {{5,3}, {-1,-5}, {10,5}, {2.0/25, -11.0/25}};
        for (int i = 0; i < ops.size(); i++) {
            double[][] expected = new double[2][w*h];
            for (int channel = 0; channel < 2; channel++) {
                java.util.Arrays.fill(expected[channel], background[i][channel]);
                expected[channel][zero] = marker[i][channel];
            }
            verify(chain(first,second,ops.get(i),h),expected,w,h,centered);
        }
        verify(first,a,w,h,centered);
        verify(second,b,w,h,!centered);
    }
    private static Function function(double[][] data,int w,int h,boolean centered) {
        return h==1?FunctionFactory.createFunction1D(data[0].clone(),data[1].clone(),centered,"signal"):
            image(data[0],data[1],w,h,centered);
    }
    private static Function chain(Function a,Function b,BinaryOperation op,int h) {
        ArrayList<Operation> ops=new ArrayList<>(List.of(op));
        CombineOpsRule rule=new CombineOpsRule(new int[]{CombineOpsRule.FUNCTION,op.getPriority(),CombineOpsRule.FUNCTION},ops);
        ArrayList<FunctionProducer> inputs=new ArrayList<>(List.of(a,b));
        return h==1?new OperatorSystem1D(rule,inputs,ops).getFunction():new OperatorSystem2D(rule,inputs,ops).getFunction();
    }
    private static void verify(Function result,double[][] data,int w,int h,boolean centered) {
        assertEquals(centered,result.isZeroCentered());
        if(h!=1)assertImage(result,data[0],data[1],w,h,centered);
        else{
            assertEquals(w,assertInstanceOf(Function1D.class,result).getDimension());
            assertArrayEquals(data[0],result.getReal(),1e-8,"real channel");
            assertArrayEquals(data[1],result.getImaginary(),1e-8,"imaginary channel");
        }
    }
}
