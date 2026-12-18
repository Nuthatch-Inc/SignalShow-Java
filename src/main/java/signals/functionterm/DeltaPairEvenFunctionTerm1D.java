/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Represents a 1D DeltaPairEven Function
 */
public class DeltaPairEvenFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public DeltaPairEvenFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	/**
	 * @param paramBlock
	 */
	public DeltaPairEvenFunctionTerm1D(ParameterBlock paramBlock) {
		
		super(paramBlock);
		
	}

	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm1D#create(double[])
	 */
	@Override
	public double[] create(double[] indices) {
        double center = getCenter(), width = getWidth(), amplitude = getAmplitude();
        double[] pair = new double[indices.length];
        // Match the requested coordinates even on nonuniform polar samples.
        for (int i = 0; i < indices.length; i++) {
            if (indices[i] == center - width) pair[i] = amplitude;
            else if (indices[i] == center + width) pair[i] = amplitude;
        }
        return pair;
    }

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#isHalfWidthDefined()
	 */
	@Override
	public boolean isHalfWidthDefined() {
		return true;
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/functionIcons/DeltaPairEven1DLarge.png");
//		model.setSmallIcon("/functionIcons/DeltaPairEven1DSmall.png");
		model.setName("Even Delta Pair");
		model.setParamNames(new String[]{"A₀", "x₀", "Separation"});
		
		model.setDocPath("/functiondoc/evendelta.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
        String left = "δ[" + coordinateArgument(variables[0], getCenter() - getWidth(), 1) + "]";
        if (getWidth() == 0) return amplitudeMultiplierString() + left;
        String right = "δ[" + coordinateArgument(variables[0], getCenter() + getWidth(), 1) + "]";
        return amplitudeMultiplierString() + "(" + left + " + " + right + ")";
	}
}
