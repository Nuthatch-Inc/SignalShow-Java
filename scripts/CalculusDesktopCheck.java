import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import signals.core.*;
import signals.functionterm.ConstantFunctionTerm1D;
import signals.functionterm.ConstantFunctionTerm2D;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Follow Constant through a running sum and the default threshold in both editors. */
public class CalculusDesktopCheck extends WaveDesktopCheck {
    private static Function constant(boolean image) {
        if (image) {
            var term = (ConstantFunctionTerm2D)new ConstantFunctionTerm2D().getDefaultInstance();
            term.setAmplitude(.05);
            var part = new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
            return new RealImagFunction2D(part, part, "level", 17, 13, true);
        }
        var term = (ConstantFunctionTerm1D)new ConstantFunctionTerm1D().getDefaultInstance();
        term.setAmplitude(.05);
        return FunctionFactory.createFunction1D(term, 32, true, "level");
    }

    private static OperatorSystem open(boolean image) {
        action(image ? "New 2D Mathematical System" : "New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        return (OperatorSystem)Core.getFunctionList().getSelectedItem();
    }

    private static void select(String name, String topic) {
        var frame = Core.getFrame();
        frame.validate();
        var picker = visible(frame,DataGeneratorSelectorPanel.class,p->true);
        picker.displayExactMatch(name);
        picker.selectFirst();
        frame.validate();
        if (topic!=null) checkLesson(picker,topic);
    }

    private static void checkSum(Function values, boolean image, boolean x, boolean threshold) {
        check(values.getReal().length == (image ? 17*13 : 32), "input grid");
        for (int k=0;k<values.getReal().length;k++) {
            int n = !image ? k+1 : x ? k%17+1 : 13-k/17;
            double expected = threshold ? (n>=10 ? 1 : 0) : n*.05;
            check(values.getReal()[k]==expected && values.getImaginary()[k]==(image ? expected : 0),
                    "step "+n+" at "+k+" for "+values.getLongDescriptor());
        }
    }

    private static void example(boolean image) {
        var frame = Core.getFrame();
        frame.setSize(800,600);
        Core.addToMainList(constant(image));
        var totals = open(image);
        select("Derivative","preceding value");
        if (image) click("Y-Direction");
        for (double value : totals.getFunction().getReal()) check(value==0,"constant slope");
        select("Integral","running sum");
        checkSum(totals.getFunction(),image,true,false);
        if (image) {
            click("Y-Direction");
            checkSum(totals.getFunction(),true,false,false);
        }
        click("Plot of Result");
        frame.validate();
        String clue = image ? "bottom to top" : "inclusive running sum";
        check(visible(frame,JTextArea.class,c->c.getText().contains(clue))!=null,"plot with direction");
        var mask = open(image);
        select("Threshold",null);
        check(mask.getInputList().getFirst()==totals,"linked sum");
        checkSum(mask.getFunction(),image,false,true);
        String name = image ? "columns" : "samples";
        choose(true,name,-1);
        choose(false,name+".ssproj",-1);
        var copy = (OperatorSystem)Core.getFunctionList().getSelectedItem();
        check(copy!=mask && copy.getInputList().getFirst()!=totals,"reopened links");
        checkSum(copy.getInputList().getFirst().getFunction(),image,false,false);
        checkSum(copy.getFunction(),image,false,true);
        System.out.println("PASS "+name+", derivative, tenth value, default threshold and reopened links");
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
