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
import signals.operation.ParametricOperation;

//this is a wrapper class so that ParameterEditor can be used as an OperationOptionsPanel. 
@SuppressWarnings("serial")
public class ParameterOptionsPanel extends OperationOptionsPanel implements ParameterUser {
 
	ParametricOperation paramOp; 
	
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
		// Preserve the existing descriptor's line breaks above its fields.
		String descriptor = paramOp.getParamDescriptor().replace("&", "&amp;")
				.replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
		add(new JLabel("<html>" + descriptor + "</html>"), placement);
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
				scaleModel = new SpinnerNumberModel(paramOp.getValue(i), -100000.0, 100000.0, 0.1);
			}
			ParameterEditor editor = new ParameterEditor(5, scaleModel, i, this);
			editor.setAccessibleName(paramOp.getParamName(i));
			if (wholeSamples) restoreInvalidShift(editor);
			JPanel editorPanel = new JPanel(); 
			editorPanel.add( editor );
			editorPanel.setBorder( new TitledBorder( paramOp.getParamName( i )));
			placement.gridx = i;
			add(editorPanel, placement);
			
		}
	
	}

	// A student typing "-1.9" sees a live preview of "-1" on the way.
	// Keep Swing's invalid-entry feedback, then restore the last committed
	// shift on Enter just as the field already does on Escape or focus loss.
	private static void restoreInvalidShift(ParameterEditor editor) {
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
		updateInterface();
	}
}
