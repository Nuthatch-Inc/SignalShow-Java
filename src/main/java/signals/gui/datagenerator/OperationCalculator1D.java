package signals.gui.datagenerator;

import signals.gui.GUIDimensions;

/** 1D expression strip sized for plot thumbnails. */
@SuppressWarnings("serial")
public class OperationCalculator1D extends OperationCalculator {
    public OperationCalculator1D(GUIEventBroadcaster broadcaster) {
        super(broadcaster);
    }

    @Override public int getListHeight() {
        return GUIDimensions.PLOT_LIST_HEIGHT;
    }
}
