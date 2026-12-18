package signals.gui.plot;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.util.ArrayList;
import java.text.DecimalFormat;

import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import signals.core.Core;

@SuppressWarnings("serial")
public abstract class DisplayCursorPanel extends JPanel {

	protected JPanel titleBar;
	protected JPanel toolBar;
	protected boolean hasToolBar;
	boolean hasTitleBar;
	protected boolean cursorModeOn;
	protected ArrayList<Component> titlebarComponents;
	protected JCheckBox unwrapPhaseCheckBox;
	protected JCheckBox logMagnitudeCheckBox;
	protected JCheckBox squaredMagnitudeCheckBox;
	protected Dimension displayDimension;

	public DisplayCursorPanel() {
		super();
	}
	
	public abstract void sizeChanged(); 

	public DisplayCursorPanel(LayoutManager arg0) {
		super(arg0);
	}

	public DisplayCursorPanel(boolean arg0) {
		super(arg0);
	}

	public DisplayCursorPanel(LayoutManager arg0, boolean arg1) {
		super(arg0, arg1);
	}

	/**
	 * @return the phaseUnwrapped
	 */
	public boolean isPhaseUnwrapped() {
		
		if( unwrapPhaseCheckBox == null ) return false; 
		return unwrapPhaseCheckBox.isSelected();
	}

	/**
	 * @param phaseUnwrapped the phaseUnwrapped to set
	 */
	public void setPhaseUnwrapped(boolean phaseUnwrapped) {
		if( unwrapPhaseCheckBox != null ) unwrapPhaseCheckBox.setSelected(phaseUnwrapped);
	}

	/**
	 * @return the logMagnitude
	 */
	public boolean isLogMagnitude() {
		
		if( logMagnitudeCheckBox == null ) return false; 
		return logMagnitudeCheckBox.isSelected();
	}

	/**
	 * @param logMagnitude the logMagnitude to set
	 */
	public void setLogMagnitude(boolean logMagnitude) {
		if( logMagnitudeCheckBox != null ) logMagnitudeCheckBox.setSelected(logMagnitude);
	}

	public boolean isSquaredMagnitude() {
		
		if( squaredMagnitudeCheckBox == null ) return false; 
		return squaredMagnitudeCheckBox.isSelected();
	}

	public void setSquaredMagnitude(boolean squaredMagnitude) {
		if( squaredMagnitudeCheckBox != null ) squaredMagnitudeCheckBox.setSelected(squaredMagnitude);
	}

	protected JButton addCursorButton(Action action, String name) {
		var button = new JButton(action);
		button.setToolTipText(name);
		button.getAccessibleContext().setAccessibleName(name);
		toolBar.add(button);
		return button;
	}

	protected JButton cursorButton;

	void focusCursorButton() {
		if (cursorButton != null) cursorButton.requestFocusInWindow();
	}

	private final DecimalFormat scientific = new DecimalFormat("0.###E0");

	/** A compact three-decimal label can turn a nonzero sample into zero. */
	protected String reading(double value) {
		double magnitude = Math.abs(value);
		if (magnitude > 0 && (magnitude < .01 || magnitude >= 1e6)) return scientific.format(value);
		return Core.getDisplayOptions().getFormat().format(value);
	}

	protected void showReading(JLabel label, String compact, String full) {
		label.setText(compact);
		label.setToolTipText(full);
		label.getAccessibleContext().setAccessibleDescription(full);
	}

	public abstract void setCursorLabels(); 
	
	public abstract void setTitleLabels();

}
