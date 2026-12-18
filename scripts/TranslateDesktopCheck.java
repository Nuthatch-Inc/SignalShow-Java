import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.text.ParseException;
import javax.swing.*;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;

/** Check the Translate controls and the values on each side of a wrapped edge. */
public class TranslateDesktopCheck extends WaveDesktopCheck {
    static ParameterEditor axis(String name) {
        Core.getFrame().validate();
        var c = visible(Core.getFrame(), ParameterEditor.class,
                p -> name.equals(p.getAccessibleContext().getAccessibleName()));
        check(c != null && c.getVisibleRect().equals(new Rectangle(c.getSize())), "cropped " + name);
        return c;
    }

    static void step(String name) throws Exception {
        var c = axis(name);
        c.getActionMap().get("increment").actionPerformed(new ActionEvent(c, 0, "increment"));
        var text = ((JSpinner.NumberEditor)c.getEditor()).getTextField();
        check("1".equals(text.getText()), name + " should show 1, got " + text.getText());
        text.selectAll();
        for (String key : new String[]{"-", "1", ".", "9"}) text.replaceSelection(key);
        try {
            c.commitEdit();
            throw new AssertionError("accepted a fractional shift");
        } catch (ParseException expected) {
            check(!text.isEditValid(), "fraction should signal an invalid edit");
        }
        text.getActionMap().get(JTextField.notifyAction).actionPerformed(
                new ActionEvent(text, ActionEvent.ACTION_PERFORMED, JTextField.notifyAction));
        check(text.isEditValid() && "1".equals(text.getText()), "restore committed shift on invalid Enter");
    }

    static void verify(OperatorSystem op, int w, int h, int dx, int dy, boolean wrap, String movement) {
        var f = op.getFunction();
        String expected = "Translate [" + movement + (wrap ? ", wrap around" : ", zero fill") + "](grid)";
        check(expected.equals(f.getLongDescriptor()), "expected " + expected + ", got " + f.getLongDescriptor());
        for (int y = 0; y < h; ++y) for (int x = 0; x < w; ++x) {
            int col = x - dx, row = y + dy;
            if (wrap) { col = Math.floorMod(col, w); row = Math.floorMod(row, h); }
            double value = col >= 0 && row >= 0 && col < w && row < h ? 1 + col + w*row : 0;
            int k = y*w + x;
            check(f.getReal()[k] == value && f.getImaginary()[k] == -2*value, "sample " + k);
        }
    }

    static void example(boolean image) throws Exception {
        int w = image ? 32 : 95, h = image ? 16 : 1;
        double[] real = new double[w*h], imag = new double[w*h];
        for (int k = 0; k < w*h; k++) { real[k] = k+1; imag[k] = -2*(k+1); }
        var frame = Core.getFrame();
        frame.setSize(800, 600);
        Core.addToMainList(image ? FunctionFactory.createFunction2D(real,imag,true,"grid",w,h)
                : FunctionFactory.createFunction1D(real,imag,true,"grid"));
        action(image ? "New 2D Mathematical System" : "New 1D Mathematical System").doClick(0);
        click("Choose a unary operation");
        frame.validate();
        var op = (OperatorSystem)Core.getFunctionList().getSelectedItem();
        var picker = visible(frame, DataGeneratorSelectorPanel.class, p -> true);
        picker.displayExactMatch("Translate");
        picker.selectFirst();
        frame.validate();
        checkLesson(picker, "whole");
        step("X (+ right)");
        if (image) step("Y (+ up)");
        String first = image ? "1 sample right, 1 sample up" : "1 sample right";
        verify(op,w,h,1,image ? 1 : 0,false,first);
        enter("X", "3");
        if (image) enter("Y", "-2");
        String next = image ? "3 samples right, 2 samples down" : "3 samples right";
        verify(op,w,h,3,image ? -2 : 0,false,next);
        click("wrap around");
        verify(op,w,h,3,image ? -2 : 0,true,next);
        click("Plot of Result");
        frame.validate();
        check(visible(frame,JTextArea.class,t->op.getFunction().getLongDescriptor().equals(t.getText())) != null,
                "plot shift and boundary");
        choose(true,"move"+w,-1);
        choose(false,"move"+w+".ssproj",-1);
        var reopened = (OperatorSystem)Core.getFunctionList().getSelectedItem();
        check(reopened != op, "separate system");
        verify(reopened,w,h,3,image ? -2 : 0,true,next);
        click("Edit System");
        frame.validate();
        visible(frame,signals.gui.HorizontalThumbnailList.class,c->true).setSelected(1);
        enter("X", "-1");
        verify(reopened,w,h,-1,image ? -2 : 0,true,image ? "1 sample left, 2 samples down" : "1 sample left");
        System.out.println("PASS " + w + " × " + h + " step, reject fraction, zero fill, wrap, plot, reopen and edit");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            example(false);
            example(true);
        });
    }
}
