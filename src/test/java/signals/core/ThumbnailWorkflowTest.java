package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import javax.swing.SwingUtilities;
import com.sun.media.jai.widget.DisplayJAI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.gui.*;
import signals.gui.plot.FunctionTerm2DThumbnailGraphic;
import signals.operation.SquaredMagnitudeOp;

class ThumbnailWorkflowTest extends MathAuditSupport {
    private Borders borders;
    @BeforeEach void setUp() { borders=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=borders; }

    private static Function2D ramp(int w,int h,boolean center,boolean flip) {
        double[] a=new double[w*h];
        for (int i=0;i<a.length;i++) a[i]=(flip?-1:1)*(i%w-2.5*(i/w));
        return image(a,new double[a.length],w,h,center);
    }

    private static int[] draw(int w,int h,java.util.function.Consumer<Graphics2D> paint) {
        var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        var g=image.createGraphics();
        g.setClip(0,0,w,h);
        try { paint.accept(g); }
        finally { g.dispose(); }
        return ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void editedLargeSignalAndTermUseTheLargePreview(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=ramp(71,37,centered,false);
            var term=new FunctionTerm2DThumbnailGraphic(source.getPartA().getTermsList().getFirst(),71,37,centered);
            var first=draw(256,256,source::paintLargeGraphic);
            assertArrayEquals(first,draw(256,256,term::paintLargeGraphic));
            var changed=ramp(71,37,centered,true);
            source.setPartA(changed.getPartA());
            term.setFunction(changed.getPartA().getTermsList().getFirst(),71,37,centered);
            var last=draw(256,256,changed::paintLargeGraphic);
            assertFalse(Arrays.equals(first,last));
            assertAll(()->assertArrayEquals(last,draw(256,256,source::paintLargeGraphic)),
                    ()->assertArrayEquals(last,draw(256,256,term::paintLargeGraphic)));
        });
    }

    @ParameterizedTest @CsvSource({"false,64,64","true,91,43","false,43,91","false,91,43","true,43,91"})
    void previewFollowsSizeChangesAndPreservesRasterPlacement(boolean centered,int w,int h) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=ramp(w,h,centered,false);
            for (int size:new int[]{160,128,217,128}) {
                var d=new Dimension(size,size);
                var reference=new DisplayJAI(new Function2DThumbnailGraphic(source).getScaledImage(d));
                int[] expected=draw(size,size,reference::paintComponent);
                int[] actual=size==128 ? draw(size,size,source::paintSmallGraphic)
                        : draw(size,size,g->source.paintGraphic(g,size,size));
                assertArrayEquals(expected,actual,"entire raster including margin at "+size);
            }
        });
    }

    @ParameterizedTest @CsvSource({"1,512,true","512,1,true","2,1024,true","1024,2,true",
            "1,512,false","512,1,false","2,1024,false","1024,2,false"})
    void narrowSignalStillHasOneDisplayedPixelOnItsShortAxis(int w,int h,boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=ramp(w,h,centered,false);
            var thumb=new Function2DThumbnailGraphic(source).getScaledImage(new Dimension(128,128));
            assertEquals(Math.max(1,128*w/Math.max(w,h)),thumb.getWidth());
            assertEquals(Math.max(1,128*h/Math.max(w,h)),thumb.getHeight());
            var raster=thumb.getData();
            var values=raster.getSamples(thumb.getMinX(),thumb.getMinY(),thumb.getWidth(),thumb.getHeight(),0,(int[])null);
            for (int i=0;i<values.length;i++) {
                double expected = 255.0 * ((i+.5)/values.length);
                if (h>w) expected = 255-expected;
                assertEquals(expected,values[i],2.0,"sample "+i+" of a thin ramp");
            }
            assertDoesNotThrow(()->draw(128,128,source::paintSmallGraphic));
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void curveShapesFollowTheListWidthAndPublishedEdits(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            double[] a=new double[128],b=new double[128];
            for (int i=0;i<a.length;i++) { a[i]=Math.cos(i*.2); b[i]=Math.sin(i*.1); }
            var source=(Function1D)FunctionFactory.createFunction1D(a,b,centered,"curve");
            var list=new VerticalThumbnailList();
            list.setSelecting(false);
            int[] original=row(list,source,149);
            for (int width:new int[]{149,220,128,149}) {
                var fresh=FunctionFactory.createFunction1D(a,b,centered,"curve");
                assertArrayEquals(row(list,fresh,width),row(list,source,width));
            }
            var swapped=(Function1D)FunctionFactory.createFunction1D(b,a,centered,"curve");
            source.setPartA(swapped.getPartA());
            source.setPartB(swapped.getPartB());
            int[] edited=row(list,source,149);
            assertFalse(Arrays.equals(original,edited));
            assertArrayEquals(row(list,swapped,149),edited);
        });
    }

    @SuppressWarnings("unchecked")
    private static int[] row(VerticalThumbnailList list,ThumbnailProducer value,int width) {
        list.setSize(width,3*width);
        var cell=list.getCellRenderer().getListCellRendererComponent(list,value,0,false,false);
        cell.setSize(cell.getPreferredSize());
        return draw(cell.getWidth(),cell.getHeight(),cell::paint);
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void repeatedRowsReuseTheScaledImageUntilEditedOrResized(boolean linked) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=ramp(120,80,true,false);
            var list=new VerticalThumbnailList();
            list.setSelecting(false);
            var system=unary(source,(SquaredMagnitudeOp)new SquaredMagnitudeOp().getDefaultInstance());
            ThumbnailProducer item=linked?system:source;
            var displayed=linked ? (Function2D)system.getFunction() : source;
            var builds=new java.util.concurrent.atomic.AtomicInteger();
            displayed.thumbnailGraphic=new Function2DThumbnailGraphic(displayed) {
                @Override public javax.media.jai.PlanarImage getScaledImage(Dimension size) {
                    builds.incrementAndGet();
                    return super.getScaledImage(size);
                }
            };
            int[] first=row(list,item,148);
            for(int i=0;i<4;i++)assertArrayEquals(first,row(list,item,148));
            assertEquals(1,builds.get(),"a hover repaint should reuse the same pixels");
            assertEquals(193*193,row(list,item,193).length);
            assertEquals(2,builds.get());
            assertArrayEquals(first,row(list,item,148));
            source.setPartA(ramp(80,120,true,false).getPartA());
            int[] edited=row(list,item,148);
            assertFalse(Arrays.equals(first,edited));
            assertArrayEquals(edited,row(list,item,148));
        });
    }
}
