package signals.demo;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpinnerNumberModel;


import signals.core.Constants;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Savable;
import signals.functionterm.RectangleFunctionTerm1D;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.gui.ResizablePane;
import signals.gui.plot.Function1DTabPanel;
import signals.operation.FourierTransformOp;
import signals.operation.SampleOp1D;
import signals.operation.ScaleOp;
import signals.operation.TimesOp;

@SuppressWarnings("serial")
public class Sampling1D extends JPanel implements ResizablePane, ParameterUser, Savable {

	private final SamplingSettings settings;

	Function1D input;

	Function1D filter;
	RectangleFunctionTerm1D rect;

	Function1DTabPanel spatialPanel, frequencyPanel;

	SampleOp1D samplingOp;
	FourierTransformOp transformOp;
	FourierTransformOp inverseTransformOp;
	TimesOp timesOp;
	ScaleOp scaleOp;

	ParameterEditor filterspinner;

	JCheckBox reconstructCB;

	public Sampling1D(Function1D input) {
		this(input, new SamplingSettings(input.getDimension()));
	}

	Sampling1D(Function1D input, SamplingSettings settings) {
		this.settings = settings;
		this.input = input;
		settings.fit(input.getDimension());

		//toolbar
		JPanel toolbar = new JPanel();

		Dimension size = new Dimension( 800, 170 );
		spatialPanel = new Function1DTabPanel( size );
		frequencyPanel = new Function1DTabPanel( size );
		spatialPanel.setSelectedIndex(settings.spatialTab);
		frequencyPanel.setSelectedIndex(settings.frequencyTab);

		reconstructCB = new JCheckBox( "Reconstruct Signal" );
		reconstructCB.setSelected(settings.reconstruct);
		reconstructCB.addActionListener(e -> {
			filterspinner.setEnabled(reconstructCB.isSelected());
			sample();
		});

		rect = (RectangleFunctionTerm1D) new RectangleFunctionTerm1D().getDefaultInstance();

		int length = input.getDimension();
		var model = new SpinnerNumberModel(settings.period, 1, length, 1);
		ParameterEditor spinner = new ParameterEditor(5, model, 0, this);
		JLabel spinnerLabel = new JLabel("Sampling period");
		spinner.setLabel(spinnerLabel);
		// A partial period must not discard a hand-edited filter width.
		spinner.updateOnCommit();
		spinner.restoreInvalidOnEnter();
		String spacing = "Enter a whole number from 1 to " + length
				+ " and press Enter. A factor of " + length + " keeps samples equally spaced across the ends.";
		spinner.setToolTipText(spacing);
		spinner.getAccessibleContext().setAccessibleDescription(spacing);

		rect.setWidth(settings.filterWidth / 2);
		double limit = Math.max(Math.max(length, 100000), settings.filterWidth);
		SpinnerNumberModel filtermodel = new SpinnerNumberModel(settings.filterWidth, 1., limit, 1.);
		filterspinner = new ParameterEditor(6, filtermodel, 1, this);
		filterspinner.setEnabled(settings.reconstruct);
		JLabel filterWidthLabel = new JLabel("Filter width (bins)");
		filterspinner.setLabel(filterWidthLabel);
		filterspinner.restoreInvalidOnEnter();
		String cutoff = "Keep frequencies around zero. Changing the period resets the width.";
		filterspinner.setToolTipText(cutoff);
		filterspinner.getAccessibleContext().setAccessibleDescription(cutoff);

		spatialPanel.getAccessibleContext().setAccessibleName("Input and samples");
		frequencyPanel.getAccessibleContext().setAccessibleName("Spectrum and filter");
		toolbar.add( Box.createHorizontalGlue() );
		toolbar.add( spinnerLabel );
		toolbar.add( spinner );
		toolbar.add( Box.createHorizontalGlue() );
		toolbar.add( filterWidthLabel );
		toolbar.add( filterspinner );
		toolbar.add( Box.createHorizontalGlue() );
		toolbar.add( reconstructCB );
		toolbar.add( Box.createHorizontalGlue() );
		samplingOp = new SampleOp1D();
		transformOp = new FourierTransformOp();
		inverseTransformOp = new FourierTransformOp();
		inverseTransformOp.setInverse(true);
		timesOp = new TimesOp();
		scaleOp = new ScaleOp();
		samplingOp.setSamplingPeriod(settings.period);
		scaleOp.setValue(0, settings.period);

		//panels
		JPanel contentPanel = new JPanel(new GridLayout(2, 1, 0, 4));
		contentPanel.add( spatialPanel );
		contentPanel.add( frequencyPanel );
		setLayout( new BorderLayout() );
		add( contentPanel, BorderLayout.CENTER );
		add( toolbar, BorderLayout.NORTH );

		sample();
		spatialPanel.addChangeListener(e -> saveStateToModel());
		frequencyPanel.addChangeListener(e -> saveStateToModel());
	}

	public void parameterChanged(int index, String newVal) {
		if (index == 0) {
			int period = Integer.parseInt(newVal);
			if (period == samplingOp.getSamplingPeriod()) return;
			samplingOp.setSamplingPeriod(period);
			scaleOp.setValue(0, period);
			settings.automaticWidth = true;
			int bins = SamplingSettings.passband(input.getDimension(), period);
			// Set the filter first so the field callback won't repeat the FFT.
			rect.setWidth(bins / 2.0);
			filterspinner.setNumber(bins);
		} else {
			double width = Double.parseDouble(newVal);
			if (width == 2 * rect.getWidth()) return;
			settings.automaticWidth = false;
			rect.setWidth(width / 2);
		}
		sample();
	}

	public void sample() {

		//sample the input with the correct sampling period
		Function sampled = samplingOp.create(input);
		Function transformSampled = transformOp.create(sampled);

		//display the sampled function and its FFT
		spatialPanel.removePlots();
		int period = samplingOp.getSamplingPeriod();
		int length = input.getDimension();
		String label = "Sampled";
		if (length % period != 0) {
			int origin = input.isZeroCentered() ? length / 2 : 0;
			int gap = 1 + origin % period + (length - 1 - origin) % period;
			label += " (gap of " + gap + " at wrap)";
		}
		spatialPanel.addFunction((Function1D)sampled, label);
		spatialPanel.addFunction(input, "Input");
		spatialPanel.setPlotStyle(1, Constants.PlotStyle.SMOOTH);
		spatialPanel.setPlotStyle(0, Constants.PlotStyle.HISTOGRAM);

		frequencyPanel.removePlots();
		frequencyPanel.addFunction( (Function1D)transformSampled, "FFT of samples");

		if( reconstructCB.isSelected() ) {

			// Use signed FFT bins so the low-pass mask includes wrapped negative frequencies.
			filter = FrequencyDemoFilter.reconstructionMask((Function1D)transformSampled, rect);
			Function filteredFD = timesOp.create(filter, transformSampled);
			Function reconstruction = inverseTransformOp.create(filteredFD);
			reconstruction = scaleOp.create(reconstruction);

			//draw the filter
			frequencyPanel.addFunction( filter, "Filter");

			//draw the reconstruction
			spatialPanel.addFunction( (Function1D)reconstruction, "Reconstructed");
			spatialPanel.setPlotStyle(2, Constants.PlotStyle.SMOOTH);
		}
		saveStateToModel();
	}

	@Override
	public void saveStateToModel() {
		settings.period = samplingOp.getSamplingPeriod();
		settings.filterWidth = rect.getWidth() * 2;
		settings.reconstruct = reconstructCB.isSelected();
		settings.spatialTab = spatialPanel.getSelectedIndex();
		settings.frequencyTab = frequencyPanel.getSelectedIndex();
	}

	public void sizeChanged() {
		spatialPanel.sizeChanged();
		frequencyPanel.sizeChanged();

	}

}
