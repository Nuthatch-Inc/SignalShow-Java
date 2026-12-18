package signals.gui.datagenerator;

import signals.gui.GUIDimensions;

/** 2D expression strip sized for image thumbnails. */
@SuppressWarnings("serial")
public class OperationCalculator2D extends OperationCalculator {
    public OperationCalculator2D(GUIEventBroadcaster broadcaster) {
        super(broadcaster);
    }

    @Override public int getListHeight() {
        return GUIDimensions.LIST_WIDTH;
    }
}
