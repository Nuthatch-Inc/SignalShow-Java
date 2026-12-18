package signals.gui.datagenerator;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;

import signals.core.DataGenerator;
import signals.functionterm.AnalyticFunctionTerm;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.NoiseFunctionTerm1D;
import signals.functionterm.PoissonProcessFunctionTerm1D;
import signals.functionterm.PoissonProcessFunctionTerm1D.Sampling;
import signals.gui.ModeSelector;
import signals.gui.ModeUser;


@SuppressWarnings("serial")
public class EditAnalyticFunctionTerm1DPanel extends EditAnalyticFunctionTermPanel implements ModeUser {

	double[] indices;
	ModeSelector modeSelector; 
	protected AnalyticFunctionTerm1DEditor editor;
	private Integer explicitWidthDimension;

	public EditAnalyticFunctionTerm1DPanel( GUIEventBroadcaster broadcaster, GUIEvent.Descriptor modifiedDescriptor ) {

		super( broadcaster, modifiedDescriptor );
		
		modeSelector = new ModeSelector(this);
		constructorLayout(); 
	}

	public void setFunctionTerm(DataGenerator newTerm) {

		super.setFunctionTerm(newTerm); 
		editor.setIndices( indices );
		editor.setFunctionTerm((AnalyticFunctionTerm)newTerm); 
	}

	public void setIndices( double[] indices ) {

		this.indices = indices;
		editor.setIndices( indices );
	}
	
	/**
	 * Sets the default width dimension for calculating the width parameter.
	 * This is separate from setIndices() to support polar coordinates where
	 * radial indices are 0 to dimension/2 but width should be based on full dimension.
	 * @param dimension the full dimension to use for width calculation (e.g., 256)
	 */
	public void setDefaultWidthDimension( int dimension ) {
		
		// This supplies defaults for a newly chosen generator, not a resize command.
		explicitWidthDimension = dimension;
	}

	public void addSelectors() {

		if (currentFunction instanceof PoissonProcessFunctionTerm1D process) {
			Sampling sampling = process.getSampling();
			if (sampling == Sampling.REAL || sampling == Sampling.IMAGINARY) {
				paramPanel.add(new JLabel("Complex Poisson", JLabel.TRAILING));
				paramPanel.add(new JLabel(sampling == Sampling.REAL ? "Real part" : "Imaginary part"));
			} else {
				var label = new JLabel("Events", JLabel.TRAILING);
				var mode = new JComboBox<>(new String[]{"By sample order", "By coordinate"});
				mode.setSelectedIndex(sampling == Sampling.SEQUENCE ? 0 : 1);
				mode.setToolTipText("By coordinate keeps events in place when you change size or origin.");
				mode.addActionListener(event -> {
					process.setSampling(mode.getSelectedIndex() == 0 ? Sampling.SEQUENCE : Sampling.COORDINATE);
					updateDependents();
				});
				label.setLabelFor(mode);
				paramPanel.add(label);
				paramPanel.add(mode);
			}
		}

		if( currentFunction instanceof DataFunctionTerm1D ) {

			//add mode selector
			JLabel modeLabel = new JLabel("mode: ", JLabel.TRAILING);
			paramPanel.add(modeLabel);
			modeLabel.setLabelFor(modeSelector);
			paramPanel.add(modeSelector);
			modeSelector.setSelectedIndex(((DataFunctionTerm1D)currentFunction).getMode());

		}
	}

	@Override
	public void setupEditor() {
	
		if( currentFunction instanceof NoiseFunctionTerm1D ) {

			editor = new Noise1DFunctionTermEditor( broadcaster, modifiedDescriptor, this );

		} else if ( currentFunction instanceof DataFunctionTerm1D ) {

			editor = new DataFunctionTerm1DEditor(broadcaster, modifiedDescriptor, this); 

		} else {

			editor = new AnalyticInteractivePlot(broadcaster, modifiedDescriptor, this); 

		}

		editor.setFunctionTerm( currentFunction );
		refreshEditor();

	}

	public void setMode(int mode) {
		if( currentFunction instanceof DataFunctionTerm1D ) {
			((DataFunctionTerm1D)currentFunction).setMode( mode ); 
			editor.setFunctionTerm( currentFunction );
			updateDependents();
		}

	}

	public void setDefaultWidth( boolean on ) {
		if (on) {
			if (explicitWidthDimension != null) setDefaultWidthOn(explicitWidthDimension);
			else if (indices != null) setDefaultWidthOn(indices.length);
		} else {
			setDefaultWidthOff();
		}
	}

	public void GUIEventOccurred(GUIEvent e) {

		if( e.getSource().equals(this) ) return; 

		switch( e.getDescriptor() ) {

		case INDICES_MODIFIED_1D: 
			 
			setIndices( (double[])(e.getValue(0)));

			break; 
			
		}

	}

	@Override
	public JComponent getEditor() {

		return editor;
	}

	@Override
	public void createEditor() {
		
		editor = new AnalyticInteractivePlot( broadcaster, modifiedDescriptor, this ); 
		
	}

}
