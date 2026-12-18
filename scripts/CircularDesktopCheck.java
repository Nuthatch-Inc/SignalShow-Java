import javax.swing.*;
import signals.core.*;
import signals.gui.HorizontalThumbnailList;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Small, directly countable complex impulses on two different grids. */
public class CircularDesktopCheck extends WaveDesktopCheck {
    static HorizontalThumbnailList strip() {
        Core.getFrame().validate();
        var c = visible(Core.getFrame(),HorizontalThumbnailList.class,x->true);
        check(c!=null,"expression");
        return c;
    }

    static void input(int column, String name) {
        strip().setSelected(column);
        Core.getFrame().validate();
        var b = visible(Core.getFrame(), JToggleButton.class,
                t -> t.getToolTipText()!=null && t.getToolTipText().endsWith(", "+name));
        check(b!=null,"input "+name);
        b.doClick(0);
    }

    static void verify(OperatorSystem system, boolean correlation) {
        var f = (Function2D)system.getFunction();
        check(f!=null && f.getDimensionX()==9 && f.getDimensionY()==7 && f.isZeroCentered(),"left grid");
        String expected = correlation ? "Aligned{Correlate [circular, unnormalized](A, reference=B)}"
                : "Aligned{Convolve [circular, unnormalized](A, B)}";
        check(expected.equals(f.getLongDescriptor()), "product description");
        int peak = correlation ? 23 : 0; // (1,1) or (-4,3) on the centered grid
        for (int k=0; k<63; k++) {
            double r = k==peak ? (correlation ? -4 : 8) : 0;
            double i = k==peak ? (correlation ? 7 : -1) : 0;
            check(Math.abs(f.getReal()[k]-r)<1e-10 && Math.abs(f.getImaginary()[k]-i)<1e-10, "bin "+k);
        }
    }

    static void example(OperatorSystem system, boolean correlation) {
        String method = correlation ? "Correlate" : "Convolve";
        var frame = Core.getFrame();
        strip().setSelected(2);
        var picker = visible(frame,DataGeneratorSelectorPanel.class,p->true);
        check(picker!=null,"binary chooser");
        picker.displayExactMatch(method);
        picker.selectFirst();
        frame.validate();
        checkLesson(picker,correlation ? "displacement" : "convolution");
        var copy = visible(frame,JButton.class,b->"Copy Result to Library".equals(b.getText()));
        check(system.getFunction()==null && !copy.isEnabled(),"mismatched grids");
        click("Align coordinates");
        check(copy.isEnabled(),"alignment enables copy");
        verify(system,correlation);
        var output = system.getFunction();
        for (int col : new int[]{1,2,3,1,3,2}) {
            strip().setSelected(col);
            check(output==system.getFunction(),"selection recomputed the result");
        }
        click("Plot of Result");
        frame.validate();
        check(visible(frame,JTextArea.class,t->output.getLongDescriptor().equals(t.getText()))!=null,"plot label");
        click("Edit System");
        check(strip().getSelectedIndex()==2,"return to selected calculation");
        check(visible(frame,JCheckBox.class,b->"Align coordinates".equals(b.getText())).isSelected(),"alignment retained");
        check(system.getFunction()==output,"view change recomputed the result");
        click("Align coordinates");
        check(system.getFunction()==null,"incompatible inputs must clear the output");
        click("Align coordinates");
        verify(system,correlation);
        System.out.println("PASS "+method+" Help, signed peak, input selection, view changes and alignment");
    }

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            Core.getFrame().setSize(800,600);
            double[] r=new double[63], i=r.clone(), u=new double[35], v=u.clone();
            r[16]=2; i[16]=3;
            u[23]=1; v[23]=-2;
            u[6]=500; // the left grid omits this sample
            var a=FunctionFactory.createFunction2D(r,i,true,"A",9,7);
            var b=FunctionFactory.createFunction2D(u,v,false,"B",7,5);
            Core.addToMainList(a);
            Core.addToMainList(b);
            action("New 2D Mathematical System").doClick(0);
            click("New Binary Operation");
            var system=(OperatorSystem)Core.getFunctionList().getSelectedItem();
            input(1,"A");
            input(3,"B");
            example(system,false);
            example(system,true);
            choose(true,"circular",-1);
            choose(false,"circular.ssproj",-1);
            var copy=(OperatorSystem)Core.getFunctionList().getSelectedItem();
            check(copy!=system && copy.getInputList().getFirst()!=a,"independent system");
            verify(copy,true);
            check(a.getReal()[16]==2 && b.getReal()[6]==500 && b.getImaginary()[23]==-2,"inputs unmodified");
            System.out.println("PASS reopened correlation, independent source images and reference values");
        });
    }
}
