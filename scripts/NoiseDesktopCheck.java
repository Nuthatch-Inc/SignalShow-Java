import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.PoissonNoiseFunctionTerm1D;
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

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options=Core.getFunctionCreationOptions();
            options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(128));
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
