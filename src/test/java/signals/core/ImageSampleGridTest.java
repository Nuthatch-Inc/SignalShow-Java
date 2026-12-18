package signals.core;

import signals.gui.Borders;
import signals.gui.plot.*;

import static java.awt.event.MouseEvent.*;
import static org.junit.jupiter.api.Assertions.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ImageSampleGridTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=prior; }
    private static class Preview extends ImageCursorGraphic {
        Preview() { super(new Dimension(256,256)); }
        java.util.List<String> labels(boolean vertical) {
            return vertical?plottingMath.getTicksYLabels():plottingMath.getTicksXLabels();
        }

        java.util.List<Integer> locations(boolean vertical) {
            return vertical?plottingMath.getTicksYLocations():plottingMath.getTicksXLocations();
        }

        int pixel(boolean vertical) {
            return locations(vertical).get(labels(vertical).indexOf("0"));
        }

        JPanel canvas() { return imageAxesPanel; }
        double column() { return cursorBoxX.getCenterX(); }
        double row() { return cursorBoxY.getCenterY(); }

        void drag(int id,int button,int x,int y) {
            int mask=id==MOUSE_RELEASED?0:getMaskForButton(button);
            imageAxesPanel.dispatchEvent(new MouseEvent(imageAxesPanel,id,System.currentTimeMillis(),mask,x,y,1,false,
                    id==MOUSE_DRAGGED?NOBUTTON:button));
        }
    }

    @ParameterizedTest @CsvSource({"2,2,true","2,2,false","16,8,true","8,17,true","17,8,true","8,17,false","1,1,true"})
    void ticksAndCursorCrossTheSameLitPixel(int w,int h,boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var p=new Preview();
            try {
                int x=centered?w/2:0, y=centered?h/2:0;
                var data=new double[w*h];
                data[x+(h-1-y)*w]=1;
                p.setImage(data,w,h,centered);
                p.canvas().setSize(p.canvas().getPreferredSize());
                var image=new BufferedImage(316,286,BufferedImage.TYPE_INT_RGB);
                var g=image.createGraphics();
                try { p.canvas().paint(g); } finally { g.dispose(); }
                var sample=new Rectangle(-1,-1,-1,-1);
                for (int i=0;i<256;i++) for(int j=0;j<256;j++)
                    if (image.getRGB(i,j)==Color.WHITE.getRGB()) sample.add(i,j);
                var n=Math.max(w,h);
                int center=centered?n/2:0;
                p.setCursorLocationX(center);
                p.setCursorLocationY(center);
                p.setCursorOn(true);
                double cx=w*h==1?127.5:sample.getCenterX();
                double cy=w*h==1?127.5:sample.getCenterY();
                assertAll(()->assertEquals(cx,p.pixel(false),1,"horizontal tick"),
                        ()->assertEquals(cy,p.pixel(true),1,"vertical tick"),
                        ()->assertEquals(cx,p.column(),1,"x cursor"),
                        ()->assertEquals(cy,p.row(),1,"y cursor"));
                checkAxis(p, w, h, centered);
            } finally { p.deconstruct(); }
        });
    }

    private static void checkAxis(Preview p,int w,int h,boolean centered) {
        for (boolean vertical:new boolean[]{false,true}) {
            int n=vertical?h:w;
            int first=centered?-n/2:0;
            var labels=p.labels(vertical);
            var pixels=p.locations(vertical);
            assertFalse(labels.isEmpty());
            int extent=256*n/Math.max(w,h);
            double border=centered?(256-extent)/2.:0;
            for (int i=0;i<labels.size();i++) {
                int cell=Integer.parseInt(labels.get(i))-first;
                assertTrue(cell>=0 && cell<n,"tick on a padded margin");
                double expected=border+(cell+.5)*extent/n-.5;
                assertEquals(vertical?255-expected:expected,pixels.get(i),.51);
            }
        }
    }

    @Test void pointerReleaseAndSecondaryButtonKeepTheCorrectSample() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var p=new Preview();
            try {
                p.setImage(new double[256],16,16,true);
                p.addMouseListeners();
                p.setCursorLocationX(8);
                p.setCursorLocationY(8);
                p.setCursorOn(true);
                p.drag(MOUSE_PRESSED,BUTTON3,136,10);
                p.drag(MOUSE_DRAGGED,BUTTON3,152,10);
                p.drag(MOUSE_RELEASED,BUTTON3,168,10);
                assertEquals(8,p.getCursorLocationX(),"secondary button");
                p.drag(MOUSE_PRESSED,BUTTON1,136,10);
                p.drag(MOUSE_DRAGGED,BUTTON1,152,10);
                p.drag(MOUSE_RELEASED,BUTTON1,168,10);
                assertEquals(10,p.getCursorLocationX(),"last column");
                p.drag(MOUSE_PRESSED,BUTTON1,10,120);
                p.drag(MOUSE_RELEASED,BUTTON1,10,152);
                assertEquals(6,p.getCursorLocationY(),"last row");
            } finally { p.deconstruct(); }
        });
    }
}
