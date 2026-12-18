package signals.operation;

import signals.core.Function;
import signals.core.Operation;
import signals.gui.operation.CheckBoxOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

/** Shared controls and result text for whole-sample translations. */
final class Translation {
    private Translation() {}

    static OperationOptionsPanel options(Operation operation) {
        var panel = new OperationOptionsPanel(operation);
        panel.add(ParameterOptionsPanel.wholeSamples(operation));
        panel.add(new CheckBoxOptionsPanel(operation, "wrap around"));
        return panel;
    }

    static String name(Function input, int dx, int dy, boolean wrap) {
        String shift = dx == 0 && dy != 0 ? "" : distance(dx, "right", "left");
        if (dy != 0) shift += (dx == 0 ? "" : ", ") + distance(dy, "up", "down");
        String boundary = wrap ? "wrap around" : "zero fill";
        return "Translate [" + shift + ", " + boundary + "](" + input.getCompactDescriptor() + ")";
    }

    private static String distance(int amount, String positive, String negative) {
        if (amount == 0) return "0 samples";
        long count = Math.abs((long)amount);
        return count + (count == 1 ? " sample " : " samples ") + (amount > 0 ? positive : negative);
    }
}
