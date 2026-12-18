package signals.demo;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.JPanel;
import signals.gui.plot.ImageDisplayPanel;

/** Keep both views beside the controls when the library leaves little horizontal space. */
final class FrequencyDemoPanels {
    private FrequencyDemoPanels() {}

    static void install(JPanel demo, ImageDisplayPanel frequency, ImageDisplayPanel spatial, JPanel controls) {
        frequency.fitPreviewToEditor();
        spatial.fitPreviewToEditor();
        var grid = new GridLayout(1, 2, 4, 4);
        var views = new JPanel(grid) {
            @Override public void doLayout() {
                int minimum = frequency.getMinimumSize().width + spatial.getMinimumSize().width + grid.getHgap();
                grid.setRows(getWidth() >= minimum ? 1 : 2);
                super.doLayout();
            }
        };
        views.add(frequency);
        views.add(spatial);
        var column = new JPanel(new BorderLayout());
        column.add(controls, BorderLayout.NORTH);
        demo.setLayout(new BorderLayout(4, 0));
        demo.add(views, BorderLayout.CENTER);
        demo.add(column, BorderLayout.EAST);
    }
}
