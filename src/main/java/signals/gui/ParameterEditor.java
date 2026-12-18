package signals.gui;

import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.ParsePosition;

import javax.swing.AbstractAction;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.JSpinner;
import javax.swing.JFormattedTextField;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import signals.core.StringConversions;

@SuppressWarnings("serial")
public class ParameterEditor extends JSpinner implements DocumentListener, FocusListener {

	int index; 

	String oldVal; 

	ParameterUser dependent; 

	JFormattedTextField textField;

	public ParameterEditor( int cols, SpinnerNumberModel model, int index, ParameterUser dependent ) {	

		super( model );
		
		textField = configureNumberField(this, cols);
		this.index = index; 
		this.dependent = dependent;
		textField.getDocument().addDocumentListener( this );
		textField.addFocusListener( this );
		oldVal = textField.getText();
	}

	/** Finish pending typing before the same editor starts showing a different term. */
	public void finishEdit() {
		if (oldVal.equals(textField.getText())) return; // Already applied by the live preview.
		try {
			commitEdit();
		} catch (ParseException invalid) {
			textField.setValue(getValue());
		}
	}

	/** Use for a value that also changes another field's legal range. */
	public void updateOnCommit() {
		textField.getDocument().removeDocumentListener(this);
		addChangeListener(event -> {
			oldVal = textField.getText();
			dependent.parameterChanged(index, getValue().toString());
		});
	}

	// A student typing "200000" sees a live preview of "20000" on the way.
	// Keep Swing's invalid-entry feedback, then restore the last committed
	// value on Enter just as the field already does on Escape or focus loss.
	public void restoreInvalidOnEnter() {
		var actions = textField.getActionMap();
		var submit = actions.get(JTextField.notifyAction);
		actions.put(JTextField.notifyAction, new AbstractAction() {
			@Override public boolean isEnabled() { return submit.isEnabled(); }
			@Override public void actionPerformed(ActionEvent event) {
				submit.actionPerformed(event);
				if (!textField.isEditValid()) {
					textField.setValue(ParameterEditor.this.getValue());
					textField.selectAll();
				}
			}
		});
	}

	/** Use the same numeric validation for live previews and commit-only spinners. */
	public static JFormattedTextField configureNumberField(JSpinner spinner, int cols) {
		var model = (SpinnerNumberModel) spinner.getModel();
		var editor = (JSpinner.NumberEditor) spinner.getEditor();
		var format = editor.getFormat();
		format.setStrict(true);
		var textField = editor.getTextField();
		// Swing's default integer formatter truncates a fractional value on
		// commit. Let Enter, focus changes and live previews validate identically.
		var formatter = new NumberFormatter(format) {
			@Override public String valueToString(Object value) throws ParseException {
				// Committing republishes the formatted text to the live calculation.
				return value instanceof Double number ? StringConversions.parameter(number, format)
						: super.valueToString(value);
			}

			@Override public Object stringToValue(String text) throws ParseException {
				return parseNumber(text.trim(), format, model);
			}
		};
		textField.setFormatterFactory(new DefaultFormatterFactory(formatter));
		textField.setColumns(cols);
		// A macOS file chooser can report a permanent loss after it closes,
		// followed immediately by return to this field. A transfer to another
		// editor should still commit or revert in the usual Swing way.
		textField.addFocusListener(new java.awt.event.FocusAdapter() {
			private int previous = -1;

			@Override public void focusLost(FocusEvent event) {
				if (event.getCause() != FocusEvent.Cause.CLEAR_GLOBAL_FOCUS_OWNER || previous != -1) return;
				previous = textField.getFocusLostBehavior();
				textField.setFocusLostBehavior(JFormattedTextField.PERSIST);
			}

			@Override public void focusGained(FocusEvent event) {
				if (previous == -1) return;
				textField.setFocusLostBehavior(previous);
				previous = -1;
			}
		});
		return textField;
	}

	@Override public Object getNextValue() { return step(true); }
	@Override public Object getPreviousValue() { return step(false); }

	// The controls specify decimal steps. Binary addition can display
	// 0.30000000000000004 or even reject the step when the maximum is 0.3.
	private Object step(boolean forward) {
		var model = (SpinnerNumberModel) getModel();
		if (!(model.getNumber() instanceof Double current) || !Double.isFinite(current)) {
			return forward ? super.getNextValue() : super.getPreviousValue();
		}
		var amount = BigDecimal.valueOf(model.getStepSize().doubleValue());
		var next = BigDecimal.valueOf(current).add(forward ? amount : amount.negate()).doubleValue();
		return inRange(next, model) ? next : null;
	}

	/** Associate the visible label with the spinner and name its editable child. */
	public void setLabel(JLabel label) {
		label.setLabelFor(this);
		setAccessibleName(label.getText());
	}

	/** Name both the numeric control and its editable child for assistive tools. */
	public void setAccessibleName(String name) {
		getAccessibleContext().setAccessibleName(name);
		textField.getAccessibleContext().setAccessibleName(name);
	}

	public void changedUpdate(DocumentEvent e) {}

	public void insertUpdate(DocumentEvent e) {
		
		//if( !editable ) return; 
		if( !textField.getText().equals( oldVal ) ) {

			changeDependent();
		}

	}

	//not necessary to implement
	public void removeUpdate(DocumentEvent e) { 
		
		if( !textField.getText().equals( oldVal ) ) {

			changeDependent();
		}
	}

	public void setText( String text ) {

		textField.setText(text);
	}

	/** Keep plot gestures, the on-screen value and the next spinner step in sync. */
	public void setNumber(double value) {
		var model = (SpinnerNumberModel) getModel();
		if (!inRange(value, model)) return;
		// The text may still hold an uncommitted keyboard edit, even if the
		// spinner model already has the requested value.
		if (model.getNumber() instanceof Integer) {
			if (value == (int) value) textField.setValue((int) value);
		} else {
			textField.setValue(value);
		}
	}

	public void changeDependent() {
		String text = textField.getText();
		String trimmed = text.trim();
		if (trimmed.isEmpty()) return;

		// ParameterUser expects Java numeric literals, even when the spinner
		// publishes formatted text with localized grouping and decimal separators.
		try {
			Number number = (Number) textField.getFormatter().stringToValue(trimmed);
			dependent.parameterChanged(index, number.toString());
			oldVal = text;
		} catch (ParseException partialEdit) {
			// The next keystroke can still complete the number.
		}
	}

	private static Number parseNumber(String text, DecimalFormat format, SpinnerNumberModel model)
			throws ParseException {
		var position = new ParsePosition(0);
		// Strict DecimalFormat requires groups even when the student types
		// no thousands separators. Accept ungrouped entries as well.
		char group = format.getDecimalFormatSymbols().getGroupingSeparator();
		if (format.isGroupingUsed() && (text.indexOf(group) < 0
				|| text.startsWith("0" + group) || text.startsWith("-0" + group))) {
			format = (DecimalFormat) format.clone();
			format.setGroupingUsed(false);
		}
		Number parsed = format.parse(text, position);
		if (parsed == null || position.getIndex() != text.length()) {
			// Plot gestures and demos may supply unformatted scientific notation.
			try {
				parsed = Double.valueOf(text);
			} catch (NumberFormatException partialEdit) {
				throw new ParseException("Enter a number.", position.getIndex());
			}
		}
		double value = parsed.doubleValue();
		if (!inRange(value, model)) {
			throw new ParseException("Value out of range.", 0);
		}
		if (model.getNumber() instanceof Integer) {
			if (value != parsed.intValue()) throw new ParseException("Enter a whole number.", 0);
			return parsed.intValue();
		}
		return value;
	}

	private static boolean inRange(double value, SpinnerNumberModel model) {
		return Double.isFinite(value)
				&& (!(model.getMinimum() instanceof Number min) || value >= min.doubleValue())
				&& (!(model.getMaximum() instanceof Number max) || value <= max.doubleValue());
	}

	public void focusGained(FocusEvent e) {
		scrollRectToVisible(new java.awt.Rectangle(getSize()));
	}

	public void focusLost(FocusEvent e) {
		// A file dialog temporarily owns the keyboard. Cancel must keep a blank edit blank.
		if (e.isTemporary() || e.getCause() == FocusEvent.Cause.CLEAR_GLOBAL_FOCUS_OWNER) return;

		String text = textField.getText(); 
		String trimmed = text.trim();
		if (trimmed.length() == 0) { 
			textField.setText( oldVal );
		}

	}
}
