package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import javax.swing.*;
import org.junit.jupiter.api.*;
import signals.gui.Borders;
import signals.gui.plot.*;

class OverviewLifecycleWorkflowTest extends MathAuditSupport {
    private Borders prior;
    @BeforeEach void prepare() { prior=Core.get().borders; Core.get().borders=new Borders(); }
    @AfterEach void restore() { Core.get().borders=prior; }

    static class Curves extends Function1DOverviewPanel {
        Curves(Function f) { super(f); }
        JTextArea equation() { return equationArea; }
        PlotCursorPanel[] expand() {
            plots[MAG].getActionMap().get("expand").actionPerformed(null);
            return new PlotCursorPanel[]{(PlotCursorPanel)plots[REAL],(PlotCursorPanel)largePlotPanel};
        }
    }

    static class Pixels extends Function2DOverviewPanel {
        Pixels(Function f) { super(f); }
        void expand() { plots[PHASE].getActionMap().get("expand").actionPerformed(null); }
    }

    private Function curve(String name) {
        return FunctionFactory.createFunction1D(new double[]{0,1,2,3},new double[4],true,name);
    }

    @Test void readSelectAndLeaveLongEquationWithoutEditingIt() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=curve("Term + ".repeat(70)+"Last");
            var view=new Curves(source);
            try {
                var text=view.equation();
                assertEquals("Equation",text.getAccessibleContext().getAccessibleName());
                assertTrue(text.isFocusable() && text.getLineWrap() && !text.isEditable());
                assertTrue(text.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS)
                        .contains(KeyStroke.getKeyStroke(KeyEvent.VK_TAB,0)));
                text.selectAll();
                assertEquals(source.getLongDescriptor(),text.getSelectedText());
                assertTrue(text.getSelectedText().endsWith("Last"));
                var scroll=(JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class,text);
                assertEquals(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,scroll.getVerticalScrollBarPolicy());
                text.setSize(256,1);
                assertTrue(text.getPreferredSize().height>scroll.getPreferredSize().height);
                view.refreshText("New");
                assertEquals(0,text.getCaretPosition());
                assertEquals(source.getLongDescriptor(),text.getText());
            } finally { view.deconstruct(); }
        });
    }

    @Test void leavingExpandedViewReleasesEachSeriesWithoutErasingTheSignal() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var source=curve("A");
            var view=new Curves(source);
            var children=view.expand();
            for(var child:children) assertEquals(1,child.getGraphic().getDataSequences().size());
            view.deconstruct();
            view.deconstruct();
            view.sizeChanged();
            for(var child:children) assertTrue(child.getGraphic().getDataSequences().isEmpty());
            assertEquals(0,view.getComponentCount());
            assertArrayEquals(new double[]{0,1,2,3},source.getReal());
        });
    }

    @Test void lateEditorEventsCannotReviveDetachedHistogramsOrProfiles() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var re=new double[16*32];
            re[10]=2;
            var source=image(re,new double[re.length],16,32,true);
            var view=new Pixels(source);
            view.expand();
            view.deconstruct();
            view.deconstruct();
            assertEquals(0,view.getComponentCount());
            var histogram=new HistogramCursorPanel(new Dimension(320,240));
            histogram.showToolBar();
            histogram.setPlot(source);
            histogram.deconstruct();
            histogram.parameterChanged(HistogramCursorPanel.NUM_BINS_INDEX,"5");
            assertTrue(histogram.getGraphic().getDataSequences().isEmpty());
            var profile=new ProfilePlot(source);
            profile.deconstruct();
            profile.parameterChanged(ProfilePlot.X0_PARAM,"2");
            profile.sizeChanged();
            assertArrayEquals(re,source.getReal());
        });
    }
}
