import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.*;
import signals.gui.plot.*;

/** Checks ordinary equation access and released views in one temporary test window. */
public class OverviewDesktopCheck extends ImageDesktopCheck {
    static Function1D mixture(int size) {
        var terms=new ArrayList<FunctionTerm1D>();
        int[] tokens=new int[2*size-1];
        for(int i=0;i<size;i++) {
            var term=(GaussianFunctionTerm1D)new GaussianFunctionTerm1D().getDefaultInstance();
            term.setCenter(8*i-64);
            term.setWidth(2+i*.25);
            term.setAmplitude((i%2==0?1:-1)*(i+1)*.25);
            terms.add(term);
            tokens[2*i]=CombineTermsRule.FUNCTION_TERM;
            if(i>0) tokens[2*i-1]=CombineTermsRule.ADD;
        }
        var re=new FunctionPart1D(terms,new CombineTermsRule(tokens));
        var zero=new ArrayList<FunctionTerm1D>();
        zero.add((FunctionTerm1D)new ZeroFunctionTerm1D().getDefaultInstance());
        var im=new FunctionPart1D(zero,CombineTermsRule.getDefaultRule());
        return new RealImagFunction1D(re,im,"Mixture",256,true);
    }

    static void settle() {
        var loop=Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        var timer=new javax.swing.Timer(80,event->loop.exit());
        timer.setRepeats(false);
        timer.start();
        loop.enter();
    }

    static void inspect(Function source, int width) throws Exception {
        Core.getFrame().setSize(width,width==800?600:800);
        var real=source.getReal().clone();
        var imaginary=source.getImaginary().clone();
        Core.addToMainList(source);
        click("Plot");
        var frame=Core.getFrame();
        frame.validate();
        settle();
        var panel=(FunctionOverviewPanel) Core.getGUI().getContent();
        JTextArea equation=field(panel,"equationArea");
        DisplayCursorPanel[] small=field(panel,"plots");
        DisplayCursorPanel big=field(panel,"largePlotPanel");
        var last=equation.modelToView2D(equation.getText().length()).getBounds();
        var scroll=(JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class,equation);
        boolean end=equation.getVisibleRect().contains(last);
        System.out.println("width="+width+" length="+equation.getText().length()+" last y="+last.y+
                " visible="+equation.getVisibleRect()+" end="+end+" scroll="+(scroll!=null)+" focus="+equation.isFocusable());
        check(equation.isFocusable() && !equation.isEditable(),"read-only, focusable");
        check(equation.getText().equals(source.getLongDescriptor()),"complete equation");
        check(equation.getCaretPosition()==0 && equation.getVisibleRect().y==0,"starts at first term");
        if (!end) {
            check(scroll!=null && scroll.getVerticalScrollBar().isVisible(),"vertical scroll bar available");
            equation.requestFocusInWindow();
            settle();
            var jump=equation.getActionMap().get(javax.swing.text.DefaultEditorKit.endAction);
            check(jump!=null && jump.isEnabled(),"end action");
            jump.actionPerformed(new java.awt.event.ActionEvent(equation,0,"end"));
            settle();
            System.out.println("after End="+equation.getVisibleRect()+" last="+last+" caret="+equation.getCaretPosition());
            check(equation.getVisibleRect().contains(last), "last term in view");
            equation.selectAll();
            check(source.getLongDescriptor().equals(equation.getSelectedText()),"all terms selectable");
        }
        small[2].dispatchEvent(new MouseEvent(small[2],MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,10,10,1,false));
        frame.validate();
        check(big.isShowing(),"magnitude opened");
        click("Histogram");
        var arrays=new IdentityHashMap<double[],Boolean>();
        int bound=0;
        var views=new ArrayList<DisplayCursorPanel>(Arrays.asList(small));
        views.add(big);
        for(var v:views) {
            if (v instanceof ImageCursorPanel image) {
                Object graphic=field(image,"graphic");
                double[] data=field(graphic,"data");
                if (data!=null) arrays.put(data,true);
                if (field(image,"sourceData")!=null) bound++;
            } else {
                var plot=(PlotCursorPanel)v;
                for(var seq:plot.getGraphic().getDataSequences()) arrays.put(seq.getYData(),true);
                if(!((java.util.List<?>)field(plot,"sourceData")).isEmpty()) bound++;
            }
        }
        long bytes=arrays.keySet().stream().mapToLong(a->8L*a.length).sum();
        System.out.println("old panel children="+panel.getComponentCount()+" function="+(field(panel,"function")!=null)+
                " views with source="+bound+" distinct bytes="+bytes);
        check(panel.getComponentCount()==0 && field(panel,"function")==null,"old view released");
        check(bound==0 && bytes==0,"old children released");
        var histogram=(HistogramCursorPanel)Core.getGUI().getContent();
        if (source instanceof Function2D) {
            click("Profiles");
            var profile=(ProfilePlot)Core.getGUI().getContent();
            click("Plot");
            check(field(profile,"function2D")==null,"profile source released");
            check(field(field(profile,"graphic"),"data")==null,"profile pixels released");
            PlotCursorPanel curve=field(profile,"plotPanel");
            check(curve.getGraphic().getDataSequences().isEmpty(),"profile samples released");
        } else click("Plot");
        check(field(histogram,"rawDataR")==null && field(histogram,"rawDataI")==null,"histogram input released");
        check(histogram.getGraphic().getDataSequences().isEmpty(),"histogram counts released");
        check(field(Core.getGUI().getContent(),"function")==source,"reopened original source");
        check(Arrays.equals(real,source.getReal()) && Arrays.equals(imaginary,source.getImaginary()),"source unaffected");
        Core.removeSelectedFromMainList();
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            for(int width:new int[]{800,1280}) {
                inspect(mixture(1),width);
                inspect(mixture(16),width);
            }
            inspect(ramp(1024,512),1280);
        });
    }
}
