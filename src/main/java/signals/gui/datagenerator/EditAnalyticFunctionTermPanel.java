package signals.gui.datagenerator;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SpringLayout;

import signals.core.DataGenerator;
import signals.core.DataGeneratorTypeModel;
import signals.functionterm.AnalyticFunctionTerm;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.NoiseFunctionTerm1D;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.gui.SpringUtilities;

// Layout: 
// ***:___ ***:___ ***:___
// ***:___ ***:___ ***:___ 
// some ***:___ may be "blank"
@SuppressWarnings("serial")
public abstract class EditAnalyticFunctionTermPanel extends JPanel implements ParameterUser, 
				GUIEventListener {

	public static final int H_SPACE = 10;
	public static final int V_SPACE = 5;
	public static final int H_SIZE = 50;
	public static final int V_SIZE = 20;
	public static final int ROWS = 3;
	public static final int COLS = 6;
	
	protected JPanel paramPanel;
	protected JPanel plotPanel;
	ParameterEditor[] textFields;
	private long fieldGeneration;
	AnalyticFunctionTerm currentFunction;
	
	GUIEventBroadcaster broadcaster; 

	double defaultWidth;
	boolean setDefaultWidth;
	
	//descriptor to broadcast when the editor modifies the data
	GUIEvent.Descriptor modifiedDescriptor; 

	public EditAnalyticFunctionTermPanel( GUIEventBroadcaster broadcaster, GUIEvent.Descriptor modifiedDescriptor ) {
		
		this.broadcaster = broadcaster; 
		broadcaster.addGUIEventListener(this); 
		
		paramPanel = new JPanel( new SpringLayout() );
		
		this.modifiedDescriptor = modifiedDescriptor; 
		
		createEditor(); 
	}
	
	public void constructorLayout() {
		
		//layout
		setLayout( new BorderLayout() ); 
		add( paramPanel, BorderLayout.SOUTH ); 
		
		plotPanel = new JPanel(); 
		add( plotPanel, BorderLayout.CENTER );
		refreshEditor();
	}

	public void refreshEditor() {
		
		plotPanel.removeAll(); 
		plotPanel.add(getEditor()); 
		plotPanel.revalidate();
		plotPanel.repaint();
		
	}
	
	public abstract void createEditor(); 
	
	public abstract JComponent getEditor(); 

	public void setAmplitude(double newAmplitude) {
		
		textFields[currentFunction.getAmplitudeIndex()].setNumber(newAmplitude);
	}

	public void setCenter(double newCenter) {
	
		textFields[currentFunction.getCenterIndex()].setNumber(newCenter);
	}

	public void setWidth(double newWidth) {
		
		//for a halfwidth-defined function, the value in the spinner is twice the stored width
		//get the value in the model and multiply it by 2 for display
		if( currentFunction.isHalfWidthDefined() ) newWidth *= 2.0;
		textFields[currentFunction.getWidthIndex()].setNumber(newWidth);
	}
	
	public void setDefaultWidthOff() {
		
		setDefaultWidth = false; 
	}
	
	public void setDefaultWidthOn( double defaultWidth ) {
		
		this.defaultWidth = defaultWidth; 
		setDefaultWidth = true; 
		if (currentFunction instanceof DataFunctionTerm1D data && data.usesFactor()) return;
		if( currentFunction != null && currentFunction.hasWidth() ) {
			
			if( defaultWidth == 360 || defaultWidth == 90 ) setWidth( 30 ); 
			else if( currentFunction instanceof DataFunctionTerm1D ) setWidth( defaultWidth / 2.0 );
			else if( currentFunction.isHalfWidthDefined() ) setWidth( Math.sqrt(defaultWidth) / 2.0 );
			else setWidth( Math.sqrt(defaultWidth) );
		}
	}
	
	/**
	 * Sets the default width dimension for calculating the width parameter.
	 * This is separate from setIndices() to support polar coordinates where
	 * radial indices are 0 to dimension/2 but width should be based on full dimension.
	 * @param dimension the full dimension to use for width calculation (e.g., 256)
	 */
	public void setDefaultWidthDimension( int dimension ) {
		
		setDefaultWidthOn( dimension );
	}
	
	public void addSelectors() {};

	/** Settle every visible or tabbed numeric form before it loses its term. */
	static void finishEditing(Component view) {
		if (view instanceof EditAnalyticFunctionTermPanel form) {
			if (form.textFields != null) for (var field : form.textFields) field.finishEdit();
			form.fieldGeneration++;
		} else if (view instanceof Container group) {
			for (Component child : group.getComponents()) finishEditing(child);
		}
	}

	public void setFunctionTerm(DataGenerator newTerm) {
		if (currentFunction != newTerm) finishEditing(this);

		boolean needsetup = currentFunction == null
				? newTerm instanceof DataFunctionTerm1D || newTerm instanceof NoiseFunctionTerm1D
				: currentFunction.getClass() != newTerm.getClass();
		
		currentFunction = (AnalyticFunctionTerm)newTerm;
		
		if (setDefaultWidth && currentFunction.hasWidth()
				&& !(currentFunction instanceof DataFunctionTerm1D d && d.usesFactor())) {
			
			//a halfwidth-defined function stores a width value of default width / 2, 
			if( currentFunction instanceof DataFunctionTerm1D ) currentFunction.setWidth( defaultWidth / 2.0 );
			else if( currentFunction.isHalfWidthDefined() ) currentFunction.setWidth( Math.sqrt(defaultWidth) / 2.0 );
			else currentFunction.setWidth( Math.sqrt(defaultWidth) );
		}
		
		refreshParameters();
		if (needsetup) setupEditor();
	}

	protected void refreshParameters() {
		paramPanel.removeAll();
		addSelectors();
		String[] labels = currentFunction.getTypeModel().getParamNames();
		SpinnerNumberModel[] spinnerModels = currentFunction.getSpinnerModels();
		int numPairs = labels.length;
		textFields = new ParameterEditor[numPairs];
		// A focus-loss commit can arrive after this panel has rebound to a
		// different term. Only the current controls can change that term.
		long generation = ++fieldGeneration;
		ParameterUser controls = (index, value) -> {
			if (fieldGeneration == generation) parameterChanged(index, value);
		};
	
		for (int i = 0; i < numPairs; i++) {
			String name = labels[i];
			SpinnerNumberModel model = spinnerModels[i];
			
			if (currentFunction instanceof DataFunctionTerm1D data && data.usesFactor() && i == data.getWidthIndex()) {
				name = "Scale";
				model = new SpinnerNumberModel(data.getScaleFactor(), Double.MIN_VALUE, Double.MAX_VALUE, 0.1);
			} else if (currentFunction.isHalfWidthDefined() && i == currentFunction.getWidthIndex()) {
				// The model stores the half-width. The editor displays the full span.
				model.setValue(model.getNumber().doubleValue() * 2);
				if (currentFunction instanceof DataFunctionTerm1D) model.setMinimum(1.0);
			}
			// The preview already ignores nonpositive widths. Reject them on
			// commit too so the displayed period stays tied to the calculation.
			if (currentFunction.hasWidth() && i == currentFunction.getWidthIndex()
					&& model.getNumber() instanceof Double
					&& model.getMinimum() instanceof Number min && min.doubleValue() <= 0) {
				model.setMinimum(currentFunction.isHalfWidthDefined() ? 2 * Double.MIN_VALUE : Double.MIN_VALUE);
			}
			JLabel l = new JLabel(name + ": ", JLabel.TRAILING);
			paramPanel.add(l);
			textFields[i] = new ParameterEditor(3, model, i, controls);
			textFields[i].setLabel(l);
			paramPanel.add(textFields[i]);
		}
	
		int numBlank = ROWS*COLS - paramPanel.getComponentCount();
	
		for (int i = 0; i < numBlank; i++) {
	
			paramPanel.add( Box.createHorizontalStrut( H_SIZE ) );
		}
	
		SpringUtilities.makeCompactGrid(paramPanel,
				ROWS, COLS, 		//rows, cols
				H_SPACE, V_SPACE,        //initX, initY
				H_SPACE, V_SPACE);       //xPad, yPad
	
		paramPanel.revalidate();
		paramPanel.repaint();
		
	}
	
	public abstract void setupEditor();

	@SuppressWarnings("unchecked")
	public void parameterChanged(int index, String newValue) {
		
		DataGeneratorTypeModel model = currentFunction.getTypeModel();
		Class[] classes =  model.getParamClasses();
		
		if( classes[index] == Integer.class ) {
			
			((DataGenerator)currentFunction).setParameter( Integer.parseInt(newValue), index );
			
		} else {
		
			double value = Double.parseDouble(newValue);
			//for a halfwidth-defined function, the value in the spinner is twice the stored width
			//get the value in the spinner and divide it by 2 before storing. 
			if( currentFunction.hasWidth() && index == currentFunction.getWidthIndex() ) {
				
				if (value <= 0) return;
				if (currentFunction instanceof DataFunctionTerm1D data && data.usesFactor()) {
					data.setScaleFactor(value);
					updateDependents();
					return;
				}
				if( currentFunction.isHalfWidthDefined() ) value /= 2;
			}
			
			((DataGenerator)currentFunction).setParameter( value, index );
		}
		
		updateDependents();
	}
	
	public void updateDependents() {
		
		broadcaster.broadcast(this, modifiedDescriptor, currentFunction);
	}
	
}
