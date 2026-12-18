package signals.gui.datagenerator;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SpinnerNumberModel;

import signals.core.Constants;
import signals.core.DataGenerator;
import signals.functionterm.AnalyticFunctionTerm;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.functionterm.CombFunctionTerm1D;
import signals.functionterm.DeltaFunctionTerm1D;
import signals.functionterm.DeltaPairEvenFunctionTerm1D;
import signals.functionterm.DeltaPairOddFunctionTerm1D;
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
	private final JLabel positions = new JLabel();
	private static final int FACTOR_CHOICE = 2;

	public EditAnalyticFunctionTerm1DPanel( GUIEventBroadcaster broadcaster, GUIEvent.Descriptor modifiedDescriptor ) {

		super( broadcaster, modifiedDescriptor );
		
		modeSelector = new ModeSelector(this);
		modeSelector.addItem("scale by factor");
		constructorLayout();
		FunctionEditingPane.fitPlot(plotPanel);
	}

	public void setFunctionTerm(DataGenerator newTerm) {

		super.setFunctionTerm(newTerm); 
		editor.setIndices( indices );
		editor.setFunctionTerm((AnalyticFunctionTerm)newTerm); 
	}

	public void setIndices( double[] indices ) {

		this.indices = indices;
		editor.setIndices( indices );
		refreshCount();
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

		if (currentFunction instanceof DataFunctionTerm1D data) {
			var modeLabel = new JLabel("Mode", JLabel.TRAILING);
			modeLabel.setLabelFor(modeSelector);
			modeSelector.setSelectedIndex(data.usesFactor() ? FACTOR_CHOICE : data.getMode());
			paramPanel.add(modeLabel);
			paramPanel.add(modeSelector);
			var countLabel = new JLabel("On grid", JLabel.TRAILING);
			countLabel.setLabelFor(positions);
			paramPanel.add(countLabel);
			paramPanel.add(positions);
			refreshCount();
		}
	}

	private void refreshCount() {
		if (!(currentFunction instanceof DataFunctionTerm1D data)) return;
		if (indices == null || indices.length == 0 || !data.hasData()) {
			positions.setText("—");
			return;
		}
		boolean centered = indices[0] < 0 || indices[indices.length - 1] < 0;
		int count = data.positionsOnGrid(indices.length, centered);
		positions.setText(count == 1 ? "1 sample" : count + " samples");
	}

	@Override
	public void updateDependents() {
		refreshCount();
		super.updateDependents();
	}

	private boolean updatingBinomial;

	@Override protected void refreshParameters() {
		super.refreshParameters();
		if (currentFunction instanceof BinomialNoiseFunctionTerm1D) {
			// A partial entry such as the first 2 in 250 must not reduce a mean of 50.
			textFields[BinomialNoiseFunctionTerm1D.TRIALS].updateOnCommit();
		}
	}

	@Override public void parameterChanged(int index, String text) {
		if (updatingBinomial) return;
		if (currentFunction instanceof BinomialNoiseFunctionTerm1D binomial
				&& index == BinomialNoiseFunctionTerm1D.TRIALS) {
			int trials = Integer.parseInt(text);
			double mean = Math.min(binomial.getCenter(), trials);
			binomial.setParameter(trials, index);
			binomial.setCenter(mean);
			updatingBinomial = true;
			try {
				var field = textFields[binomial.getCenterIndex()];
				field.setNumber(mean);
				((SpinnerNumberModel)field.getModel()).setMaximum((double)trials);
			} finally {
				updatingBinomial = false;
			}
			updateDependents();
			return;
		}
		super.parameterChanged(index, text);
	}

	private boolean deltaPair() {
		return currentFunction instanceof DeltaPairEvenFunctionTerm1D
				|| currentFunction instanceof DeltaPairOddFunctionTerm1D;
	}

	// Pointer positions fall between samples. Snap the moving impulse
	// (the right member of a pair), leaving direct numeric edits exact.
	@Override
	public void setCenter(double position) {
		if (deltaPair()) {
			double radius = currentFunction.getWidth();
			position = Math.round(position + radius) - radius;
		} else if (currentFunction instanceof DeltaFunctionTerm1D || currentFunction instanceof CombFunctionTerm1D) {
			position = Math.round(position);
		}
		super.setCenter(position);
	}

	@Override
	public void setWidth(double distance) {
		if (deltaPair()) {
			double center = currentFunction.getCenter();
			distance = Math.max(Math.floor(center) + 1, Math.round(center + distance)) - center;
		} else if (currentFunction instanceof CombFunctionTerm1D) {
			distance = Math.max(1, Math.round(distance));
		}
		if (currentFunction instanceof DataFunctionTerm1D data && data.usesFactor()) {
			textFields[data.getWidthIndex()].setNumber(distance / data.unitHandleDistance());
		} else {
			super.setWidth(distance);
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

	public void setMode(int choice) {
		if (!(currentFunction instanceof DataFunctionTerm1D data)) return;
		int mode = choice == FACTOR_CHOICE ? Constants.SCALE_BY_FACTOR_MODE : choice;
		if (mode == data.getMode()) return;
		boolean changeUnits = data.usesFactor() != (choice == FACTOR_CHOICE);
		data.setMode(mode);
		if (changeUnits) refreshParameters();
		editor.setFunctionTerm(data);
		updateDependents();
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
