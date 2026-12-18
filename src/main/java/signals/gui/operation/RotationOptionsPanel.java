package signals.gui.operation;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SpinnerNumberModel;
import signals.gui.ParameterEditor;
import signals.operation.RotateOp2D;

@SuppressWarnings("serial")
public final class RotationOptionsPanel extends OperationOptionsPanel {
    public RotationOptionsPanel(RotateOp2D rotate) {
        super(rotate);
        setLayout(new GridBagLayout());
        setAlignmentX(LEFT_ALIGNMENT);
        var model = new SpinnerNumberModel(rotate.getValue(0), -100000., 100000., .1);
        var angle = new ParameterEditor(5, model, 0, (index, text) -> {
            rotate.setValue(index, Double.parseDouble(text));
            updateInterface();
        });
        angle.setAccessibleName(rotate.getParamName(0));
        addRow(0, rotate.getParamName(0), angle);

        var direction = new JComboBox<>(new String[]{"Clockwise", "Counterclockwise"});
        direction.setSelectedIndex(rotate.isCounterclockwise() ? 1 : 0);
        direction.addActionListener(event -> {
            rotate.setCounterclockwise(direction.getSelectedIndex() == 1);
            updateInterface();
        });
        addRow(1, "Positive angles", direction);

        var pivot = new JComboBox<>(new String[]{"Image midpoint", "Center sample"});
        pivot.setSelectedIndex(rotate.isSamplePivot() ? 1 : 0);
        pivot.addActionListener(event -> {
            rotate.setSamplePivot(pivot.getSelectedIndex() == 1);
            updateInterface();
        });
        addRow(2, "Pivot", pivot);
    }

    private void addRow(int row, String text, JComponent control) {
        JLabel label = new JLabel(text);
        label.setLabelFor(control);
        control.getAccessibleContext().setAccessibleName(text);
        var cell = new GridBagConstraints();
        cell.gridy = row;
        cell.anchor = GridBagConstraints.LINE_START;
        cell.insets = new Insets(2, 4, 2, 4);
        add(label, cell);
        cell.weightx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        add(control, cell);
    }
}
