/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.DataGenerator;
import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Represents a 1D SincSquared Function
 */
public class SincSquaredFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public SincSquaredFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public SincSquaredFunctionTerm1D(DataGenerator datagenerator,
			ParameterBlock paramBlock) {
		super(datagenerator, paramBlock);
		// TODO Auto-generated constructor stub
	}

	/**
	 * @param paramBlock
	 */
	public SincSquaredFunctionTerm1D(ParameterBlock paramBlock) {
		
		super(paramBlock);
		
	}

	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm1D#create(double[])
	 */
	@Override
	public double[] create(double[] indices) {
		double width = getWidth(), center = getCenter(), amplitude = getAmplitude();
		double[] samples = new double[indices.length];
		for (int i = 0; i < indices.length; i++) {
			double value = SincFunctionTerm1D.normalized(indices[i], center, width);
			samples[i] = amplitude * value * value;
		}
		return samples;
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/functionIcons/SincSquared1DLarge.png");
//		model.setSmallIcon("/functionIcons/SincSquared1DSmall.png");
		model.setName("Sinc Squared");
		
		model.setDocPath("/functiondoc/sincsquared.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
		return amplitudeMultiplierString() + "SINC²[" + formattedParamString(variables[0]) + "]";
	}
}
