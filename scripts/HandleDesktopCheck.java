import static java.awt.event.MouseEvent.*;
import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import javax.swing.*;
import java.awt.Rectangle;
import signals.core.*;
import signals.functionterm.RectApertureFunctionTerm2D;
import signals.gui.datagenerator.*;

/** Exercise the actual 2D editor with component-local events in a disposable window. */
public class HandleDesktopCheck extends WaveDesktopCheck {
    static void full(JComponent c,String name) {
        check(c!=null && c.isShowing() && c.getWidth()>0 && c.getHeight()>0 &&
                c.getVisibleRect().equals(new Rectangle(c.getSize())),name+" clipped");
    }

    static void mouse(Component c, int id, int x, int y, boolean popup) {
        int mask = id == MOUSE_PRESSED || id == MOUSE_DRAGGED ? BUTTON1_DOWN_MASK : 0;
        int button = id == MOUSE_PRESSED || id == MOUSE_RELEASED ? BUTTON1 : NOBUTTON;
        c.dispatchEvent(new MouseEvent(c,id,System.currentTimeMillis(),mask,x,y,1,popup,button));
    }

    static void verify(Function2D f, double x, double y) {
        check(f.getDimensionX()==32 && f.getDimensionY()==16 && f.isZeroCentered(), "centered rectangle");
        var term = (RectApertureFunctionTerm2D)f.getPartA().getTermsList().getFirst();
        check(term.getCenterX()==x && term.getCenterY()==y, "center " + x + ", " + y);
        double[] real=f.getReal(), imag=f.getImaginary();
        for (int row=0;row<16;row++) for (int col=0;col<32;col++) {
            int i=row*32+col;
            boolean inside = Math.abs(col-16-x)<=3 && Math.abs(7-row-y)<=2;
            check(real[i]==(inside ? 1 : 0) && imag[i]==0, "sample " + i + " at center " + x + ", " + y);
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            var sizes = Arrays.asList(options.getAvailableDimensions());
            options.setDimensionXIndex2D(sizes.indexOf(32));
            options.setDimensionYIndex2D(sizes.indexOf(16));
            options.setZeroCentered2D(true);
            action("New 2D Function from Real and Imaginary Parts").doClick(0);
            click("Aperture");
            Core.getFrame().validate();
            var picker = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, c -> true);
            check(picker!=null, "aperture picker");
            picker.displayExactMatch("Rect Aperture");
            picker.selectFirst();
            checkLesson(picker, "Half-width");
            enter("X-Center","-4");
            enter("Y-Center","2");
            enter("Half-width","3");
            enter("Half-height","2");
            var list = Core.getFunctionList();
            var f = (Function2D)list.getSelectedItem();
            verify(f,-4,2);
            var view = visible(Core.getFrame(),InteractiveFunctionTerm2DDisplay.class,c -> true);
            check(view!=null, "interactive preview");
            var c=(JComponent)view.getComponent(0);
            for (int width:new int[]{800,1024,1280}) {
                Core.getFrame().setSize(width,width==800?600:800);
                Core.getFrame().validate();
                full(c,"image axes");
                full(view,"preview");
                for (String title:new String[]{"Amplitude","X-Center","Y-Center","Half-width","Half-height"})
                    full(visible(Core.getFrame(),signals.gui.ParameterEditor.class,
                        p->String.valueOf(p.getAccessibleContext().getAccessibleName()).startsWith(title)),title);
                full(visible(Core.getFrame(),JComboBox.class,
                    p->"Edge weight".equals(p.getAccessibleContext().getAccessibleName())),"edge weight");
                int side=c.getWidth()-signals.gui.plot.ImageDisplayPanel.AXIS_BAR_WIDTH;
                double scale=side/32.;
                check(width==800?side<256:side==256,"image size");
                int x=(int)Math.round(12.5*scale-.5);
                mouse(c,MOUSE_ENTERED,x,18,false);
                mouse(c,MOUSE_PRESSED,x,18,false);
                mouse(c,MOUSE_RELEASED,x+12,18,false);
                verify(f,-4+12/scale,2);
                enter("X-Center","-4");
                verify(f,-4,2);
                System.out.println("PASS "+width+"px aperture, "+side+"px preview and every control");
            }
            check(c.isShowing() && c.getWidth()>=256 && c.getHeight()>=256, "image axes");

            // Eight screen pixels per sample. The centered image starts 64 pixels below the top.
            mouse(c,MOUSE_ENTERED,100,150,false);
            mouse(c,MOUSE_PRESSED,100,150,true);
            mouse(c,MOUSE_DRAGGED,108,150,false);
            mouse(c,MOUSE_RELEASED,116,150,false);
            verify(f,-4,2);
            mouse(c,MOUSE_PRESSED,100,150,false);
            mouse(c,MOUSE_DRAGGED,108,150,false);
            verify(f,-3,2);
            mouse(c,MOUSE_RELEASED,116,150,false);
            verify(f,-2,2);
            mouse(c,MOUSE_PRESSED,72,108,false);
            mouse(c,MOUSE_RELEASED,72,132,false);
            verify(f,-2,-1);
            click("Plot");
            choose(true,"handles",-1);
            choose(false,"handles.ssproj",-1);
            var reopened = (Function2D)list.getSelectedItem();
            check(reopened!=f,"fresh source");
            verify(reopened,-2,-1);
            System.out.println("PASS 2D aperture picker, popup, both release coordinates, 512 complex samples and project reopen");
        });
    }
}
