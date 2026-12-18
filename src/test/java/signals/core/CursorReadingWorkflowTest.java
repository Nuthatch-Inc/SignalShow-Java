package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Dimension;
import java.util.Arrays;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.core.Constants.Part;
import signals.gui.Borders;
import signals.gui.plot.*;

class CursorReadingWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=prior; }

    static class Pixels extends ImageCursorPanel {
        Pixels() { super(new Dimension(256,256)); showToolBar(); }
        String reading() { return ((JLabel)titleBar.getComponent(0)).getText(); }
        void click(int button) { ((JButton)toolBar.getComponent(button)).doClick(0); }
        JPanel bar() { return toolBar; }
    }
    static class Curve extends PlotCursorPanel {
        Curve() { super(new Dimension(640,320)); showToolBar(); }
        JLabel label() { return (JLabel)titleBar.getComponent(0); }
        JPanel bar() { return toolBar; }
    }
    static class Bins extends HistogramCursorPanel {
        Bins() { super(new Dimension(640,320)); showToolBar(); }
        JLabel label() { return (JLabel)titleBar.getComponent(0); }
    }

    private void checkPixel(Pixels view,int x,int y,int w,int h,boolean centered) {
        int c=x-(centered?w/2:0), b=y-(centered?h/2:0);
        String expected="("+c+".0, "+b+".0 ): "+((h-1-y)*w+x+1);
        assertTrue(view.reading().endsWith(expected),view.reading()+" expected "+expected);
    }

    @ParameterizedTest @CsvSource({"16,32,true","32,16,true","16,32,false","32,16,false","8,17,true","17,8,true","9,16,true","16,9,true","17,8,false"})
    void imageAndKeysStayInsideTheSourceRectangle(int w,int h,boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            double[] samples=new double[w*h];
            Arrays.setAll(samples,i->i+1);
            var source=image(samples,new double[w*h],w,h,centered);
            assertArrayEquals(samples,source.getReal());
            var view=new Pixels();
            try {
                view.setImage(new SourceData2D(source,Part.REAL_PART));
                view.click(0);
                checkPixel(view,w/2,h/2,w,h,centered);
                int n=Math.max(w,h);
                int ox=centered?n/2-w/2:0, oy=centered?n/2-h/2:0;
                for (int y=0;y<h;y++) {
                    view.setCursorLocationY(oy+y+.25);
                    for(int x=0;x<w;x++) {
                        view.setCursorLocationX(ox+x+.75);
                        checkPixel(view,x,y,w,h,centered);
                    }
                }
                view.setCursorLocationX(0);
                view.setCursorLocationY(0);
                checkPixel(view,0,0,w,h,centered);
                view.click(1); view.click(4);
                checkPixel(view,0,0,w,h,centered);
                view.setCursorLocationX(n-1);
                view.setCursorLocationY(n-1);
                checkPixel(view,w-1,h-1,w,h,centered);
                view.click(2); view.click(3);
                checkPixel(view,w-1,h-1,w,h,centered);
                view.click(1); view.click(4);
                checkPixel(view,w-2,h-2,w,h,centered);
            } finally { view.deconstruct(); }
        });
    }

    @Test void paddedSideCannotReadFromAnAdjacentRow() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            double[] samples=new double[512];
            Arrays.setAll(samples,i->i+1);
            var view=new Pixels();
            try {
                view.setImage(new SourceData2D(image(samples,new double[512],16,32,true),Part.REAL_PART));
                view.click(0);
                view.setCursorLocationX(7);
                checkPixel(view,0,16,16,32,true);
            } finally { view.deconstruct(); }
        });
    }

    @Test void cursorButtonsHaveUsableNames() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var image=new Pixels();
            try {
                for (JPanel toolbar:new JPanel[]{new Curve().bar(),image.bar()})
                    for (var c:toolbar.getComponents()) if (c instanceof JButton button) {
                        String name=button.getAccessibleContext().getAccessibleName();
                        assertNotNull(name);
                        assertFalse(name.isBlank());
                        assertEquals(name,button.getToolTipText());
                    }
            } finally {image.deconstruct();}
        });
    }

    @Test void aTinyNonzeroPeakIsReadableAndTheCursorSnapsToTheNearestSample() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            double[] samples=new double[32]; samples[16]=.0004007168458781362;
            var curve=new Curve();
            var source=FunctionFactory.createFunction1D(samples,new double[32],true,"peak");
            curve.addPlot(new SourceData1D(source,Part.REAL_PART));
            curve.cursorActionCode();
            assertFalse(curve.label().getText().endsWith(", 0)"),curve.label().getText());
            assertTrue(curve.label().getToolTipText().contains("0.0004007168458781362"));
            curve.setCursorLocation(.98);
            assertEquals(1,curve.getGraphic().getCursorLocation());
            assertTrue(curve.label().getText().endsWith("(1, 0)"));
            curve.moveLeft();
            assertEquals(0,curve.getGraphic().getCursorLocation());
            curve.setCursorLocation(16);
            assertEquals(15,curve.getGraphic().getCursorLocation());
            curve.removeAll();
            curve.addPlot(new SourceData1D(FunctionFactory.createFunction1D(new double[8],new double[8],true,"short"),Part.REAL_PART));
            curve.cursorActionCode();
            assertEquals(0,curve.getGraphic().getCursorLocation());
        });
    }

    @Test void overlaidCurvesReadTheSamePhysicalCoordinate() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var curve=new Curve();
            var a=new double[32]; var b=new double[16];
            Arrays.setAll(a,i->i+1);
            Arrays.setAll(b,i->100+i);
            curve.addPlot(new SourceData1D(FunctionFactory.createFunction1D(a,new double[32],true,"first"),Part.REAL_PART));
            curve.addPlot(new SourceData1D(FunctionFactory.createFunction1D(b,new double[16],false,"second"),Part.REAL_PART));
            curve.cursorActionCode();
            assertTrue(curve.label().getText().endsWith("(8, 25)"),curve.label().getText());
            curve.setCursorLocation(0);
            assertTrue(curve.label().getText().endsWith("(0, 17)"),curve.label().getText());
        });
    }

    @Test void phaseReadingAndItsCoordinatesAreBalanced() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var view=new Pixels();
            double[] y=new double[256];
            Arrays.fill(y,1.);
            try {
                view.setImage(new SourceData2D(image(new double[256],y,16,16,true),Part.PHASE));
                view.click(0);
                assertTrue(view.reading().endsWith("0.5π"),view.reading());
            } finally {view.deconstruct();}
        });
    }

    @ParameterizedTest @CsvSource({"0.0","-1.0","0.00004"})
    void constantHistogramHasAVisibleBarAndAllSamples(double level) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var bins=new Bins();
            double[] values=new double[32];
            Arrays.fill(values,level);
            bins.setPlot(FunctionFactory.createFunction1D(values,new double[32],true,"flat"));
            bins.cursorActionCode();
            bins.setCursorLocation(level);
            double[] x=bins.getGraphic().getDataSequences().getFirst().getXData();
            assertTrue(x[1]>x[0]);
            assertTrue(bins.label().getText().endsWith(", 32)"),bins.label().getText());
        });
    }

    @Test void histogramRightEdgeAndBinCountChangeWhileTheCursorIsOn() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            double[] samples=new double[32];
            Arrays.setAll(samples,i->i==31?30:i);
            var bins=new Bins();
            bins.setPlot(FunctionFactory.createFunction1D(samples,new double[32],true,"ramp"));
            bins.cursorActionCode();
            bins.setCursorLocation(30);
            assertEquals(29.5,bins.getGraphic().getCursorLocation());
            assertTrue(bins.label().getText().endsWith(", 3)"),bins.label().getText());
            bins.parameterChanged(0,"3");
            assertEquals(25,bins.getGraphic().getCursorLocation());
            assertTrue(bins.label().getText().endsWith(", 12)"),bins.label().getText());
            bins.moveLeft();
            assertEquals(15,bins.getGraphic().getCursorLocation());
        });
    }
}
