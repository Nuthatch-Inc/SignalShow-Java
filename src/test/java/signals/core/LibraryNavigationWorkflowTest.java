package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.ComponentEvent;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.gui.Borders;
import signals.gui.HorizontalThumbnailList;
import signals.gui.VerticalThumbnailList;
import signals.gui.datagenerator.*;

class LibraryNavigationWorkflowTest extends MathAuditSupport {
    private Borders previous;

    @BeforeEach void prepare() {
        previous = Core.get().borders;
        Core.get().borders = new Borders();
    }

    @AfterEach void restore() { Core.get().borders = previous; }

    @Test void scrollingAndResizingKeepEverySignalReachableWithoutEditingTheLibrary() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var list = new VerticalThumbnailList();
            list.setSelecting(false);
            var port = new JViewport();
            port.setView(list);
            for (int i = 0; i < 32; i++)
                list.addItem(FunctionFactory.createFunction1D(new double[32], new double[32], true, "Curve " + i));
            var context = list.getAccessibleContext();
            assertEquals("Signals and operations", context.getAccessibleName());
            assertTrue(context.getAccessibleChild(0).getAccessibleContext().getAccessibleName().contains("Curve 0"));
            assertTrue(context.getAccessibleChild(31).getAccessibleContext().getAccessibleName().contains("Curve 31"));
            var changes = new AtomicInteger();
            list.getModel().addListDataListener(new ListDataListener() {
                public void intervalAdded(ListDataEvent e) { changes.incrementAndGet(); }
                public void intervalRemoved(ListDataEvent e) { changes.incrementAndGet(); }
                public void contentsChanged(ListDataEvent e) { changes.incrementAndGet(); }
            });
            for (int width : new int[]{128,160,96}) {
                port.setSize(width,500);
                port.doLayout();
                port.doLayout();
                list.setSelectedIndex(0);
                list.setSelectedIndex(31);
                Rectangle bottom = list.getCellBounds(31,31);
                assertEquals(32 * (100 * width / 128), list.getPreferredSize().height);
                assertEquals(list.getPreferredSize().height, bottom.y + bottom.height);
                assertTrue(port.getViewRect().contains(bottom));
            }
            for (int i=0; i<100; i++) list.dispatchEvent(new ComponentEvent(list,ComponentEvent.COMPONENT_MOVED));
            assertEquals(0, changes.get());
        });
    }

    @Test void directAndProjectInputsShareOneModelAcrossRemovalAndClear() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var list = new VerticalThumbnailList();
            list.setSelecting(false);
            var model = list.getModel();
            var curve = FunctionFactory.createFunction1D(new double[32],new double[32],true,"Curve");
            var image = FunctionFactory.createFunction2D(new double[32],new double[32],true,"Image",8,4);
            var system = new OperatorSystem2D();
            list.addProject(java.util.List.of(curve,image,system));
            list.insertAfterSelected(curve);
            assertEquals(2,list.countSignals(Function1D.class));
            assertEquals(1,list.countSignals(Function2D.class));
            assertSame(image,list.lastInput(system));
            list.removeItemAt(1);
            assertEquals(0,list.countSignals(Function2D.class));
            assertNull(list.lastInput(system));
            list.removeAllItems();
            assertSame(model,list.getModel(),"retain the menu listener across a clear");
            assertEquals(0,list.countSignals(Function1D.class));
            list.addItem(image);
            assertSame(image,list.lastInput(system));
        });
    }

    @Test void collectingCandidatesMeasuresEachInputAtMostOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var list = new VerticalThumbnailList();
            list.setSelecting(false);
            var measures = new AtomicInteger();
            int n = 64;
            for (int i=0; i<n; i++) {
                var source = (Function1D) FunctionFactory.createFunction1D(new double[32], new double[32], true, "Curve");
                list.addItem(new RealImagFunction1D(source.getPartA(),source.getPartB(),"Curve " + i,32,true) {
                    @Override public void setDirty() {
                        measures.incrementAndGet();
                        super.setDirty();
                    }
                });
            }
            measures.set(0);
            assertSame(list.getItemAt(n - 1), list.lastInput(new OperatorSystem1D()));
            assertEquals(0,measures.get(),"default choice requires no row measurements");
            var choices = list.getFunction1DList();
            assertEquals(n, choices.getListSize());
            assertSame(list.getItemAt(n-1), choices.getSelectedItem());
            assertTrue(measures.get() <= n);
            assertEquals(0, list.getFunction2DList().getListSize());
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void expressionsNameButtonsAndTermsAndAllowTabInEitherDirection(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var events = new GUIEventBroadcaster();
            DataGeneratorCalculator calculator = image ? new FunctionCalculator2D(events) : new FunctionCalculator1D(events);
            try {
                insertTerm(calculator);
                var expression = find(calculator);
                assertNotNull(expression);
                assertEquals(7, countNamedIcons(calculator));
                var context = expression.getAccessibleContext();
                assertEquals("Expression", context.getAccessibleName());
                assertTrue(context.getAccessibleChild(0).getAccessibleContext().getAccessibleName().contains("Equals"));
                assertTrue(context.getAccessibleChild(1).getAccessibleContext().getAccessibleName().contains("Zero"));
                assertTrue(expression.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS)
                        .contains(KeyStroke.getKeyStroke("TAB")));
                assertTrue(expression.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS)
                        .contains(KeyStroke.getKeyStroke("shift TAB")));
                assertEquals(expression.getColumnModel().getTotalColumnWidth(),expression.getPreferredSize().width);
                assertTrue(expression.getPreferredSize().width < 500);
                for (int i=0; i<36; i++) {
                    calculator.addPlusSymbol();
                    insertTerm(calculator);
                }
                assertTrue(expression.getPreferredSize().width > 5000);
                assertEquals(expression.getColumnModel().getTotalColumnWidth(),expression.getPreferredSize().width);
                var port = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class,expression);
                port.setSize(new Dimension(300,150));
                port.doLayout();
                expression.setSelected(0);
                expression.setSelected(expression.getColumnCount()-1);
                assertTrue(port.getViewRect().contains(expression.getCellRect(0,expression.getColumnCount()-1,true)));
            } finally { calculator.deconstruct(); }
        });
    }

    private static void insertTerm(DataGeneratorCalculator calculator) {
        if (calculator instanceof FunctionCalculator2D image)
            image.insertNewFunction((FunctionTerm2D) new signals.functionterm.ZeroFunctionTerm2D().getDefaultInstance());
        else calculator.createNewFunction();
    }

    private static int countNamedIcons(Container root) {
        int count = 0;
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && button.getToolTipText()!=null) {
                assertEquals(button.getToolTipText(),button.getAccessibleContext().getAccessibleName());
                count++;
            } else if (child instanceof Container c) count += countNamedIcons(c);
        }
        return count;
    }

    private static HorizontalThumbnailList find(Container root) {
        for (Component child : root.getComponents()) {
            if (child instanceof HorizontalThumbnailList result) return result;
            if (child instanceof Container c) {
                var found = find(c);
                if (found != null) return found;
            }
        }
        return null;
    }
}
