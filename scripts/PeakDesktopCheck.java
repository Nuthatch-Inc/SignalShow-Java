import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import signals.core.*;
import signals.gui.datagenerator.*;

/** Real menu actions and component-local mouse events. Never moves the system pointer. */
public class PeakDesktopCheck extends WaveDesktopCheck {
    static double drag(Function1D f, double amplitude) throws Exception {
        Core.getFrame().validate();
        var plot = visible(Core.getFrame(), AnalyticInteractivePlot.class, c -> true);
        check(plot != null, "interactive plot");
        var screen = new BufferedImage(plot.getWidth(),plot.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g = screen.createGraphics();
        try { plot.paint(g); } finally { g.dispose(); }
        var field = AnalyticInteractivePlot.class.getDeclaredField("graphic");
        field.setAccessible(true);
        var graph = (AnalyticInteractivePlot.AnalyticInteractivePlotGraphic) field.get(plot);
        var coords = graph.getPlottingMath();
        int start = (int)Math.round(coords.mathToPlotY(amplitude));
        int end = (int)Math.round(coords.mathToPlotY(.4*amplitude));
        int x = plot.getWidth()/4;
        int mask = MouseEvent.BUTTON1_DOWN_MASK;
        long t = System.currentTimeMillis();
        double target = coords.plotToMathY(end);
        check(amplitude==0 || Math.abs(end-start)>130, "peak is too small to edit");
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_PRESSED, t, mask, x, start, 1, false, 1));
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_DRAGGED, t+1, mask, x+5, start, 0, false));
        check(f.getReal()[64]==amplitude,"lateral motion changed amplitude");
        // Intermediate edits, then a final new position on release alone.
        if (amplitude!=0) {
            int mid = (start+end)/2;
            plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_DRAGGED, t+2, mask, x, mid, 0, false));
            check(f.getReal()[64]==coords.plotToMathY(mid),"intermediate value");
        }
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_RELEASED, t+3, 0, x, end, 1, false, 1));
        return amplitude==0 ? 0 : target;
    }

    static void verify(Function1D f, double amplitude) {
        int n = 128;
        check(f.getDimension()==n && f.isZeroCentered(), "grid");
        var fft = new signals.operation.FourierTransformOp(null).create(f);
        for (int k=-64;k<64;k++) {
            double re=0,im=0;
            for (int j=-64;j<64;j++) {
                double sample=amplitude*Math.exp(-Math.PI*j*j/256);
                if (k==0) check(Math.abs(f.getReal()[j+64]-sample)<=Math.abs(amplitude)*1e-14
                        && f.getImaginary()[j+64]==0,"sample "+j);
                double angle=-2*Math.PI*k*j/n;
                re+=sample*Math.cos(angle);
                im+=sample*Math.sin(angle);
            }
            check(Math.abs(fft.getReal()[k+64]-re/Math.sqrt(n))<=Math.abs(amplitude)*1e-13
               && Math.abs(fft.getImaginary()[k+64]-im/Math.sqrt(n))<=Math.abs(amplitude)*1e-13,"bin "+k);
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            int n=128;
            options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(n));
            int i=0;
            for(double a : new double[]{1,0.001,0.000001,-0.001,0}) {
                action("New 1D Function from Real and Imaginary Parts").doClick(0);
                Core.getFrame().validate();
                var list = Core.getFunctionList();
                var f = (Function1D) list.getSelectedItem();
                var selector = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, c -> true);
                selector.displayExactMatch("Gaussian");
                selector.selectFirst();
                checkLesson(selector, "0.0000432");
                enter("b","16");
                enter("A₀",Double.toString(a));
                check(f.getReal()[n/2]==a,"typed amplitude");
                double target = drag(f,a);
                check(f.getReal()[n/2]==target,"value on release");
                verify(f,target);
                click("FFT");
                check(f.getShowState().equals("FFT"), "FFT view");
                String file="peak"+(++i);
                choose(true,file,-1);
                choose(false,file+".ssproj",-1);
                var loaded = (Function1D) list.getSelectedItem();
                check(loaded!=f,"reopened source");
                verify(loaded,target);
                System.out.printf("PASS %g to %.16g and 128 bins after reopen%n",a,target);
                Core.removeSelectedFromMainList();
                Core.removeSelectedFromMainList();
            }
        });
    }
}
