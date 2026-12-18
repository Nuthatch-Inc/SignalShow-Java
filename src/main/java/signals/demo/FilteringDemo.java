package signals.demo;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import signals.core.Function;
import signals.core.Savable;
import signals.functionterm.AnalyticFunctionTerm1D;
import signals.functionterm.DoubleSlitFunctionTerm1D;
import signals.functionterm.GaussianDoubleSlitFunctionTerm1D;
import signals.functionterm.GaussianFunctionTerm1D;
import signals.functionterm.HighPassFunctionTerm1D;
import signals.functionterm.RectangleFunctionTerm1D;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.AnalyticFunctionEditorPanel;
import signals.operation.TimesOp;

/*
 * Abstract filtering demo allows user to choose low pass, band pass, or high pass filter
 * type ideal or gaussian
 */
@SuppressWarnings("serial")
public abstract class FilteringDemo extends JPanel implements Savable {

	final FilteringSettings settings;
	Function filter; 
	Function input, transform, reconstructed; 
	
	TimesOp timesOp; 
	
	//radiobuttons for filter type
	JRadioButton idealFilterButton, gaussianFilterButton; 
	JRadioButton lpFilterButton, hpFilterButton, bpFilterButton, brFilterButton; 
	
	AnalyticFunctionTerm1D filterTerm; 
	FilterParamPanel filterParamPanel; 
	JPanel filterTypePanel, filterShapePanel, editorPanel; 
	
	public FilteringDemo( Function input ) {
		this(input, new FilteringSettings());
	}

	FilteringDemo(Function input, FilteringSettings settings) {
		this.settings = settings;
		this.input = input; 
		
		setLayout( new BorderLayout() ); 
		
		timesOp = (TimesOp) new TimesOp(null).getDefaultInstance(); 
		
		lpFilterButton = new JRadioButton( "Low Pass"); 
		hpFilterButton = new JRadioButton( "High Pass"); 
		bpFilterButton = new JRadioButton( "Band Pass"); 
		brFilterButton = new JRadioButton( "Band Reject"); 
		
		ButtonGroup filterTypeGroup = new ButtonGroup(); 
		filterTypeGroup.add( lpFilterButton ); 
		filterTypeGroup.add( hpFilterButton ); 
		filterTypeGroup.add( bpFilterButton ); 
		filterTypeGroup.add( brFilterButton ); 
		lpFilterButton.setSelected(true); 
		
		filterTypePanel = new JPanel(); 
		filterTypePanel.setLayout( new BoxLayout(filterTypePanel, BoxLayout.PAGE_AXIS)); 
		filterTypePanel.setBorder(BorderFactory.createTitledBorder("Filter Type")); 
		filterTypePanel.add(lpFilterButton); 
		filterTypePanel.add(hpFilterButton); 
		filterTypePanel.add(bpFilterButton); 
		filterTypePanel.add(brFilterButton); 
		
		idealFilterButton = new JRadioButton( "Ideal"); 
		gaussianFilterButton = new JRadioButton( "Gaussian" ); 
		
		ButtonGroup filterShapeGroup = new ButtonGroup(); 
		filterShapeGroup.add( idealFilterButton ); 
		filterShapeGroup.add( gaussianFilterButton ); 
		
		filterShapePanel = new JPanel(); 
		filterShapePanel.setBorder(BorderFactory.createTitledBorder("Filter Shape")); 
		filterShapePanel.add( idealFilterButton ); 
		filterShapePanel.add( gaussianFilterButton ); 
		filterShapePanel.setLayout( new BoxLayout( filterShapePanel, BoxLayout.PAGE_AXIS )); 
		(settings.gaussian ? gaussianFilterButton : idealFilterButton).setSelected(true);
		JRadioButton[] types = {lpFilterButton, hpFilterButton, bpFilterButton, brFilterButton};
		types[settings.type.ordinal()].setSelected(true);
		
		ActionListener listener = e -> {
			var type = selectedType();
			boolean sameShape = gaussianFilterButton.isSelected() == settings.gaussian;
			if (sameShape && type == settings.type) return;
			// Complementary filters share every control. A new shape or a switch
			// between single and double peaks uses different width definitions.
			boolean compatible = sameShape && isBand(type) == isBand(settings.type);
			if (compatible) {
				// A radio button can be activated before the field loses focus.
				// Discard an incomplete exponent before copying the live preview.
				for (var control : filterParamPanel.getComponents()) {
					if (control instanceof ParameterEditor editor) editor.finishEdit();
				}
			}
			createFilterTerm(compatible ? settings.parameters : null);
			calculate();
			display();
		};
		
		idealFilterButton.addActionListener(listener); 
		gaussianFilterButton.addActionListener(listener); 
		lpFilterButton.addActionListener(listener);
		hpFilterButton.addActionListener(listener);
		bpFilterButton.addActionListener(listener);
		brFilterButton.addActionListener(listener);
		
		filterParamPanel = new FilterParamPanel(); 
		filterParamPanel.setBorder(BorderFactory.createTitledBorder("Filter Parameters")); 
		
		var choices = new JPanel(new GridLayout(1, 2, 4, 0));
		choices.add(filterTypePanel);
		choices.add(filterShapePanel);
		editorPanel = new JPanel();
		editorPanel.setLayout(new BoxLayout(editorPanel, BoxLayout.PAGE_AXIS));
		editorPanel.add(choices);
		editorPanel.add(filterParamPanel);
			
	}
	
	
	public void sizeChanged() {}
	
	public abstract void calculate(); 
	
	public abstract void display(); 
	
	public class FilterParamPanel extends AnalyticFunctionEditorPanel {
		@Override public void setFunction(AnalyticFunctionTerm1D function) {
			boolean gaussian = gaussianFilterButton.isSelected();
			boolean bands = bpFilterButton.isSelected() || brFilterButton.isSelected();
			var models = function.getSpinnerModels();
			String[] labels;
			if (bands) {
				labels = gaussian
						? new String[]{"Amplitude", "Center", "Peak offset", "Band scale", "Exponent"}
						: new String[]{"Amplitude", "Center", "Peak offset", "Band width"};
				// A Gaussian divides by its scale. The ideal band compares
				// distances directly, so a zero-width slit is well defined.
				if (gaussian) models[3].setMinimum(Double.MIN_VALUE);
			} else {
				labels = gaussian
						? new String[]{"Amplitude", "Center", "Scale", "Exponent"}
						: new String[]{"Amplitude", "Center", "Half-width"};
			}
			// Match the existing positive width check before committing the edit.
			models[function.getWidthIndex()].setMinimum(Double.MIN_VALUE);
			setFunction(function, labels, models, true);
		}


		@Override
		public void parameterChanged() {
			
			calculate(); 
			display();
			
		}
		
		
	}
	
	protected void initializeFilter() {
        createFilterTerm(settings.parameters);
    }

    private FilteringSettings.Type selectedType() {
        return hpFilterButton.isSelected() ? FilteringSettings.Type.HIGH_PASS
            : bpFilterButton.isSelected() ? FilteringSettings.Type.BAND_PASS
            : brFilterButton.isSelected() ? FilteringSettings.Type.BAND_REJECT : FilteringSettings.Type.LOW_PASS;
    }

    private static boolean isBand(FilteringSettings.Type type) {
        return type == FilteringSettings.Type.BAND_PASS || type == FilteringSettings.Type.BAND_REJECT;
    }

    private void createFilterTerm(Object[] parameters) {
		
		
		if( hpFilterButton.isSelected() || lpFilterButton.isSelected() ) {
			
			if( gaussianFilterButton.isSelected() ) {
				
				filterTerm = (AnalyticFunctionTerm1D) new GaussianFunctionTerm1D(null).getDefaultInstance(); 
				
			} else if( idealFilterButton.isSelected() ) {
				
				filterTerm = (AnalyticFunctionTerm1D) new RectangleFunctionTerm1D(null).getDefaultInstance();
			}
			
		} else if( bpFilterButton.isSelected() || brFilterButton.isSelected() ) { 
			
			if( gaussianFilterButton.isSelected() ) {
				
				//gaussian band pass
				filterTerm = (AnalyticFunctionTerm1D) new GaussianDoubleSlitFunctionTerm1D(null).getDefaultInstance(); 
				
			} else if( idealFilterButton.isSelected() ) {
				
				filterTerm = (AnalyticFunctionTerm1D) new DoubleSlitFunctionTerm1D(null).getDefaultInstance();
			}
		}       
		
		if( hpFilterButton.isSelected() || brFilterButton.isSelected() ) {
			
			filterTerm = new HighPassFunctionTerm1D( filterTerm ); 
			
		}
		
		if (parameters != null) {
			for (int i = 0; i < parameters.length; i++) filterTerm.setParameter(parameters[i], i);
		}
		filterParamPanel.setFunction(filterTerm); 

	}
	                                

    @Override
    public void saveStateToModel() {
        if (filterTerm == null) return;
        settings.gaussian = gaussianFilterButton.isSelected();
        settings.type = selectedType();
        settings.parameters = filterTerm.getParameters().toArray();
        saveDisplayState();
    }

    protected abstract void saveDisplayState();

}
