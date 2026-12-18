package signals.gui.datagenerator;

import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.Box;
import javax.swing.JComponent;
import signals.gui.SpringUtilities;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Keep the plot and each numeric field reachable in a short or narrow editor. */
@SuppressWarnings("serial")
final class FunctionEditingPane extends JScrollPane {
    FunctionEditingPane(JComponent choices, JComponent editor) {
        setBorder(null);
        if (choices instanceof DataGeneratorSelectorPanel selector) selector.allowStackedHelp();
        var row = new JPanel(null) {
            private int listWidth() {
                return choices instanceof DataGeneratorSelectorPanel selector ? selector.listWidth() : 200;
            }

            @Override public Dimension getPreferredSize() {
                Dimension size = editor.getMinimumSize();
                return new Dimension(listWidth() + size.width, Math.max(240, size.height));
            }

            @Override public void doLayout() {
                // Give unused editor space to Help until it reaches its usual width.
                int left = Math.min(choices.getPreferredSize().width, getWidth() - editor.getPreferredSize().width);
                left = Math.max(listWidth(), left);
                choices.setBounds(0, 0, left, getHeight());
                editor.setBounds(left, 0, getWidth() - left, getHeight());
            }
        };
        row.add(choices);
        row.add(editor);
        setViewportView(row);
        getHorizontalScrollBar().setUnitIncrement(20);
        getVerticalScrollBar().setUnitIncrement(20);
    }

    /** Two label/control pairs per row fit next to the selector at compact sizes. */
    static void layoutImageParameters(JPanel fields) {
        int columns = 4;
        int rows = (fields.getComponentCount() + columns - 1) / columns;
        while (fields.getComponentCount() < rows * columns) fields.add(Box.createHorizontalStrut(0));
        SpringUtilities.makeCompactGrid(fields, rows, columns, 4, 2, 4, 2);
        fields.revalidate();
        fields.repaint();
    }

    static void fitPlot(JPanel plotPanel) {
        // Keep the familiar plot size on a large screen. Make room for the
        // controls on a small screen instead of clipping the plot or fields.
        plotPanel.setLayout(new FlowLayout() {
            @Override public void layoutContainer(Container parent) {
                if (parent.getComponentCount() == 0) return;
                var view = parent.getComponent(0);
                var size = view.getPreferredSize();
                int w = Math.min(size.width, parent.getWidth());
                int h = Math.min(size.height, parent.getHeight());
                view.setBounds((parent.getWidth() - w) / 2, (parent.getHeight() - h) / 2, w, h);
            }
        });
    }
}
