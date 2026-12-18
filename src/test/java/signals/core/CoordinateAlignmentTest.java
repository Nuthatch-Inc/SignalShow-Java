package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.datagenerator.GUIEventListener;
import signals.operation.*;

class CoordinateAlignmentTest extends MathAuditSupport {
    @TempDir Path directory;

    private static Function function(double[][] channels, int w, int h, boolean centered) {
        return h == 1 ? FunctionFactory.createFunction1D(channels[0].clone(),channels[1].clone(),centered,"signal")
                : image(channels[0],channels[1],w,h,centered);
    }

    private static OperatorSystem system(Function left, Function right, BinaryOperation op) {
        var inputs = new ArrayList<FunctionProducer>(List.of(left,right));
        var ops = new ArrayList<Operation>(List.of(op));
        var rule = new CombineOpsRule(new int[]{1,op.getPriority(),1},ops);
        return left instanceof Function1D ? new OperatorSystem1D(rule,inputs,ops)
                : new OperatorSystem2D(rule,inputs,ops);
    }

    @ParameterizedTest
    @CsvSource({"32,1,32,1,true", "95,1,65,1,false", "17,1,8,1,true", "1,1,3,1,true",
            "64,32,64,32,true", "95,63,65,45,false", "63,95,64,96,true", "3,5,1,2,false"})
    void anImpulseAtTheOtherSignalsOriginIsAnIdentity(int w,int h,int v,int u,boolean centered) {
        double[][] a = new double[2][w*h], b = new double[2][v*u];
        for (int n = 0; n < w*h; n++) {
            a[0][n] = Math.cos(.13*n) + .001*n;
            a[1][n] = Math.sin(.23*n) - .02*(n%w);
        }
        b[0][index(0,0,v,u,!centered)] = 1;
        var source = function(a,w,h,centered);
        var filter = function(b,v,u,!centered);
        for (var op : List.of(new ConvolveOp(null),new CorrelateOp(null))) {
            op.setAlignCoordinates(true);
            var result = system(source,filter,op).getFunction();
            assertEquals(centered,result.isZeroCentered());
            assertArrayEquals(a[0],result.getReal(),1e-10);
            assertArrayEquals(a[1],result.getImaginary(),1e-10);
        }
        assertArrayEquals(a[0],source.getReal());
        assertArrayEquals(a[1],source.getImaginary());
        assertArrayEquals(b[0],filter.getReal());
        assertArrayEquals(b[1],filter.getImaginary());
    }

    private static JCheckBox find(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JCheckBox box && box.getText().equals("Align coordinates")) return box;
            if (c instanceof Container child) {
                JCheckBox result = find(child);
                if (result != null) return result;
            }
        }
        return null;
    }

    @ParameterizedTest
    @CsvSource({"5,1,8,1,true,false","7,1,3,1,false,true","3,1,5,1,true,true",
            "1,2,3,4,true,true","5,4,4,5,true,false","4,7,8,3,false,true",
            "7,6,7,6,false,true","8,6,7,5,true,true","4,3,2,6,false,false"})
    void comparePhysicalCoordinatesBeforeEveryCombinationAndAfterReopening(
            int w,int h,int v,int u,boolean c,boolean d) throws Exception {
        var a = new double[2][w*h];
        var b = new double[2][v*u];
        for (int k=0; k<w*h; k++) { a[0][k] = 2 + k%3; a[1][k] = -1 - k%5; }
        for (int k=0; k<v*u; k++) { b[0][k] = 3 + k%v; b[1][k] = 1 + k/v; }
        Function f = function(a,w,h,c), g = function(b,v,u,d);
        // Independently match coordinates, by scanning the complete right-hand grid.
        double[][] right = new double[2][w*h];
        for (int i = 0; i < w*h; i++) for (int k = 0; k < v*u; k++) {
            if (x(i%w,w,c) == x(k%v,v,d) && y(i/w,h,c) == y(k/v,u,d)) {
                right[0][i]=b[0][k]; right[1][i]=b[1][k];
            }
        }
        for (var op : List.of(new PlusOp(null),new MinusOp(null),new TimesOp(null),
                new DivideOp(null),new ConvolveOp(null),new CorrelateOp(null))) {
            if (w!=v || h!=u) assertNull(system(f,g,op).getFunction());
            var count = new AtomicInteger();
            GUIEventListener listener = event -> count.incrementAndGet();
            SwingUtilities.invokeAndWait(() -> {
                var panel = op.getOptionsInterface();
                var events = new GUIEventBroadcaster();
                events.addGUIEventListener(listener);
                panel.setBroadCaster(events);
                var toggle = find(panel);
                assertNotNull(toggle);
                assertFalse(toggle.isSelected());
                toggle.doClick(0);
            });
            assertEquals(1,count.get());
            assertTrue(op.isAlignCoordinates());
            assertTrue(((BinaryOperation)op.clone()).isAlignCoordinates());
            var calc = system(f,g,op);
            var file = directory.resolve("pair.ssproj").toFile();
            ProjectIO.output(file,calc).save();
            var copy = (OperatorSystem)ProjectIO.open(file).getLast();
            assertTrue(((BinaryOperation)copy.getOpList().getFirst()).isAlignCoordinates());
            var expected = reference(op,a,right,w,h,c);
            for (var source : List.of(calc,copy)) {
                Function result = source.getFunction();
                assertEquals(c,result.isZeroCentered());
                assertArrayEquals(expected[0],result.getReal(),1e-9,op.getClass().getSimpleName());
                assertArrayEquals(expected[1],result.getImaginary(),1e-9,op.getClass().getSimpleName());
                if (h > 1) assertImage(result,expected[0],expected[1],w,h,c);
            }
        }
    }

    private static double[][] reference(BinaryOperation op,double[][] a,double[][] b,int w,int h,boolean c) {
        double[][] out = new double[2][w*h];
        for (int k=0;k<w*h;k++) {
            double p = a[0][k], q = a[1][k], r = b[0][k], s = b[1][k];
            if (op instanceof PlusOp) { out[0][k] = p+r; out[1][k] = q+s; }
            else if (op instanceof MinusOp) { out[0][k] = p-r; out[1][k] = q-s; }
            else if (op instanceof TimesOp) { out[0][k] = p*r-q*s; out[1][k] = p*s+q*r; }
            else if (op instanceof DivideOp) {
                if (r!=0 || s!=0) {
                    out[0][k] = (p*r+q*s)/(r*r+s*s);
                    out[1][k] = (q*r-p*s)/(r*r+s*s);
                }
            } else {
                int sign = op instanceof CorrelateOp ? 1 : -1;
                for (int n=0; n<w*h; n++) {
                    int t = index(x(k%w,w,c)+sign*x(n%w,w,c), y(k/w,h,c)+sign*y(n/w,h,c),w,h,c);
                    double u = b[0][n], v = -sign*b[1][n];
                    out[0][k] += a[0][t]*u-a[1][t]*v;
                    out[1][k] += a[0][t]*v+a[1][t]*u;
                }
            }
        }
        return out;
    }

    @Test void alignmentDoesNotTurnAnImageIntoACurve() {
        var curve = function(new double[2][4],4,1,true);
        var raster = image(new double[4],new double[4],2,2,true);
        var op = new PlusOp(null);
        op.setAlignCoordinates(true);
        assertFalse(op.acceptsDimensions(curve,raster));
        assertFalse(op.acceptsDimensions(raster,curve));
    }
}
