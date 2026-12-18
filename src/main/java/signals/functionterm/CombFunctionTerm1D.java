/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.StringConversions;
import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Represents a 1D Comb Function
 */
public class CombFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public CombFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	/**
	 * @param paramBlock
	 */
	public CombFunctionTerm1D(ParameterBlock paramBlock) {
		
		super(paramBlock);
		
	}

	// Preserve the entered parameters in the project, but use the same
	// whole-sample positions for the train, guide lines and equation.
	private static double rounded(double v) {
		// Above this point every finite double is integral. Avoid narrowing to long.
		return Math.abs(v) >= 0x1p52 ? v : Math.round(v);
	}
	public double sampleCenter() { return rounded(getCenter()); }
	public double sampleSpacing() { return Math.abs(rounded(getWidth())); }

	@Override
	public double[] create(double[] indices) {
		double spacing = sampleSpacing(), center = sampleCenter(), amplitude = getAmplitude();
		double[] comb = new double[indices.length];
		if (spacing == 0) return comb;
		// Signed remainders avoid losing a small coordinate to a distant center.
		double offset = center % spacing;
		double opposite = offset > 0 ? offset - spacing : offset + spacing;
		for (int i = 0; i < indices.length; i++) {
			double x = indices[i];
			double residue = x % spacing;
			if (x == Math.rint(x) && (residue == offset || residue == opposite)) comb[i] = amplitude;
		}
		return comb;
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/functionIcons/Comb1DLarge.png");
//		model.setSmallIcon("/functionIcons/Comb1DSmall.png");
		model.setName("Comb");
		model.setParamNames(new String[]{"A₀", "x₀", "Spacing (b)"});
		
		model.setDocPath("/functiondoc/comb.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
		double spacing = sampleSpacing();
		if (spacing == 0) return "0";
		return amplitudeMultiplierString() + "(1/" + StringConversions.parameter(spacing) + ")COMB["
				+ coordinateArgument(variables[0], sampleCenter(), spacing) + "]";
	}
}
