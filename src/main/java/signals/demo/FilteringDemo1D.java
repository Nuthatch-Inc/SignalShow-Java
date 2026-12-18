package signals.demo;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.JPanel;

import signals.core.Function;
import signals.core.Function1D;
import signals.gui.plot.Function1DTabPanel;
import signals.gui.plot.Indices;
import signals.operation.Transforms;

@SuppressWarnings("serial")
public class FilteringDemo1D extends FilteringDemo {

	int dimension;
	boolean zeroCentered;
	double[] indices;

	Function1DTabPanel spatialPanel, frequencyPanel;

	public FilteringDemo1D(Function input) {
		this(input, new FilteringSettings());
	}

	FilteringDemo1D(Function input, FilteringSettings settings) {
		super(input, settings);

		var column = new JPanel(new BorderLayout());
		column.add(editorPanel, BorderLayout.NORTH);
		add(column, BorderLayout.EAST);

		transform = Transforms.fft1D(input, false, Transforms.NORMALIZE_ROOT_N);

		dimension = ((Function1D)input).getDimension();
		zeroCentered = input.isZeroCentered();
		indices = Indices.indices1D(dimension, zeroCentered);

		Dimension size = new Dimension( 700, 170 );
		spatialPanel = new Function1DTabPanel( size );
		spatialPanel.lockScale(input);
		frequencyPanel = new Function1DTabPanel( size );
		frequencyPanel.lockScale(transform);
		spatialPanel.setSelectedIndex(settings.spatialTab);
		frequencyPanel.setSelectedIndex(settings.frequencyTab);

		spatialPanel.getAccessibleContext().setAccessibleName("Filtered signal");
		frequencyPanel.getAccessibleContext().setAccessibleName("Spectrum and filter");
		JPanel contentPanel = new JPanel(new GridLayout(2, 1, 0, 4));
		contentPanel.add( frequencyPanel );
		contentPanel.add( spatialPanel );
		add( contentPanel, BorderLayout.CENTER );
		initializeFilter();
		calculate();
		display();
		spatialPanel.addChangeListener(e -> saveStateToModel());
		frequencyPanel.addChangeListener(e -> saveStateToModel());

	}


	@Override
	public void calculate() {

		filter = FrequencyDemoFilter.create(transform, filterTerm);
		Function filtered = timesOp.create(filter, transform);
		reconstructed = Transforms.fft1D(filtered, true, Transforms.NORMALIZE_ROOT_N);

	}

	@Override
	public void display() {

		//transform and filter
		frequencyPanel.removePlots();
		frequencyPanel.addFunction((Function1D)transform, "Fourier Transform");
		frequencyPanel.addFunction((Function1D)filter, "Filter");

		//inverse transform
		spatialPanel.removePlots();
		spatialPanel.addFunction((Function1D)reconstructed, "Filtered signal");
		saveStateToModel();

	}

    @Override
    protected void saveDisplayState() {
        settings.spatialTab = spatialPanel.getSelectedIndex();
        settings.frequencyTab = frequencyPanel.getSelectedIndex();
    }
}
