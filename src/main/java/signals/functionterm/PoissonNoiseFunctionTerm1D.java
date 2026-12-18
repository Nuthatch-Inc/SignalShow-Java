/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import javax.swing.SpinnerNumberModel;

import signals.core.StringConversions;
import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Represents a 1D Poisson Function
 */
public class PoissonNoiseFunctionTerm1D extends NoiseFunctionTerm1D { 
	
	public PoissonNoiseFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public PoissonNoiseFunctionTerm1D(ParameterBlock paramBlock) {
		super(paramBlock);
		seed_idx = 1;
	}

	/** This is the full range offered by the 1D and 2D editors. */
	public static final double MAX_MEAN = 100_000;

	public boolean hasValidMean() {
		return getCenter() >= 0 && getCenter() <= MAX_MEAN;
	}

	@Override
	public double[] create(int dimension) {
		if (!hasValidMean()) throw new IllegalArgumentException("Poisson Noise needs a mean from 0 to 100000.");
		double mean = getCenter();
		double[] noise = new double[dimension];
		if (mean == 0 || dimension == 0) return noise;

		// A single uniform draw per element preserves the seeded sample order.
		// Invert the same distribution for every pixel of the image.
		DiscreteCounts.poisson(mean).fill(noise, getSeed());
		return noise;
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/functionIcons/PoissonNoiseDistribution1DLarge.png");
//		model.setSmallIcon("/functionIcons/PoissonNoiseDistribution1DSmall.png");
		model.setName("Poisson Noise");

        // The seed editor must store Integer, as required by getSeed().
        Class[] param_classes = { Double.class, Integer.class };
        model.setParamClasses(param_classes);
		
		String[] param_names = { "" + '\u03BB', "Seed"}; 
		model.setParamNames( param_names );
		
		Object[] param_defaults = { new Double(1),  new Integer( 1 )}; 
		model.setParamDefaults( param_defaults );
		
		SpinnerNumberModel meanSpinnerModel = new SpinnerNumberModel( 1.0, 0.0, MAX_MEAN, 0.1);
		SpinnerNumberModel seedSpinnerModel = new SpinnerNumberModel( new Integer(1), 
				new Integer(0), new Integer(100000), new Integer(1) );
		
		SpinnerNumberModel[] spinnerModels = { meanSpinnerModel, seedSpinnerModel };
		model.setSpinnerModels(spinnerModels);
		
		model.setDocPath("/functiondoc/poissonnoise.html");
	
	}
	
	public boolean isIntegerDefined() {
		
		return true;
	}

	/* (non-Javadoc)
	 * @see signals.function.NoiseFunctionTerm1D#hasWidth()
	 */
	@Override
	public boolean hasAmplitude() {
		return false;
	}
	
	public double getAmplitude() {
		
		return getCenter();
	}
	
	@Override
	public String getEquation(String[] variables) {
		return "Pois\uFF5E(" + StringConversions.parameter(getCenter()) + ")";
	}
}
