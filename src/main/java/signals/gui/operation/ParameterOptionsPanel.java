package signals.gui.operation;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.TitledBorder;

import signals.core.Operation;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.operation.ClipOp;
import signals.operation.ParametricOperation;

//this is a wrapper class so that ParameterEditor can be used as an OperationOptionsPanel. 
@SuppressWarnings("serial")
public class ParameterOptionsPanel extends OperationOptionsPanel implements ParameterUser {
 
	private final ParametricOperation paramOp;
	private final JLabel description = new JLabel();
	
	public ParameterOptionsPanel(Operation dependent) {
		this(dependent, false);
	}

	public static ParameterOptionsPanel wholeSamples(Operation dependent) {
		return new ParameterOptionsPanel(dependent, true);
	}

	private ParameterOptionsPanel(Operation dependent, boolean wholeSamples) {
		super(dependent);
		
		paramOp = (ParametricOperation)dependent; 
		
		setLayout(new GridBagLayout());
		GridBagConstraints placement = new GridBagConstraints();
		placement.gridx = 0;
		placement.gridy = 0;
		placement.gridwidth = GridBagConstraints.REMAINDER;
		placement.anchor = GridBagConstraints.WEST;
		placement.insets = new Insets(5, 5, 5, 5);
		updateDescription();
		add(description, placement);
		placement.gridy = 1;
		placement.gridwidth = 1;
		placement.weightx = 1;
		placement.fill = GridBagConstraints.HORIZONTAL;
		
		for( int i = 0; i < paramOp.getNumParams(); ++i ) {
			
			SpinnerNumberModel scaleModel;
			if (wholeSamples) {
				int shift = (int)paramOp.getValue(i);
				// A saved shift can exceed the usual editing range.
				scaleModel = new SpinnerNumberModel(shift, Math.min(-100000, shift), Math.max(100000, shift), 1);
			} else {
				scaleModel = decimalModel(i);
			}
			int columns = !wholeSamples && paramOp.getNumParams() == 2 ? 8 : 5;
			ParameterEditor editor = new ParameterEditor(columns, scaleModel, i, this);
			editor.setAccessibleName(paramOp.getParamName(i));
			restoreInvalidEdit(editor);
			JPanel editorPanel = new JPanel(); 
			editorPanel.add( editor );
			editorPanel.setBorder( new TitledBorder( paramOp.getParamName( i )));
			placement.gridx = i;
			add(editorPanel, placement);
			
		}
	
	}

	private void updateDescription() {
		String descriptor = paramOp.getParamDescriptor().replace("&", "&amp;")
				.replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
		description.setText("<html>" + descriptor + "</html>");
	}

	private SpinnerNumberModel decimalModel(int index) {
		double value = paramOp.getValue(index);
		// Include earlier project values outside the range for new edits.
		double low = Math.min(-100000, value), high = Math.max(100000, value);
		if (!(paramOp instanceof ClipOp)) return new SpinnerNumberModel(value, low, high, .1);

		// Keep Clip ordered. A reversed saved pair may move toward a valid range
		// without changing either value simply by reopening the project.
		return new SpinnerNumberModel(value, low, high, .1) {
			@Override public Comparable<?> getMaximum() {
				return index == 0 ? Math.max(getNumber().doubleValue(), Math.min(high, paramOp.getValue(1))) : high;
			}

			@Override public Comparable<?> getMinimum() {
				return index == 1 ? Math.min(getNumber().doubleValue(), Math.max(low, paramOp.getValue(0))) : low;
			}
		};
	}

	// A student typing "200000" sees a live preview of "20000" on the way.
	// Keep Swing's invalid-entry feedback, then restore the last committed
	// value on Enter just as the field already does on Escape or focus loss.
	private static void restoreInvalidEdit(ParameterEditor editor) {
		var field = ((JSpinner.NumberEditor)editor.getEditor()).getTextField();
		var actions = field.getActionMap();
		var submit = actions.get(JTextField.notifyAction);
		actions.put(JTextField.notifyAction, new AbstractAction() {
			@Override public boolean isEnabled() { return submit.isEnabled(); }
			@Override public void actionPerformed(ActionEvent event) {
				submit.actionPerformed(event);
				if (!field.isEditValid()) {
					field.setValue(editor.getValue());
					field.selectAll();
				}
			}
		});
	}

	public void parameterChanged(int index, String newVal) {
		
		paramOp.setValue(index, Double.parseDouble(newVal));
		if (paramOp instanceof ClipOp) updateDescription();
		updateInterface();
	}
}
