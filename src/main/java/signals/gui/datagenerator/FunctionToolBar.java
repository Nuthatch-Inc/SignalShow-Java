package signals.gui.datagenerator;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.ArrayList;
import java.util.Arrays;

import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JToggleButton;

import signals.core.Core;
import signals.core.Function;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public abstract class FunctionToolBar extends DataGeneratorToolBar implements GUIEventListener {

	protected Function function;
	private JLabel repair;
	JToggleButton editPartAButton, editPartBButton;
	protected boolean newStateA;
	protected boolean newStateB;
	public static final String EDIT_A = "EDITA";
	public static final String EDIT_B = "EDITB";

	public FunctionToolBar( Function function ) {

		this(); 
		this.function = function; 
		newStateA = newStateB = false; 
	}
	
	@Override
	public void deconstruct() {
		function = null;
		repair = null;
		super.deconstruct();
	}

	@Override
	public Function getFunction() {
		return function;
	}
	
	public FunctionToolBar() {

		super();
		newStateA = newStateB = true; 
		
	}
	
	public boolean isNewStateA() {
		return newStateA;
	}

	public void setNewStateA(boolean newStateA) {
		this.newStateA = newStateA;
	}

	public boolean isNewStateB() {
		return newStateB;
	}

	public void setNewStateB(boolean newStateB) {
		this.newStateB = newStateB;
	}

	@Override
	public void setShowableState(String state) {
		
		function.setShowState(state); 
	}

	public boolean isEditable() {
		
		return true; 
	}
	
	/** Keep imported or calculated sizes visible without changing the creation presets. */
	protected static JComboBox<Integer> dimensionSelector(int selected, int... dimensions) {
		var choices = new ArrayList<>(Arrays.asList(Core.getFunctionCreationOptions().getAvailableDimensions()));
		if (!choices.contains(selected)) choices.add(selected);
		for (int value : dimensions) if (!choices.contains(value)) choices.add(value);
		JComboBox<Integer> selector = new JComboBox<>(choices.toArray(Integer[]::new));
		selector.setSelectedItem(selected);
		return selector;
	}

	protected void showFunctionEditor(JPanel panel) {
		repair = new JLabel();
		repair.setBorder(Core.getBorders().getEmptyBorder());
		panel.add(repair, BorderLayout.SOUTH);
		updateViews();
		setContent(panel, openTab);
	}

	// Insertion and deletion also change the selection. Compare the actual
	// expression before deciding that a selection is only navigation.
	protected boolean selectionOnly(GUIEvent event) {
		if (event.getDescriptor() != GUIEvent.Descriptor.EXISTING_SELECTED
				&& event.getDescriptor() != GUIEvent.Descriptor.NON_SELECTED) return false;
		if (!(event.getSource() instanceof DataGeneratorCalculator calculator)) return false;
		var part = EDIT_A.equals(openTab) ? function.getPartA() : function.getPartB();
		return Arrays.equals(calculator.getCodeList(), part.getCombineTermsRule().getInfix());
	}

	protected void sourceChanged() {
		boolean wasComplete = plotButton.isEnabled();
		updateViews();
		if (wasComplete != plotButton.isEnabled() && Core.getGUI() != null)
			Core.getGUI().refreshInputActions();
		refreshLibrary();
	}

	private void updateViews() {
		String a = function.getPartA().problem(), b = function.getPartB().problem();
		boolean ready = a == null && b == null;
		for (var button : buttons) {
			if (button != editPartAButton && button != editPartBButton) button.setEnabled(ready);
		}
		if (repair == null) return;
		if (!ready) {
			boolean first = a != null && (b == null || EDIT_A.equals(openTab));
			repair.setText(first ? getPartAName() + " — " + a : getPartBName() + " — " + b);
		}
		repair.setVisible(!ready);
	}

	protected void refreshLibrary() {
		Core.getFunctionList().refresh();
	}

	public void setNewState( boolean tf ) {
		
		newStateA = newStateB = tf; 
	}
	
	@Override
	public String getFFTTitle() {
		
		return "FFT";
	}

	@Override
	public String getHistogramTitle() {
	
		return "Histogram";
	}

	@Override
	public String getPlotTitle() {
	
		return "Plot";
	}
	
	public void addButtons() {
		
		editPartAButton = new JToggleButton( new editPartAAction() ); 
		editPartBButton = new JToggleButton( new editPartBAction() ); 
		buttons.add( editPartAButton ); 
		buttons.add( editPartBButton );
		super.addButtons(); 
	}
	
	public void selectButton(String buttonCode) {
        if (buttonCode.equals(EDIT_A)) {
            editPartAButton.setSelected(true);
            editPartA();
        } else if (buttonCode.equals(EDIT_B)) {
            editPartBButton.setSelected(true);
            editPartB();
        } else {
            super.selectButton(buttonCode);
        }
	}

	// A view can read the samples before Swing delivers focus loss to a
	// spinner. Settle the current term while its channel still owns edits.
	protected abstract void finishEditing();

	@Override
	public void plotHistogram() {
		finishEditing();
		super.plotHistogram();
	}

	public abstract String getPartAName();

	public abstract void editPartA(); 

	public abstract String getPartBName();

	public abstract void editPartB(); 
	
	public class editPartAAction extends AbstractAction {

		public editPartAAction() {

			super("Edit " + getPartAName(), ResourceLoader.createImageIcon("/guiIcons/editA.png"));
		}

		public void actionPerformed(ActionEvent e) {
			
			editPartA(); 

		}

	}
	
	public class editPartBAction extends AbstractAction {

		public editPartBAction() {

			super("Edit " + getPartBName(), ResourceLoader.createImageIcon("/guiIcons/editB.png"));
		}

		public void actionPerformed(ActionEvent e) {
			
			editPartB(); 

		}

	}

}
