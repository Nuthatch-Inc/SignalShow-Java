import javax.swing.*;
import signals.core.*;
import signals.gui.CalculatorListItem;
import signals.gui.HorizontalThumbnailList;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Compare the same sample in eight operations, then save the imaginary channel. */
public class ComponentsDesktopCheck extends WaveDesktopCheck {
    record Reading(String name,String clue,double real,double imaginary) {}

    static void example(boolean image) {
        int w = image ? 16 : 32, n = image ? 128 : 32;
        double[] r=new double[n], i=new double[n];
        for (int k=0;k<n;k++) { r[k] = -3; i[k] = 4; }
        i[n-1] = -4;
        var frame = Core.getFrame();
        frame.setSize(800,600);
        var input = image ? FunctionFactory.createFunction2D(r,i,true,"z",w,n/w)
                : FunctionFactory.createFunction1D(r,i,true,"z");
        Core.addToMainList(input);
        action(image ? "New 2D Mathematical System" : "New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        frame.validate();
        var system = (OperatorSystem)Core.getFunctionList().getSelectedItem();
        var picker = visible(frame,DataGeneratorSelectorPanel.class,p->true);
        var strip = visible(frame,HorizontalThumbnailList.class,c->true);
        for (var row : new Reading[]{
                new Reading("Real","Real Part",-3,0),
                new Reading("Phase","radians",Math.atan2(4,-3),0),
                new Reading("Magnitude","length",5,0),
                new Reading("Squared Magnitude","25",25,0),
                new Reading("Absolute Value","separately",3,4),
                new Reading("Signum","positive",-1,1),
                new Reading("Conjugate","reflects",-3,-4),
                new Reading("Imaginary","coefficient",4,0)}) {
            picker.displayExactMatch(row.name());
            picker.selectFirst();
            frame.validate();
            var token=(CalculatorListItem)strip.getSelectedItem();
            check(row.name().equals(token.getCompactDescriptor()), "expression name for "+row.name());
            checkLesson(picker,row.clue());
            var result=system.getFunction();
            check(result!=null && result.getReal().length==n, "channel length");
            for (int k=0;k<n-1;k++) {
                check(Math.abs(result.getReal()[k]-row.real())<1e-12 && result.getImaginary()[k]==row.imaginary(),row.name()+" at "+k);
            }
            check(input.getReal()[0]==-3 && input.getImaginary()[0]==4 && input.getImaginary()[n-1]==-4,
                    "source edited by "+row.name());
        }
        click("Plot of Result");
        frame.validate();
        check(visible(frame,JTextArea.class,c->"Im{z}".equals(c.getText()))!=null,"imaginary coefficient label");
        choose(true,"components"+n,-1);
        choose(false,"components"+n+".ssproj",-1);
        var reopened=(OperatorSystem)Core.getFunctionList().getSelectedItem();
        check(reopened!=system && reopened.getInputList().getFirst()!=input,"independent definition");
        var output=reopened.getFunction();
        for (int k=0;k<n;k++) check(output.getReal()[k]==i[k] && output.getImaginary()[k]==0,"reopened sample "+k);
        click("Edit System");
        click("Edit operation");
        frame.validate();
        checkLesson(visible(frame,DataGeneratorSelectorPanel.class,p->true),"coefficient");
        System.out.println("PASS "+n+" samples, eight selector and Help choices, plot and signed imaginary reopen");
    }

    public static void main(String... args) throws Exception {
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            example(false);
            example(true);
        });
    }
}
