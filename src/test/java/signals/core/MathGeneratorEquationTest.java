package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.*;

class MathGeneratorEquationTest extends MathAuditSupport {
    private static FunctionPart1D part(FunctionTerm1D term){
        return new FunctionPart1D(new ArrayList<>(List.of(term)),CombineTermsRule.getDefaultRule());
    }
    private static ParameterBlock settings(){return new ParameterBlock().add(2.).add(5.).add(3.);}
    @ParameterizedTest @CsvSource({"false","true"})
    void impulseEquationPlacesEachSignedSampleAtItsActualCoordinate(boolean odd){
        var p=part(odd?new DeltaPairOddFunctionTerm1D(settings()):new DeltaPairEvenFunctionTerm1D(settings()));
        assertArrayEquals(new double[]{0,2,0,odd?-2:2,0},p.create(new double[]{1,2,5,8,9}));
        assertEquals("2 × (δ[x - 2] "+(odd?"-":"+")+" δ[x - 8])",p.getEquation());
    }
    @Test void rectangleEquationUsesItsFullPhysicalWidth(){
        var p=part(new RectangleFunctionTerm1D(settings()));
        assertArrayEquals(new double[]{0,1,2,1,0},p.create(new double[]{1,2,5,8,9}));
        assertEquals("2 × RECT[(x - 5) / 6]",p.getEquation());
    }
    @Test void slitEquationIncludesWidthSeparationAndUndoubledOverlap(){
        var term=new DoubleSlitFunctionTerm1D(settings().add(4.));var p=part(term);
        assertArrayEquals(new double[]{2,2,0,2,2},p.create(new double[]{0,4,5,6,10}));
        assertEquals("2 × 1[min(|x - 2|, |x - 8|) ≤ 2]",p.getEquation());
        term.setCenter(-3);term.setSlitWidth(8);
        assertArrayEquals(new double[]{2,2,2,0},p.create(new double[]{-10,-3,4,5}));
        assertEquals("2 × 1[min(|x + 6|, |x|) ≤ 4]",p.getEquation());
    }
    @Test void besselEquationKeepsTheEvenProfileOfJavaOddOrders(){
        var p=part(new BesselFunctionTerm1D(settings().add(1)));
        double[] ys=p.create(new double[]{3.5,5,6.5});
        // J1(pi/2) from the integral, with amplitude 2.
        assertArrayEquals(new double[]{1.1336481778,0,1.1336481778},ys,2e-6);
        assertEquals("2 × J1[π × |(x - 5) / 3|]",p.getEquation());
    }
    @Test void squaredSincIsIdentifiableInACartesianAndPolarProduct(){
        var squared=new SincSquaredFunctionTerm1D(settings());
        assertArrayEquals(new double[]{8/(Math.PI*Math.PI),2,0},squared.create(new double[]{3.5,5,8}),1e-12);
        var one=new ConstantFunctionTerm1D(new ParameterBlock().add(1.));
        var pb=new ParameterBlock().addSource(one).addSource(squared);
        assertEquals("1[x] × 2 × SINC²[(y - 5) / 3]",new XYFunctionTerm2D(pb).getEquation(null));
        assertEquals("1[r] × 2 × SINC²[(θ - 5) / 3]",new PolarFunctionTerm2D(pb).getEquation(null));
    }
}
