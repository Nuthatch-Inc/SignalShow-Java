package signals.gui;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.ParsePosition;

import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JFormattedTextField;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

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

	/** Use the same numeric validation for live previews and commit-only spinners. */
	public static JFormattedTextField configureNumberField(JSpinner spinner, int cols) {
		var model = (SpinnerNumberModel) spinner.getModel();
		var editor = (JSpinner.NumberEditor) spinner.getEditor();
		var format = editor.getFormat();
		format.setStrict(true);
		// Swing republishes the formatted text on commit. Rounding it like an
		// axis label would replace the value already used by the live preview.
		// Outside this range valueToString uses scientific notation. Within
		// it, 17 significant digits plus leading fractional zeros suffice.
		if (model.getNumber() instanceof Double) format.setMaximumFractionDigits(23);
		var textField = editor.getTextField();
		// Swing's default integer formatter truncates a fractional value on
		// commit. Let Enter, focus changes and live previews validate identically.
		var formatter = new NumberFormatter(format) {
			@Override public String valueToString(Object value) throws ParseException {
				if (value instanceof Double number && number != 0
						&& (Math.abs(number) < 1e-6 || Math.abs(number) >= 1e12)) {
					var compact = new DecimalFormat("0.################E0", format.getDecimalFormatSymbols());
					return compact.format(number);
				}
				return super.valueToString(value);
			}

			@Override public Object stringToValue(String text) throws ParseException {
				return parseNumber(text.trim(), format, model);
			}
		};
		textField.setFormatterFactory(new DefaultFormatterFactory(formatter));
		textField.setColumns(cols);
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

	}

	public void focusLost(FocusEvent e) {

		String text = textField.getText(); 
		String trimmed = text.trim();
		if (trimmed.length() == 0) { 
			textField.setText( oldVal );
		}

	}
}
