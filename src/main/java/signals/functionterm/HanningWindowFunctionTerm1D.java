/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Standard Hann window with b measuring the distance to either endpoint.
 */
public class HanningWindowFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public HanningWindowFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	/**
	 * @param paramBlock
	 */
	public HanningWindowFunctionTerm1D(ParameterBlock paramBlock) {
		
		super(paramBlock);
		
	}

	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm1D#create(double[])
	 */
	@Override
	public double[] create(double[] indices) {
		
		int dimension = indices.length; 
		double[] window = new double[ dimension ];		
		
		double width = Math.abs(getWidth());
		if (!Double.isFinite(width) || width == 0) throw new IllegalArgumentException("Hann half-width must be finite and nonzero.");
		double center = getCenter();
		double amplitude = getAmplitude();
		
		for ( int i = 0; i < dimension; ++i )  {
			
			if( (indices[i] >= center - width) && (indices[i] <= center + width) ) { 
				
				double arg = ( indices[i] - center ) / width;
				window[i] = amplitude * 0.5 * ( 1 + Math.cos(  Math.PI * arg ) );
			}
		}
		
		return window;
		
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);

		model.setName("Hanning Window");
		model.setParamNames(new String[]{"A₀", "x₀", "Half-width (b)"});
		
		model.setDocPath("/functiondoc/hanningwindow.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
		return amplitudeMultiplierString() + "Hanning["+formattedParamString(variables[0])+"]"; 
	}
}
