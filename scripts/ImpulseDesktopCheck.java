import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import signals.core.*;
import signals.gui.datagenerator.*;

/** Real menu actions and component-local mouse events. Never moves the system pointer. */
public class ImpulseDesktopCheck extends WaveDesktopCheck {
    static void drag(double from, double to, int button) throws Exception {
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
        int start = (int)Math.round(coords.mathToPlotX(from));
        int end = (int)Math.round(coords.mathToPlotX(to));
        int y = plot.getHeight()/2;
        int mask = MouseEvent.getMaskForButton(button);
        long t = System.currentTimeMillis();
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_PRESSED, t, mask, start, y, 1, false, button));
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_DRAGGED, t+1, mask, end, y, 0, false));
        plot.dispatchEvent(new MouseEvent(plot, MouseEvent.MOUSE_RELEASED, t+2, 0, end, y, 1, false, button));
    }

    static void verify(Function1D f, int n, String name, int center, int offset) {
        double[] y = f.getReal();
        check(y.length==n && f.isZeroCentered(), "grid");
        for(int i=0;i<n;i++) {
            int x = i-n/2-center;
            int want = switch(name) {
                case "Comb" -> x % offset == 0 ? 1 : 0;
                case "Delta" -> x == 0 ? 1 : 0;
                case "Delta Pair Even" -> Math.abs(x) == offset ? 1 : 0;
                case "Delta Pair Odd" -> x == -offset ? 1 : x == offset ? -1 : 0;
                default -> throw new AssertionError(name);
            };
            check(y[i]==want && f.getImaginary()[i]==0, name+" at "+i+" in "+f.getEquation());
        }
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            var options = Core.getFunctionCreationOptions();
            for (int n : new int[]{32,128}) for (String name : new String[]{"Delta Pair Even","Delta Pair Odd","Comb","Delta"}) {
                options.setDimensionIndex1D(Arrays.asList(options.getAvailableDimensions()).indexOf(n));
                action("New 1D Function from Real and Imaginary Parts").doClick(0);
                Core.getFrame().validate();
                var list = Core.getFunctionList();
                var f = (Function1D) list.getSelectedItem();
                var selector = visible(Core.getFrame(), DataGeneratorSelectorPanel.class, c -> true);
                selector.displayExactMatch(name);
                selector.selectFirst();
                checkLesson(selector, switch (name) {
                    case "Delta Pair Even" -> "two equal impulses";
                    case "Delta Pair Odd" -> "opposite signs";
                    case "Delta" -> "single sample";
                    default -> "eight impulses";
                });
                int offset = name.equals("Comb") ? (n == 32 ? 6 : 11) : (n == 32 ? 3 : 6);
                verify(f,n,name,0,offset);
                drag(0,3.125,1);
                verify(f,n,name,3,offset);
                if (!name.equals("Delta")) {
                    drag(3+offset,7.1,1);
                    verify(f,n,name,3,4);
                }
                drag(3,-1.25,3);
                verify(f,n,name,3,4);
                String file = name+n;
                choose(true,file,-1);
                choose(false,file+".ssproj",-1);
                var loaded = (Function1D) list.getSelectedItem();
                check(loaded!=f, "reopened source");
                verify(loaded,n,name,3,4);
                System.out.println("PASS "+n+" "+name+" "+loaded.getEquation());
                Core.removeSelectedFromMainList();
                Core.removeSelectedFromMainList();
            }
        });
    }
}
