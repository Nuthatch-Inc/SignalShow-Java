import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import javax.swing.*;
import signals.core.*;
import signals.gui.ParameterEditor;
import signals.gui.plot.*;

/** Dispatches the registered Swing actions and local pointer events in a temporary desktop. */
public class CursorDesktopCheck extends ImageDesktopCheck {
    static void key(JComponent panel, String key, boolean ancestor) {
        int mode=ancestor ? JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT : JComponent.WHEN_FOCUSED;
        Object id=panel.getInputMap(mode).get(KeyStroke.getKeyStroke(key));
        check(id!=null && panel.isShowing(),"visible binding for "+key);
        Action action=panel.getActionMap().get(id);
        check(action!=null && action.isEnabled(),"enabled binding for "+key);
        action.actionPerformed(new ActionEvent(panel,ActionEvent.ACTION_PERFORMED,key));
        Core.getFrame().validate();
    }

    static void checkViews(boolean image,boolean centered) throws Exception {
        int w=image?16:32,h=image?32:1;
        double[] values=new double[w*h], zero=new double[w*h];
        Arrays.setAll(values,i->i+1);
        if (!image) values[16]=.0004007168458781362;
        Function f=image ? FunctionFactory.createFunction2D(values,zero,centered,"test image",w,h)
                : FunctionFactory.createFunction1D(values,zero,centered,"test curve");
        Core.addToMainList(f);
        click("Plot");
        var view=(FunctionOverviewPanel)Core.getGUI().getContent();
        DisplayCursorPanel[] plots=field(view,"plots");
        DisplayCursorPanel large=field(view,"largePlotPanel");
        for (int i=0;i<4;i++) {
            var small=plots[i];
            check(small.isFocusable() && small.getAccessibleContext().getAccessibleName().contains("plot"),"named plot");
            key(small,i%2==0 ? "ENTER" : "SPACE",false);
            check(large.isShowing() && !small.isShowing(),"expanded plot "+i);
            JPanel bar=field(large,"toolBar");
            for (var c : bar.getComponents()) if (c instanceof JButton b) {
                String label=b.getAccessibleContext().getAccessibleName();
                check(label!=null && !label.isBlank() && b.isFocusable(),"named button");
            }
            click("Show cursor");
            if (image && i==0) {
                ImageCursorPanel cursor=(ImageCursorPanel)large;
                ImageCursorGraphic graphic=field(cursor,"graphic");
                int offset=centered?8:0;
                near(graphic.getCursorLocationX(),offset+8,"initial column");
                near(graphic.getCursorLocationY(),16,"initial row");
                JPanel axes=field(graphic,"imageAxesPanel");
                for(int x:new int[]{0,399}) {
                    graphic.dragCursorX(new MouseEvent(axes,MouseEvent.MOUSE_DRAGGED,0,0,x,120,0,false));
                    int edge=x==0?0:15;
                    near(graphic.getCursorLocationX(),offset+edge,"clamped drag");
                    key(bar,x==0?"LEFT":"RIGHT",true);
                    JLabel label=field(cursor,"label");
                    check(label.getText().endsWith(": "+(241+edge)),"boundary value "+label.getText());
                }
            } else if (!image && i==0) {
                JPanel header=field(large,"titleBar");
                JLabel value=(JLabel)header.getComponent(0);
                check(value.getToolTipText().contains("0.0004007168458781362"),"exact peak");
                check(value.getText().contains("4.007E-4"),"visible peak "+value.getText());
                key(bar,"LEFT",true);
                check(value.getText().endsWith(", 16)"),"left sample");
                key(bar,"RIGHT",true);
            }
            if (i<3) key(large,"ESCAPE",true);
            else click("Return to four plots");
            check(small.isShowing() && !large.isShowing(),"return to overview");
        }
        if (!image) {
            click("Histogram");
            var bins=(HistogramCursorPanel)Core.getGUI().getContent();
            click("Show cursor");
            bins.setCursorLocation(32);
            ParameterEditor count=field(bins,"numBinsEditor");
            count.setText("3");
            count.commitEdit();
            check(bins.getGraphic().getCursorLocation()>21,"kept last bin");
            click("Move cursor left");
            check(bins.getGraphic().getCursorLocation()<21,"moved after changing bins");
        }
        Core.removeSelectedFromMainList();
        System.out.println("PASS "+(image?"image":"curve")+" centered="+centered+" all four panels, cursor and return");
    }

    public static void main(String... args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            for(boolean image:new boolean[]{false,true})
                for(boolean centered:new boolean[]{false,true}) checkViews(image,centered);
        });
    }
}
