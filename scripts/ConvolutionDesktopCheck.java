import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import javax.swing.*;
import signals.core.*;
import signals.demo.*;
import signals.functionterm.CosineFunctionTerm1D;
import signals.gui.VerticalThumbnailList;
import signals.gui.plot.Function1DTabPanel;
import signals.gui.plot.ImageDisplayPanel;

public class ConvolutionDesktopCheck extends WaveDesktopCheck {
    static Function impulse(int w,int h,String name) {
        var r = new double[w*h];
        r[w*h/2] = 1;
        return h==1 ? FunctionFactory.createFunction1D(r,new double[w],true,name)
                : FunctionFactory.createFunction2D(r,new double[w*h],true,name,w,h);
    }
    static void pick(VerticalThumbnailList list, Function value) {
        for (int k=0;k<list.getListSize();k++) {
            if (list.getItemAt(k)==value) {
                list.setSelectedIndex(k);
                return;
            }
        }
        throw new AssertionError("missing signal "+value.getCompactDescriptor());
    }
    static AbstractButton choice(Container root,String label) {
        var item = visible(root,AbstractButton.class,b->label.equals(b.getText())||label.equals(b.getToolTipText()));
        check(item!=null,"missing button "+label);
        return item;
    }
    static void note(Container root,String fragment) {
        var label = visible(root,JLabel.class,l->l.getText()!=null && l.getText().contains(fragment));
        check(label!=null,"missing "+fragment);
        check(label.getVisibleRect().width>=label.getPreferredSize().width,"clipped "+fragment);
    }
    static void open(boolean image,boolean correlation,Function input,Function filter,Function mismatch) {
        Throwable[] problem = {null};
        long deadline=System.nanoTime()+4_000_000_000L;
        var timer = new Timer(30,event->{
            for (var w:Window.getWindows()) if (w instanceof ConvolveDemoSetup dialog && dialog.isShowing()) {
                ((Timer)event.getSource()).stop();
                try {
                    var first=visible(dialog,VerticalThumbnailList.class,c->"Input".equals(c.getAccessibleContext().getAccessibleName()));
                    var second=visible(dialog,VerticalThumbnailList.class,c->"Filter or reference".equals(c.getAccessibleContext().getAccessibleName()));
                    check(first!=null && second!=null && first!=second,"two named lists");
                    var ok=choice(dialog,"OK");
                    pick(first,input);
                    pick(second,mismatch);
                    check(!ok.isEnabled(),"unequal shapes blocked");
                    note(dialog,"Match the sizes");
                    if (correlation) choice(dialog,"Correlation").doClick(0);
                    var normalize=choice(dialog,"Normalize Filter/Reference");
                    check(normalize.isSelected() && choice(dialog,"Wrap Around").isSelected(),"defaults");
                    if (image) normalize.doClick(0);
                    pick(second,filter);
                    if (!image) note(dialog,"stay unscaled");
                    check(ok.isEnabled(),"matching shapes accepted");
                    ok.doClick(0);
                } catch(Throwable t){problem[0]=t;dialog.dispose();}
                return;
            }
            if (System.nanoTime()>deadline) throw new AssertionError("Demo dialog did not appear");
        });
        timer.start();
        try { action((image ? "2D" : "1D")+" Convolution Demo").doClick(0); }
        finally { timer.stop(); }
        if (problem[0]!=null) throw new AssertionError(problem[0]);
    }
    static void geometry(Component child){
        if (!child.isShowing()) return;
        if (child instanceof JComponent c && (c instanceof AbstractButton || c instanceof ImageDisplayPanel ||
                c instanceof Function1DTabPanel || c instanceof AnimatedPane)) {
            var r=c.getVisibleRect();
            check(r.width==c.getWidth() && r.height==c.getHeight() && r.height>0,
                    "clipped "+c.getClass().getSimpleName()+" "+c.getAccessibleContext().getAccessibleName());
        }
        if(child instanceof Container container) for(var c:container.getComponents())geometry(c);
    }
    static Function marker() {
        double[] real=new double[63],imag=new double[63];
        real[31]=1; imag[31]=-2;
        return FunctionFactory.createFunction2D(real,imag,true,"Second",9,7);
    }

    static void resize(JFrame frame,int width,int height) {
        frame.setSize(width,height);
        var loop=java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long deadline=System.nanoTime()+2_000_000_000L;
        var timer=new Timer(20,event->{
            if (frame.getWidth()==width && frame.getHeight()==height || System.nanoTime()>deadline) loop.exit();
        });
        timer.start();
        try { loop.enter(); } finally { timer.stop(); }
        frame.validate();
        check(frame.getWidth()==width && frame.getHeight()==height,"requested window size");
    }
    static void example(boolean image,boolean correlation) {
        var frame=Core.getFrame();
        resize(frame,800,600);
        Function a=image ? impulse(9,7,"First") : impulse(32,1,"First");
        Function b=image ? marker() : FunctionFactory.createFunction1D(
                (CosineFunctionTerm1D)new CosineFunctionTerm1D().getDefaultInstance(),32,true,"Cosine");
        Function shortOne=image ? impulse(7,9,"Other") : impulse(16,1,"Other");
        Core.addToMainList(a);
        Core.addToMainList(b);
        Core.addToMainList(shortOne);
        open(image,correlation,a,b,shortOne);
        frame.validate();
        var model=(ConvolutionModel)Core.getFunctionList().getSelectedItem();
        var pane=visible(frame,AnimatedPane.class,c->c instanceof Convolve2D || c instanceof Convolve1D);
        check(pane!=null,"demo appeared");
        String name=correlation ? "Correlation" : "Convolution";
        check(model.getCompactDescriptor().equals(name+" Demo"),"library label");
        if (!image) note(pane,"stay unscaled");
        geometry(pane);
        var copy=choice(pane,"Copy Result to Library");
        check(!copy.isEnabled(),"nothing to copy yet");
        if (image) {
            choice(pane,"Show Imaginary").doClick(0);
            check(choice(pane,"Show Imaginary").isSelected(),"imaginary plot");
            resize(frame,1230,810);
            geometry(pane);
            resize(frame,800,600);
            geometry(pane);
        }
        choice(pane,"Next step").doClick(0);
        choice(pane,"Next step").doClick(0);
        choice(pane,"Next step").doClick(0);
        check("Copy Partial Result".equals(copy.getText()) && copy.isEnabled(),"partial result");
        choice(pane,"Return to start").doClick(0);
        check(pane.firstStep() && !copy.isEnabled(),"restart clears result");
        choice(pane,"Play").doClick(0);
        for(int i=0;i<4;i++) choice(pane,"Faster").doClick(0);
        choice(pane,"Pause").doClick(0);
        choice(pane,"Play").doClick(0);
        check(!choice(pane,"Faster").isEnabled(),"resume at speed limit");
        choice(pane,"Finish calculation").doClick(0);
        check(pane.lastStep() && !choice(pane,"Pause").isEnabled(),"stopped at end");
        frame.validate();
        geometry(pane);
        check(copy.isEnabled() && copy.getText().equals("Copy Result to Library"),"copy complete");
        copy.doClick(0);
        var result=(Function)Core.getFunctionList().getSelectedItem();
        check(result.getLongDescriptor().contains(name),"copy label");
        check(result.getReal().length==(image ? 63 : 32),"result size");
        for(int k=0;k<result.getReal().length;k++) {
            double real=image ? (k==31 ? 1 : 0) : Math.cos(Math.PI*(k-16)/16);
            double imaginary=image && k==31 ? (correlation ? 2 : -2) : 0;
            check(Math.abs(real-result.getReal()[k])<1e-10 && Math.abs(imaginary-result.getImaginary()[k])<1e-10,
                    "copied channel at "+k);
        }
        System.out.println("PASS "+(image?"2D ":"1D ")+name+" mismatch, controls, completion and copy");
    }
    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            example(false,false);
            example(false,true);
            example(true,false);
            example(true,true);
        });
    }
}
