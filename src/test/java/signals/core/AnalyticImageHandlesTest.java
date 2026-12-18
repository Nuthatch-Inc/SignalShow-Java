package signals.core;

import static java.awt.event.MouseEvent.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;

class AnalyticImageHandlesTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = prior; }

    private static void mouse(Component canvas, int id, int button, int x, int y) {
        int mask = id == MOUSE_RELEASED || button == NOBUTTON ? 0 : getMaskForButton(button);
        canvas.dispatchEvent(new MouseEvent(canvas, id, System.currentTimeMillis(), mask, x, y, 1, false,
                id == MOUSE_DRAGGED ? NOBUTTON : button));
    }

    private static BufferedImage painted(Component canvas) {
        canvas.setSize(canvas.getPreferredSize());
        var image = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        try { canvas.paint(g); } finally { g.dispose(); }
        return image;
    }

    private static Rectangle pixels(BufferedImage image, Color color) {
        var box = new Rectangle(-1,-1,-1,-1);
        for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++) {
            if (image.getRGB(x,y) == color.getRGB()) box.add(x,y);
        }
        assertTrue(box.width >= 0 && box.height >= 0, "no pixels matching " + color);
        return box;
    }

    // Read the guides from the actual Swing rendering, away from intersections.
    private static Point guides(Component canvas) {
        mouse(canvas, MOUSE_ENTERED, NOBUTTON, 0, 0);
        mouse(canvas, MOUSE_MOVED, NOBUTTON, 0, 0);
        var image = painted(canvas);
        int left = 256, top = 256;
        for (int i = 0; i < 256; i++) {
            if (image.getRGB(i,10) == Color.ORANGE.getRGB()) left = Math.min(left,i);
            if (image.getRGB(10,i) == Color.ORANGE.getRGB()) top = Math.min(top,i);
        }
        assertTrue(left < 256 && top < 256);
        return new Point(left + 2, top + 2);
    }

    private static RectApertureFunctionTerm2D rectangle(int x, int y, double width, double height) {
        var term = (RectApertureFunctionTerm2D)new RectApertureFunctionTerm2D().getDefaultInstance();
        term.setCenterX(x); term.setCenterY(y);
        term.setWidth(width); term.setHeight(height);
        return term;
    }

    private static EditAnalyticFunctionTermPanel2D editor(AnalyticFunctionTerm2D term, int w, int h, boolean centered) {
        var panel = new EditAnalyticFunctionTermPanel2D(new GUIEventBroadcaster(), GUIEvent.Descriptor.MODIFIED);
        panel.setIndices(w,h,centered);
        panel.setFunctionTerm(term);
        return panel;
    }

    private static ParameterEditor field(Container panel, String name) {
        for (Component c : panel.getComponents()) {
            if (c instanceof ParameterEditor p && name.concat(": ").equals(p.getAccessibleContext().getAccessibleName())) return p;
            if (c instanceof Container child) {
                var result = field(child,name);
                if (result != null) return result;
            }
        }
        return null;
    }

    @ParameterizedTest
    @CsvSource({"16,8,true","8,16,false","17,8,true","8,17,true","16,9,true","9,16,true"})
    void enlargedGuideCrossesTheLitSampleCenter(int w, int h, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = rectangle(centered ? -2 : 3, centered ? 1 : 4, .4, .4);
            var canvas = editor(term,w,h,centered).getEditor().getComponent(0);
            var sample = pixels(painted(canvas),Color.WHITE);
            var point = guides(canvas);
            assertEquals(sample.getCenterX(),point.x,1);
            assertEquals(sample.getCenterY(),point.y,1);
        });
    }

    @ParameterizedTest @ValueSource(booleans = {true,false})
    void coalescedReleaseUpdatesSpinnersAndAllWeightedSamples(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int x = centered ? -4 : 7, y = centered ? 2 : 5;
            var term = rectangle(x,y,3,2);
            term.setWeightedEdges(true);
            var panel = editor(term,32,16,centered);
            var canvas = panel.getEditor().getComponent(0);
            var p = guides(canvas);
            // Eight screen pixels per sample. Grab slightly off the middle of the line.
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x-1,10);
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+7,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+15,10);
            assertEquals(x+2,term.getCenterX());
            mouse(canvas,MOUSE_PRESSED,BUTTON1,10,p.y);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,10,p.y+8);
            assertEquals(y-1,term.getCenterY());
            p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x+24,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+36,10);
            assertEquals(4.5,term.getWidth());
            mouse(canvas,MOUSE_PRESSED,BUTTON1,10,p.y-16);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,10,p.y-24);
            assertEquals(3,term.getHeight());

            var width = field(panel,"Half-width");
            assertNotNull(width);
            assertEquals(4.5,width.getValue());
            width.setValue(width.getNextValue());
            assertEquals(5.5,term.getWidth());
            double[] expected = new double[32*16];
            for (int row=0; row<16; row++) for (int col=0; col<32; col++) {
                int dx = Math.abs(x(col,32,centered) - (x+2));
                int dy = Math.abs(y(row,16,centered) - (y-1));
                if (dx<=5 && dy<=3) expected[row*32+col] = dy == 3 ? .5 : 1;
            }
            assertArrayEquals(expected,term.create(32,16,centered));
        });
    }

    @ParameterizedTest @ValueSource(ints={BUTTON2,BUTTON3})
    void secondaryButtonsCannotMoveOrFinishAPrimaryDrag(int button) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = rectangle(-2,1,3,2);
            var canvas = editor(term,16,8,true).getEditor().getComponent(0);
            var p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,button,p.x,10);
            mouse(canvas,MOUSE_DRAGGED,button,p.x+16,10);
            mouse(canvas,MOUSE_RELEASED,button,p.x+16,10);
            assertEquals(-2,term.getCenterX());
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x,10);
            mouse(canvas,MOUSE_RELEASED,button,p.x+16,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x-16,10);
            assertEquals(-3,term.getCenterX());
        });
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void gestureCannotEditReplacementTermOrGrid(boolean replaceTerm) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = rectangle(-2,1,3,2);
            var panel = editor(term,16,8,true);
            var canvas = panel.getEditor().getComponent(0);
            var p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x,10);
            if (replaceTerm) {
                term = rectangle(-2,1,1,1);
                panel.setFunctionTerm(term);
            } else panel.setIndices(16,8,false);
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+16,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+16,10);
            assertEquals(-2,term.getCenterX());
        });
    }

    @ParameterizedTest @CsvSource({"5,3,true","6,4,true","5,3,false","6,4,false"})
    void sampledImageMovesInWholePixelsAndKeepsFullDimensions(int w, int h, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] samples = new double[w*h];
            for (int i=0; i<samples.length; i++) samples[i] = i+1;
            var source = image(samples,new double[w*h],w,h,centered);
            var term = (DataFunctionTerm2D)source.getPartA().getTermsList().getFirst();
            int x = centered ? -4 : 12, y = centered ? -1 : 7;
            term.setCenterX(x); term.setCenterY(y);
            var panel = new EditImageFunctionTermPanel(new GUIEventBroadcaster(),GUIEvent.Descriptor.MODIFIED);
            panel.setIndices(32,16,centered);
            panel.setFunctionTerm(term);
            var view = (InteractiveFunctionTerm2DDisplay)panel.getEditor().getComponent(1);
            var canvas = view.getComponent(0);
            var p = guides(canvas);
            // Center the handles on the entire odd or even footprint.
            assertEquals((12-w/2)*8 + w*4 - .5,p.x,1);
            assertEquals((centered ? 192 : 256)-(7-h/2)*8 - h*4 - .5,p.y,1);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x-11,10);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,10,p.y);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,10,p.y-10);
            assertEquals(x-1,term.getCenterX());
            assertEquals(y+1,term.getCenterY());
            double[] expected = new double[32*16];
            for (int r=0; r<h; r++) {
                int row = 16-(8-h/2)-h+r;
                System.arraycopy(samples,r*w,expected,row*32+11-w/2,w);
            }
            assertArrayEquals(expected,term.create(32,16,centered));
            p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x+w*4,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+w*4+4,10);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,10,p.y-h*4);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,10,p.y-h*4-8);
            assertEquals(w+1,term.getWidth());
            assertEquals(h+2,term.getHeight());
            assertArrayEquals(samples,term.getOriginalData());
        });
    }

    @Test void nearbyWidthGuideAdjustsTheWidthInsteadOfTheCenter() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = rectangle(0,0,1,4);
            var canvas = editor(term,128,64,true).getEditor().getComponent(0);
            var p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x+2,10);
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+10,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+10,10);
            assertEquals(0,term.getCenterX());
            assertEquals(5,term.getWidth());
        });
    }

    @Test void clicksPopupsAndRepeatedPixelsCannotRecomputeTheImage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var term = new RectApertureFunctionTerm2D(new RectApertureFunctionTerm2D().getDefaultParamBlock()) {
                int evaluations;
                @Override public double[] create(int width, int height, boolean centered) {
                    evaluations++;
                    return super.create(width,height,centered);
                }
            };
            term.setCenterX(-.125);
            var canvas = editor(term,64,32,true).getEditor().getComponent(0);
            var p = guides(canvas);
            canvas.dispatchEvent(new MouseEvent(canvas,MOUSE_PRESSED,0,BUTTON1_DOWN_MASK,p.x,10,1,true,BUTTON1));
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+8,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+8,10);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x,18);
            assertEquals(-.125,term.getCenterX());
            assertEquals(1,term.evaluations);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x,10);
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+2,10);
            mouse(canvas,MOUSE_DRAGGED,BUTTON1,p.x+2,15);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+2,15);
            assertEquals(.375,term.getCenterX());
            assertEquals(2,term.evaluations);
        });
    }

    @ParameterizedTest @CsvSource({"true,true","true,false","false,true","false,false"})
    void circularAndAnnularGuidesChangeRadiiOnPortraitGrids(boolean ring, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AnalyticFunctionTerm2D prototype = ring ? new CassegrainFunctionTerm2D() : new CylinderFunctionTerm2D();
            var term = (AnalyticFunctionTerm2D)prototype.getDefaultInstance();
            term.setCenterX(centered ? -1 : 7);
            term.setCenterY(centered ? 3 : 19);
            term.setWidth(4);
            if (ring) term.setHeight(2);
            var canvas = editor(term,16,32,centered).getEditor().getComponent(0);
            var p = guides(canvas);
            mouse(canvas,MOUSE_PRESSED,BUTTON1,p.x+32,10);
            mouse(canvas,MOUSE_RELEASED,BUTTON1,p.x+44,10);
            assertEquals(5.5,term.getWidth());
            if (ring) {
                mouse(canvas,MOUSE_PRESSED,BUTTON1,10,p.y-16);
                mouse(canvas,MOUSE_RELEASED,BUTTON1,10,p.y-20);
                assertEquals(2.5,term.getHeight());
            }
            double[] expected = new double[16*32];
            for (int row=0; row<32; row++) for (int col=0; col<16; col++) {
                int dx = col-7, dy = 12-row;
                int d2 = dx*dx+dy*dy;
                if (d2<=30.25 && (!ring || d2>=6.25)) expected[row*16+col] = 1;
            }
            assertArrayEquals(expected,term.create(16,32,centered));
        });
    }
}
