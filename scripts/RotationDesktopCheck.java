import java.awt.*;
import javax.swing.*;
import javax.media.jai.Interpolation;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;
import signals.operation.RotateOp2D;

public class RotationDesktopCheck extends WaveDesktopCheck {
    static final int W=32,H=16;
    static OperatorSystem2D system() {
        return (OperatorSystem2D)Core.getFunctionList().getSelectedItem();
    }
    static RotateOp2D operation() {return (RotateOp2D)system().getOpList().getFirst();}

    static void full(JComponent c,String name) {
        check(c!=null && c.isShowing() && c.getWidth()>0 && c.getHeight()>0 &&
                c.getVisibleRect().equals(new Rectangle(c.getSize())),name+" clipped");
    }
    static JComboBox<?> option(String name) {
        Core.getFrame().validate();
        var c=visible(Core.getFrame(),JComboBox.class,
                p->name.equals(p.getAccessibleContext().getAccessibleName()));
        full(c,name);
        return c;
    }
    static JRadioButton method(int id) {
        Core.getFrame().validate();
        var radio=visible(Core.getFrame(),JRadioButton.class,c->Integer.toString(id).equals(c.getActionCommand()));
        full(radio,"interpolation "+id);
        return radio;
    }

    static void checkLayout(int width,DataGeneratorSelectorPanel picker) {
        var f=Core.getFrame();
        f.setSize(width,width==800?600:800);
        f.validate();
        var doc=visible(picker,JEditorPane.class,p->true);
        var preview=visible(f,signals.gui.datagenerator.OperationPreviewPanel.class,p->true);
        check(doc!=null && doc.getVisibleRect().width>=140,"room to read");
        check(preview!=null && preview.getVisibleRect().width==preview.getPreferredSize().width,"both image scales");
        var scroller=(JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class,preview);
        check(!scroller.getHorizontalScrollBar().isVisible(),"unnecessary horizontal scroll");
        var bar=scroller.getVerticalScrollBar();
        bar.setValue(bar.getMaximum());
        check(preview.getVisibleRect().getMaxY()==preview.getHeight(),"reach imaginary result");
        bar.setValue(0);
        full(visible(f,ParameterEditor.class,c->"Angle (°)".equals(c.getAccessibleContext().getAccessibleName())),"angle");
        option("Pivot");
        option("Positive angles");
        for(int id:new int[]{Interpolation.INTERP_NEAREST,Interpolation.INTERP_BILINEAR,
                Interpolation.INTERP_BICUBIC,Interpolation.INTERP_BICUBIC_2}) method(id);
        System.out.println("PASS "+width+"px Help, previews, angle, direction, pivot and four interpolation controls");
    }

    // A linear ramp interpolated by a cubic Hermite segment of endpoint slope
    // s has this effective position in each unit cell. The standard kernel
    // reproduces the ramp. The sharper kernel uses twice the endpoint slope.
    static double rampPosition(double x, int mode) {
        if(mode!=Interpolation.INTERP_BICUBIC_2) return x;
        double t=x-Math.floor(x);
        return Math.floor(x)+2*t-3*t*t+2*t*t*t;
    }

    static void verify(double degrees,boolean ccw,int mode) {
        var op=operation();
        check(op.angle==degrees && op.isCounterclockwise()==ccw && op.isSamplePivot() &&
              op.getInterpolation()==mode,"settings reached the calculation");
        Function2D image=(Function2D)system().getFunction();
        check(image!=null && image.getDimensionX()==W && image.getDimensionY()==H,"complete rotated image");
        double[] real=image.getReal(),imag=image.getImaginary();
        double angle=Math.toRadians(ccw?-degrees:degrees);
        int checked=0;
        for(int v=0;v<H;v++) for(int u=0;u<W;u++) {
            int dx=u-W/2,dy=v-H/2;
            double x=W/2+Math.cos(angle)*dx+Math.sin(angle)*dy;
            double y=H/2-Math.sin(angle)*dx+Math.cos(angle)*dy;
            boolean exact=degrees==90;
            if(exact) {x=Math.rint(x);y=Math.rint(y);}
            else if(x<1 || x>=W-2 || y<1 || y>=H-2) continue;
            boolean inside=x>=0 && x<W && y>=0 && y<H;
            x=rampPosition(x,mode);
            y=rampPosition(y,mode);
            double a=inside?7+2*x+3*y:0;
            double b=inside?4-y-5*x:0;
            int k=v*W+u;
            check(Math.abs(real[k]-a)<1e-9 && Math.abs(imag[k]-b)<1e-9,"unexpected ramp at "+u+","+v);
            checked++;
        }
        check(checked>200,"insufficient intact samples");
        System.out.println("PASS "+degrees+"°, CCW="+ccw+", mode="+mode+" and "+checked+" complex samples");
    }

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var frame=Core.getFrame();
            frame.setSize(1280,800);
            double[] real=new double[W*H],imag=new double[W*H];
            for(int k=0;k<W*H;k++) {
                int x=k%W, y=k/W;
                real[k]=7+2*x+3*y;
                imag[k]=4-y-5*x;
            }
            var source=FunctionFactory.createFunction2D(real,imag,true,"ramp",W,H);
            Core.addToMainList(source);
            action("New 2D Mathematical System").doClick(0);
            click("Choose a unary operation");
            frame.validate();
            var picker=visible(frame,DataGeneratorSelectorPanel.class,p->true);
            check(picker!=null,"operation picker");
            picker.displayExactMatch("Rotate");
            picker.selectFirst();
            frame.validate();
            checkLesson(picker,"Pivot");
            for(int width:new int[]{1280,1024,800}) checkLayout(width,picker);
            option("Pivot").setSelectedItem("Center sample");
            option("Positive angles").setSelectedItem("Counterclockwise");
            verify(90,true,Interpolation.INTERP_BILINEAR);
            option("Positive angles").setSelectedItem("Clockwise");
            for(int id:new int[]{Interpolation.INTERP_BICUBIC,Interpolation.INTERP_BICUBIC_2}) {
                method(id).doClick(0);
                for(String degrees:new String[]{"30","-43"}) {
                    enter("Angle",degrees);
                    verify(Double.parseDouble(degrees),false,id);
                }
            }
            var prior=system();
            click("Plot of Result");
            frame.validate();
            String rotation="Rotate [-43°, positive clockwise, Center sample, Bicubic (sharper)](ramp)";
            check(visible(frame,JTextArea.class,t->rotation.equals(t.getText()))!=null,"rotation plot label");
            choose(true,"oblique",-1);
            choose(false,"oblique.ssproj",-1);
            check(rotation.equals(system().getFunction().getLongDescriptor()),"restored rotation label");
            check(system()!=prior && system().getInputList().getFirst()!=source,"independent project");
            verify(-43,false,Interpolation.INTERP_BICUBIC_2);
            click("Edit System");
            frame.validate();
            var expression=visible(frame,signals.gui.HorizontalThumbnailList.class,c->true);
            check(expression!=null,"restored expression");
            check(expression.getSelectedIndex()==4,"project can append after the last parenthesis");
            click("Edit operation");
            check(expression.getSelectedIndex()==1,"selected Rotate");
            check(method(Interpolation.INTERP_BICUBIC_2).isSelected(),"restored choice");
            enter("Angle","90");
            verify(90,false,Interpolation.INTERP_BICUBIC_2);
        });
    }
}
