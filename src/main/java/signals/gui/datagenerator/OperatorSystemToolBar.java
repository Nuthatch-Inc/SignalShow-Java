package signals.gui.datagenerator;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.JToggleButton;

import signals.core.Function;
import signals.core.OperatorSystem;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public abstract class OperatorSystemToolBar extends DataGeneratorToolBar {

	OperatorSystem system; 
	JToggleButton editButton; 

	public static final String EDIT = "EDIT"; 
	
	public OperatorSystemToolBar(OperatorSystem system) {
		super();
		this.system = system;
	}
	
	

	@Override
	public void deconstruct() {
		// The incoming toolbar can read a linked calculation before this view is removed.
		if (content instanceof CreateOperationSystemPanel editor) editor.finishEditing();
		system = null;
		super.deconstruct();
	}

	@Override
	public void setShowableState(String state) {
		
		system.setShowState(state); 
	}

	public void addButtons() {

		editButton = new JToggleButton( new editAction() ); 
		buttons.add( editButton ); 
		super.addButtons(); 
	}

	public void selectButton(String buttonCode) {
		
		if( buttonCode.equals(PLOT) ) {
			
			plotButton.setSelected(true); 
			plot(); 
			
		} else if( buttonCode.equals(FFT) ) {
			
			fftButton.setSelected(true); 
			plotFFT(); 
			
		} else if( buttonCode.equals(EDIT) ) {
			
			editButton.setSelected(true); 
			edit();
			
		} else if( buttonCode.equals(HISTOGRAM) ) {
			
			histogramButton.setSelected(true); 
			plotHistogram();
		}

	}
	
	@Override
	public String getFFTTitle() {
		
		return "FFT of Result";
	}

	@Override
	public String getHistogramTitle() {
	
		return "Histogram of Result";
	}

	@Override
	public String getPlotTitle() {
	
		return "Plot of Result";
	}
	
	/** Keep unavailable/incomplete results in their editable expression. */
	protected Function getResultForView() {
		Function result = getFunction();
		if (result != null && content instanceof CreateOperationSystemPanel editor) {
			editor.finishEditing();
			result = getFunction();
		}
		if (result == null) {
			editButton.setSelected(true);
			if (!(content instanceof CreateOperationSystemPanel)) edit();
		}
		return result;
	}

	@Override
	public void plotHistogram() {
		if (getResultForView() != null) super.plotHistogram();
	}

	public abstract void edit(); 

	public void GUIEventOccurred(GUIEvent e) {
		// TODO Auto-generated method stub

	}

	@Override
	public Function getFunction() {
	
		return system.getFunction(); 
	}

	public class editAction extends AbstractAction {

		public editAction() {

			super("Edit System", ResourceLoader.createImageIcon("/guiIcons/editA.png"));
		}

		public void actionPerformed(ActionEvent e) {

			if (!(content instanceof CreateOperationSystemPanel)) edit();

		}

	}

}
