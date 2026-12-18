import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.PoissonNoiseFunctionTerm1D;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;

/** Drives the two noise tabs in one isolated window. Uses only component-local events. */
public class NoiseDesktopCheck extends WaveDesktopCheck {
    static JTabbedPane tabs() {
        Core.getFrame().validate();
        var tabs=visible(Core.getFrame(),JTabbedPane.class,c->c.indexOfTab("Histogram")>=0 && c.indexOfTab("Data")>=0);
        check(tabs!=null,"noise tabs");
        return tabs;
    }

    static AnalyticInteractivePlot plot(String tab) {
        var tabs=tabs();
        tabs.setSelectedIndex(tabs.indexOfTab(tab));
        Core.getFrame().validate();
        var plot=(AnalyticInteractivePlot)tabs.getSelectedComponent();
        check(plot.isShowing() && plot.getWidth()>0,"visible "+tab);
        var image=new BufferedImage(plot.getWidth(),plot.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        try { plot.paint(g); } finally { g.dispose(); }
        return plot;
    }

    static void counts(Function1D f,double mean) throws Exception {
        var view=plot("Histogram");
        AnalyticInteractivePlot.AnalyticInteractivePlotGraphic graph=ImageDesktopCheck.field(view,"graphic");
        double[] data=ImageDesktopCheck.field(graph,"data");
        double[] bins=ImageDesktopCheck.field(graph,"indices");
        double[] expected=new double[data.length];
        var m=graph.getPlottingMath();
        check(m.getXWindowMin()<=bins[0] && m.getXWindowMax()>=bins[bins.length-1]+1,"outer bars");
        check(m.getYWindowMin()<=0 && m.getYWindowMax()>=Arrays.stream(data).max().orElseThrow(),"full heights");
        check(m.getXWindowMin()<=mean && m.getXWindowMax()>=mean,"mean guide");
        for(double value:f.getReal()) {
            check(value>=0 && value==Math.floor(value),"whole counts");
            int bin=(int)(value-bins[0]);
            check(bins[bin]+.5==value,"centered bar");
            expected[bin]++;
        }
        check(Arrays.equals(expected,data),"bar counts");
        if(mean==0) {
            check(data.length==1 && data[0]==128,"one bar for 128 zeros");
            java.util.List<Shape> shapes=ImageDesktopCheck.field(graph,"largeShapeList");
            var bar=shapes.getLast().getBounds2D();
            check(bar.getWidth()>200 && bar.getHeight()>200 && bar.getMaxX()<=view.getWidth(),"visible single bar");
        }
    }

    static void drag(Function1D f,String tab,boolean negative) throws Exception {
        var view=plot(tab);
        boolean histogram=view instanceof HistogramInteractivePlot;
        AnalyticInteractivePlot.AnalyticInteractivePlotGraphic graph=ImageDesktopCheck.field(view,"graphic");
        var math=graph.getPlottingMath();
        var term=(PoissonNoiseFunctionTerm1D)f.getPartA().getTermsList().getFirst();
        double mean=term.getCenter();
        int x=histogram?(int)Math.round(math.mathToPlotX(mean)):80;
        int y=histogram?120:(int)Math.round(math.mathToPlotY(mean));
        int endX=histogram?(negative?0:view.getWidth()):x;
        int endY=histogram?y:(negative?view.getHeight():0);
        long t=System.currentTimeMillis();
        view.dispatchEvent(new MouseEvent(view,MouseEvent.MOUSE_PRESSED,t,MouseEvent.BUTTON1_DOWN_MASK,x,y,1,false,1));
        view.dispatchEvent(new MouseEvent(view,MouseEvent.MOUSE_RELEASED,t+1,0,endX,endY,1,false,1));
        check(negative?term.getCenter()==0:term.getCenter()>0,tab+" drag from zero");
        check(Arrays.equals(f.getReal(),term.create(128)),"linked preview after drag");
    }

    static ParameterEditor control(String name) {
        Core.getFrame().validate();
        var field=visible(Core.getFrame(),ParameterEditor.class,
                p -> p.getAccessibleContext().getAccessibleName().startsWith(name));
        check(field!=null,name+" present");
        check(field.getWidth()>32 && field.getVisibleRect().equals(new Rectangle(field.getSize())),name+" clipped");
        return field;
    }

    static void full(JComponent c,String name) {
        check(c!=null && c.isShowing() && c.getWidth()>0 && c.getHeight()>0 &&
                c.getVisibleRect().equals(new Rectangle(c.getSize())),name+" clipped");
    }

    static void imageNoise() throws Exception {
        var frame=Core.getFrame();
        frame.setSize(800,600);
        action("New 2D Function from Real and Imaginary Parts").doClick(0);
        ImageDesktopCheck.click("Noise");
        frame.validate();
        var function=(Function2D)Core.getFunctionList().getSelectedItem();
        var before=function.getReal().clone();
        var panel=visible(frame,EditNoiseFunctionTerm2DPanel.class,p->true);
        var data=visible(panel,signals.gui.plot.FunctionTerm2DDisplayPanel.class,p->true);
        ParameterEditor min=ImageDesktopCheck.field(data,"minEditor");
        ParameterEditor max=ImageDesktopCheck.field(data,"maxEditor");
        JPanel key=ImageDesktopCheck.field(data,"key");
        JPanel image=ImageDesktopCheck.field(data,"imageAxesPanel");
        signals.gui.plot.PlottingMath axes=ImageDesktopCheck.field(data,"plottingMath");
        min.setText("-3");
        min.commitEdit();
        max.setText("3");
        max.commitEdit();
        for(int width:new int[]{800,1024,1280,800}) {
            frame.setSize(width,width==800?600:800);
            frame.validate();
            JLabel label=visible(frame,JLabel.class,c->c.getText()!=null && c.getText().contains("Function Name"));
            var name=(JTextField)label.getLabelFor();
            full(name,"Function Name");
            check(name.getWidth()>=54 && name.getText().equals(function.getDescriptor()),"readable name");
            full(data,"Data");
            full(image,"both axes");
            full(key,"grayscale");
            full(min,"lower bound");
            full(max,"upper bound");
            control("μ");
            control("σ");
            control("Seed");
            check(axes.getWidth()==axes.getHeight() && axes.getWidth()>=144,"preview size");
            check(width==800?axes.getWidth()<256:axes.getWidth()==256,"fit and restore");
            check(axes.getTicksXLabels().contains("0") && axes.getTicksYLabels().contains("0"),"axis labels");
            check((double)ImageDesktopCheck.field(key,"minValue")==-3 &&
                    (double)ImageDesktopCheck.field(key,"maxValue")==3,"manual range");
            check(Arrays.equals(before,function.getReal()),"window changed the data");
            full(plot("Histogram"),"Histogram");
            tabs().setSelectedIndex(tabs().indexOfTab("Data"));
            frame.validate();
            System.out.println("PASS "+width+"px 2D preview, controls, histogram, range and "+before.length+" samples");
        }
        Core.removeSelectedFromMainList();
    }

    static void binomial(int width) throws Exception {
        Core.getFrame().setSize(width,width==800?600:800);
        action("New 1D Function from Real and Imaginary Parts").doClick(0);
        Core.getFrame().validate();
        var list=Core.getFunctionList();
        var f=(Function1D)list.getSelectedItem();
        var selector=visible(Core.getFrame(),DataGeneratorSelectorPanel.class,c->true);
        selector.displayExactMatch("Binomial Noise");
        selector.selectFirst();
        checkLesson(selector,"eight coin tosses");
        var term=(BinomialNoiseFunctionTerm1D)f.getPartA().getTermsList().getFirst();
        var trials=control("Trials");
        var mean=control("Mean");
        control("Seed");
        var toolbar=visible(Core.getFrame(),DataGeneratorToolBar.class,c->true);
        for(Component c:toolbar.getComponents()) if(c instanceof AbstractButton b)
            full(b,b.getText());
        var preview=plot("Data");
        full(preview,"Data");
        enter("Trials","8");
        enter("Mean","4");
        counts(f,4);
        enter("Mean","2");
        check(term.getP()==.25,"eight-trial example");
        enter("Trials","100");
        enter("Mean","50");
        var before=f.getReal().clone();
        var text=((JSpinner.NumberEditor)trials.getEditor()).getTextField();
        text.selectAll();
        for(String digit:new String[]{"2","5","0"}) {
            text.replaceSelection(digit);
            check(Arrays.equals(f.getReal(),before),"intermediate edit changed the live function");
        }
        check(text.getText().equals("250"),"three digits present");
        var accept=text.getActionMap().get(text.getInputMap().get(KeyStroke.getKeyStroke("ENTER")));
        check(accept!=null,"Enter binding");
        trials.commitEdit();
        check(term.getN()==250 && term.getCenter()==50 && term.getP()==.2,"mean survives typing");
        counts(f,50);
        enter("Trials","20");
        check(term.getCenter()==20 && term.getP()==1 && mean.getValue().equals(20.0),"lowered mean");
        check(Arrays.stream(f.getReal()).allMatch(v->v==20),"certain outcome");
        counts(f,20);
        trials.setValue(trials.getNextValue());
        check(term.getN()==21 && term.getCenter()==20,"next spinner step");
        enter("Trials","1000");
        enter("Mean","999");
        check(term.getEquation(null).contains("0.999"),"near-one probability");
        counts(f,999);
        var expected=f.getReal().clone();
        var file="trials"+width;
        choose(true,file,-1);
        choose(false,file+".ssproj",-1);
        var copy=(Function1D)list.getSelectedItem();
        check(copy!=f && Arrays.equals(copy.getReal(),expected),"same sequence on project return");
        System.out.println("PASS "+width+"px Binomial lesson, typing, commit, bounds, samples and reopen");
        Core.removeSelectedFromMainList();
        Core.removeSelectedFromMainList();
    }

    static void distributionExamples(boolean image) throws Exception {
        Core.getFrame().setSize(800,600);
        String dim=image?"2D":"1D";
        action("New "+dim+" Function from Real and Imaginary Parts").doClick(0);
        if (image) click("Noise");
        Core.getFrame().validate();
        var selector=visible(Core.getFrame(),DataGeneratorSelectorPanel.class,p->true);
        var f=(Function)Core.getFunctionList().getSelectedItem();
        for(String[] example:new String[][]{
                {"Gaussian","Gaussian Noise","μ","σ"},
                {"Uniform","Uniform Noise","μ","Half-Width"},
                {"Exponential","Exponential Noise","Mean"},
                {"Rayleigh","Rayleigh Noise","Mean"},
                {"Lorentz","Cauchy Lorentz Noise","Center","Half-Width"},
                {"Salt And Pepper","Salt and Pepper Noise","Mean","Amplitude","Fraction"}}) {
            var kind=example[0];
            selector.displayExactMatch(kind+" Noise");
            selector.selectFirst();
            checkLesson(selector,example[1]);
            for (int i=2;i<example.length;i++) {
                control(example[i]);
                enter(example[i],i==2?"2":i==3?"0.5":"0.25");
            }
            control("Seed");
            enter("Seed","7329");
            double[] values=f.getReal().clone();
            check(Arrays.stream(values).allMatch(Double::isFinite),"finite "+kind);
            var rng=new java.util.Random(7329);
            for(double v:values) {
                if(kind.equals("Uniform")) check(1.5<=v && v<=2.5,"uniform interval");
                if(kind.equals("Exponential") || kind.equals("Rayleigh")) check(v>=0,kind+" sign");
                if(kind.equals("Salt And Pepper")) {
                    double r=rng.nextDouble();
                    check(v==(r<.125?1.5:r>.875?2.5:2),"fraction and amplitude");
                }
            }
            full(plot("Histogram"),kind+" Histogram");
            tabs().setSelectedIndex(tabs().indexOfTab("Data"));
            Core.getFrame().validate();
            check(Arrays.equals(values,f.getReal()),"tab changed "+kind);
            System.out.println("PASS "+dim+" "+kind+" Help, controls, histogram and "+values.length+" samples");
        }
        var samples=f.getReal().clone();
        choose(true,"levels"+dim,-1);
        choose(false,"levels"+dim+".ssproj",-1);
        var restored=(Function)Core.getFunctionList().getSelectedItem();
        check(restored!=f && Arrays.equals(samples,restored.getReal()),"seeded levels restored");
        Core.removeSelectedFromMainList();
        Core.removeSelectedFromMainList();
    }

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options=Core.getFunctionCreationOptions();
            options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(128));
            distributionExamples(false);
            distributionExamples(true);
            imageNoise();
            binomial(800);
            binomial(1024);
            binomial(1280);
            action("New 1D Function from Real and Imaginary Parts").doClick(0);
            Core.getFrame().validate();
            var list=Core.getFunctionList();
            var f=(Function1D)list.getSelectedItem();
            var selector=visible(Core.getFrame(),DataGeneratorSelectorPanel.class,c->true);
            selector.displayExactMatch("Poisson Noise");
            selector.selectFirst();
            checkLesson(selector,"single bar");
            enter("Seed","7329");
            var term=(PoissonNoiseFunctionTerm1D)f.getPartA().getTermsList().getFirst();
            for(String tab:new String[]{"Data","Histogram"}) {
                enter("λ","0");
                counts(f,0);
                drag(f,tab,true);
                drag(f,tab,false);
                System.out.println("PASS single bar and bounded "+tab+" drags from zero");
            }
            for(double mean:new double[]{.0004,4,709,1000,100000}) {
                enter("λ",Double.toString(mean));
                check(term.getCenter()==mean && term.getSeed()==7329,"committed parameters");
                counts(f,mean);
                System.out.println("PASS all 128 samples counted at "+mean);
            }
            var values=f.getReal().clone();
            double sum=Arrays.stream(values).sum();
            var fft=new signals.operation.FourierTransformOp(null).create(f);
            check(Math.abs(fft.getReal()[64]-sum/Math.sqrt(128))<1e-8,"FFT mean");
            click("FFT");
            choose(true,"counts",-1);
            choose(false,"counts.ssproj",-1);
            var copy=(Function1D)list.getSelectedItem();
            check(f!=copy && Arrays.equals(values,copy.getReal()),"project counts");
            System.out.println("PASS FFT mean and reopened project at 100000");
        });
    }
}
