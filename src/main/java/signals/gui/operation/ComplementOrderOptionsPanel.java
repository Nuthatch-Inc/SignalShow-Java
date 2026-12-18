package signals.gui.operation;

import java.text.ParseException;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.text.DefaultFormatter;
import javax.swing.text.DefaultFormatterFactory;
import signals.operation.ComplementFilterOp;

/** A filter order counts terms. Decimal increments cannot change it reliably. */
@SuppressWarnings("serial")
public final class ComplementOrderOptionsPanel extends OperationOptionsPanel {
    public ComplementOrderOptionsPanel(ComplementFilterOp operation) {
        super(operation);
        JSpinner spinner = new JSpinner(new SpinnerNumberModel((int) operation.getValue(0), 0, Integer.MAX_VALUE, 1));
        var field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        // Parse the entire field so a partial or fractional entry cannot silently
        // change the graph. Only applied whole numbers survive a focus change.
        var formatter = new DefaultFormatter() {
            @Override public Object stringToValue(String text) throws ParseException {
                try {
                    int n = Integer.parseInt(text.trim());
                    if (n >= 0) return n;
                } catch (NumberFormatException invalid) {
                    // Leave incomplete edits in the field until commit or focus loss.
                }
                throw new ParseException("Enter a nonnegative whole number.", 0);
            }
        };
        formatter.setOverwriteMode(false);
        formatter.setCommitsOnValidEdit(true);
        field.setFormatterFactory(new DefaultFormatterFactory(formatter));
        field.setColumns(10);
        String name = operation.getParamName(0);
        JLabel label = new JLabel(name);
        label.setLabelFor(spinner);
        spinner.getAccessibleContext().setAccessibleName(name);
        field.getAccessibleContext().setAccessibleName(name);
        JPanel row = new JPanel();
        row.add(label);
        row.add(spinner);
        add(row);
        spinner.addChangeListener(event -> {
            operation.setValue(0, ((Number) spinner.getValue()).intValue());
            updateInterface();
        });
    }
}
