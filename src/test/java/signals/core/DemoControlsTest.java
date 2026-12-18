package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.demo.*;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.operation.CorrelateOp;
import signals.operation.ConvolveOp;

class DemoControlsTest {
    private FunctionCreationOptions oldCreation;
    private DisplayOptions oldDisplay;
    private Colors oldColors;
    private Borders oldBorders;

    @BeforeEach void setUp() {
        var c = Core.get();
        oldCreation = c.functionCreationOptions; oldDisplay = c.displayOptions;
        oldColors = c.colors; oldBorders = c.borders;
        c.functionCreationOptions = new FunctionCreationOptions();
        c.displayOptions = new DisplayOptions(); c.colors = new Colors(); c.borders = new Borders();
    }

    @AfterEach void tearDown() {
        var c = Core.get();
        c.functionCreationOptions = oldCreation; c.displayOptions = oldDisplay;
        c.colors = oldColors; c.borders = oldBorders;
    }

    private static List<JButton> buttons(Component c) {
        var result = new ArrayList<JButton>();
        if (c instanceof JButton b && b.getAction()!=null) result.add(b);
        else if (c instanceof Container p) for (var child:p.getComponents()) result.addAll(buttons(child));
        return result;
    }

    private static JButton button(AnimatedPane pane,String name) {
        return buttons(pane).stream().filter(b->name.equals(b.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow(()->new AssertionError("Missing "+name));
    }

    private static AnimatedPane demo(boolean image) {
        var real = new double[12];
        real[6]=1;
        var a = image ? FunctionFactory.createFunction2D(real,new double[12],true,"a",4,3)
                : FunctionFactory.createFunction1D(real,new double[12],true,"a");
        return image ? new Convolve2D(a,a,true,new ConvolveOp(null),true,false)
                : new Convolve1D(a,a,true,new ConvolveOp(null),0,true,false);
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void playbackStepAndFinishKeepCopyAndSpeedInSync(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var pane = demo(image);
            try {
                var copy = button(pane,"Copy Result to Library");
                var finish = button(pane,"Finish calculation");
                var step = button(pane,"Next step");
                var start = button(pane,"Return to start");
                var play = button(pane,"Play");
                var stop = button(pane,"Pause");
                var down = button(pane,"Slower");
                var up = button(pane,"Faster");
                for (var b:List.of(finish,step,start,play,stop,down,up)) {
                    assertTrue(b.isFocusable());
                    assertEquals(b.getToolTipText(),b.getAccessibleContext().getAccessibleName());
                }
                assertFalse(copy.isEnabled());
                assertFalse(start.isEnabled());
                play.doClick(0);
                for(int i=0;i<6;i++) up.doClick(0);
                assertFalse(up.isEnabled());
                stop.doClick(0);
                play.doClick(0);
                assertFalse(up.isEnabled(),"Pausing at top speed must not allow a negative delay");
                down.doClick(0);
                assertTrue(up.isEnabled());
                finish.doClick(0);
                assertTrue(pane.lastStep());
                assertTrue(copy.isEnabled());
                assertFalse(play.isEnabled());
                assertFalse(stop.isEnabled());
                assertFalse(step.isEnabled());
                start.doClick(0);
                assertTrue(pane.firstStep());
                assertFalse(copy.isEnabled());
                for (int k=0;k<2;k++) step.doClick(0);
                assertFalse(copy.isEnabled(),"no result until the first product is summed");
                step.doClick(0);
                assertEquals("Copy Partial Result",copy.getText());
                assertTrue(copy.isEnabled());
                for (int k=0;k<11;k++) step.doClick(0);
                assertFalse(step.isEnabled());
                assertTrue(pane.lastStep());
                assertEquals("Copy Result to Library",copy.getText());
                assertTrue(copy.isEnabled());
            } finally { pane.deconstruct(); }
        });
    }

    @Test void theLibraryDistinguishesCorrelationFromConvolution() {
        var a=FunctionFactory.createFunction1D(new double[32],new double[32],true,"left");
        var b=FunctionFactory.createFunction1D(new double[32],new double[32],true,"right");
        var model = new ConvolutionModel1D(a,b,false,new CorrelateOp(null),0,true,true);
        assertEquals("Correlation Demo",model.getCompactDescriptor());
        assertTrue(model.getLongDescriptor().contains("Correlation"));
        assertTrue(model.getLongDescriptor().contains("left"));
        assertTrue(model.getLongDescriptor().contains("right"));
    }
}
