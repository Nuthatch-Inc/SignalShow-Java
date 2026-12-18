package signals.demo;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import signals.core.Function;
import signals.core.Function2D;
import signals.gui.plot.FrequencySpectrumPanel;
import signals.gui.plot.ImageDisplayPanel;
import signals.operation.ArrayMath;
import signals.operation.Transforms;

@SuppressWarnings("serial")
public class FilteringDemo2D extends FilteringDemo {
	
	int dimension; 
	boolean zeroCentered; 
	int dimensionX, dimensionY; 
	
	ImageDisplayPanel spatialPanel;
	FrequencySpectrumPanel frequencyPanel;
	
	double[] logMagnitudeTransform; //log magnitude scaled between 0 and 1  
	
	JRadioButton realButton, imagButton, magButton, phaseButton; 
	
	JPanel partPanel; 
	
	public FilteringDemo2D(Function input) {
		this(input, new FilteringSettings());
	}

	FilteringDemo2D(Function input, FilteringSettings settings) {
		super(input, settings);
		
		transform = Transforms.fft2D(input, false, Transforms.NORMALIZE_ROOT_N); 
		
		double[] magnitude = ArrayMath.magnitude(transform.getReal(), transform.getImaginary());
		logMagnitudeTransform = spectrumBrightness(magnitude);
		
		dimensionX = ((Function2D)input).getDimensionX();
		dimensionY = ((Function2D)input).getDimensionY();
		zeroCentered = input.isZeroCentered(); 
		
		Dimension size = new Dimension( 256, 256 ); 
		spatialPanel = new ImageDisplayPanel( size );
		spatialPanel.setBorder(BorderFactory.createTitledBorder("Filtering Result (Spatial Domain)")); 
		frequencyPanel = new FrequencySpectrumPanel(size, magnitude, logMagnitudeTransform);
		frequencyPanel.setBorder(BorderFactory.createTitledBorder("Fourier Transform and Filter")); 
		spatialPanel.setIndices(dimensionX, dimensionY, zeroCentered); 
		frequencyPanel.setIndices(dimensionX, dimensionY, zeroCentered); 
		
		realButton = new JRadioButton( "Real"); 
		imagButton = new JRadioButton( "Imaginary"); 
		magButton = new JRadioButton( "Magnitude" ); 
		phaseButton = new JRadioButton( "Phase"); 
		
		ActionListener listener = new ActionListener() {

			public void actionPerformed(ActionEvent e) {
				
				display(); 
				
			}
			
		}; 
		
		ButtonGroup partGroup = new ButtonGroup(); 
		partGroup.add( realButton ); 
		partGroup.add( imagButton ); 
		partGroup.add( magButton ); 
		partGroup.add( phaseButton ); 
		JRadioButton[] channels = {realButton, imagButton, magButton, phaseButton};
		channels[settings.spatialTab].setSelected(true);
		
		realButton.addActionListener(listener); 
		imagButton.addActionListener(listener); 
		magButton.addActionListener(listener); 
		phaseButton.addActionListener(listener); 

		partPanel = new JPanel(); 
		partPanel.setBorder(BorderFactory.createTitledBorder("Output Display")); 
		partPanel.setLayout(new GridLayout(2, 2, 4, 0));
		partPanel.add( realButton ); 
		partPanel.add( imagButton ); 
		partPanel.add( magButton ); 
		partPanel.add( phaseButton ); 
		
		editorPanel.add(partPanel);
		FrequencyDemoPanels.install(this, frequencyPanel, spatialPanel, editorPanel);
		initializeFilter();
		calculate(); 
		display();
		
	}
	
	private static double[] spectrumBrightness(double[] magnitude) {
		double[] brightness = FrequencySpectrumPanel.logBrightness(magnitude);
		double min = ArrayMath.min(brightness);
		double range = 0;
		for (double level : brightness) range = Math.max(range, level - min);
		// A single impulse has a flat, nonzero spectrum. Expanding roundoff
		// to the full color range invents structure in this preview.
		if (range <= 64 * Math.ulp(1.0)) {
			java.util.Arrays.fill(brightness, magnitude[0] == 0 ? 0 : 1);
		} else {
			for (int i = 0; i < brightness.length; i++) brightness[i] = (brightness[i] - min) / range;
		}
		return brightness;
	}

	@Override
	public void calculate() {

		filter = FrequencyDemoFilter.create(transform, filterTerm);
		Function filtered = timesOp.create(filter, transform); 
		reconstructed = Transforms.fft2D(filtered, true, Transforms.NORMALIZE_ROOT_N); 
	}

	@Override
	public void display() { 
		
		//transform and filter
		frequencyPanel.displayFilter(filter.getReal());
		
		//inverse transform 
		if( realButton.isSelected() ) {
			
			spatialPanel.display(reconstructed.getReal());
			
		} else if( imagButton.isSelected() ) {
			
			
			spatialPanel.display(reconstructed.getImaginary()); 
			
		} else if( magButton.isSelected() ) {
			
			spatialPanel.display(reconstructed.getMagnitude()); 
			
		} else if( phaseButton.isSelected() ) {
			
			spatialPanel.display(reconstructed.getPhase()); 
		}
		saveStateToModel();
		
		
	}

    @Override
    protected void saveDisplayState() {
        settings.spatialTab = imagButton.isSelected() ? 1 : magButton.isSelected() ? 2 : phaseButton.isSelected() ? 3 : 0;
    }
}
