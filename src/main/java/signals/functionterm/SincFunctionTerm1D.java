/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.DataGenerator;
import signals.core.DataGeneratorTypeModel;

/**
 * @author Juliet
 * Represents a 1D Sinc Function
 */
public class SincFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public SincFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public SincFunctionTerm1D(DataGenerator datagenerator,
			ParameterBlock paramBlock) {
		super(datagenerator, paramBlock);
		// TODO Auto-generated constructor stub
	}

	/**
	 * @param paramBlock
	 */
	public SincFunctionTerm1D(ParameterBlock paramBlock) {
		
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
			double value = normalized(indices[i], center, width);
			samples[i] = amplitude * value;
		}
		return samples;
	}

	/** Evaluate sin(πu)/(πu) near the closest integer rather than a large multiple of π. */
	static double normalized(double x, double center, double width) {
		double distance = x - center;
		double u = distance / width;
		if (u == 0) return 1;

		// Beyond this point u can no longer distinguish neighboring half periods.
		boolean large = Math.abs(u) >= 0x1p52;
		double argument = u;
		if (large) {
			x %= 2 * width;
			center %= 2 * width;
			argument = (x - center) / width;
		}
		double nearest = Math.rint(argument);
		double shifted = x - center;
		double residual = Math.fma(-nearest, width, shifted);
		if (center != 0) {
			// Recover the low bits lost to translation. A tiny offset from a
			// crossing still has a sign, even when shifted / width rounds to an integer.
			residual += Math.abs(x) >= Math.abs(center)
					? (x - shifted) - center : x - (shifted + center);
		}
		if (residual == 0) return 0;
		double sine = Math.sin(Math.PI * (residual / width));
		if (((long)nearest & 1) != 0) sine = -sine;
		return large ? (sine / Math.PI) * (width / distance) : sine / (Math.PI * u);
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/functionIcons/Sinc1DLarge.png");
//		model.setSmallIcon("/functionIcons/Sinc1DSmall.png");
		model.setName("Sinc");
		
		model.setDocPath("/functiondoc/sinc.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
		return amplitudeMultiplierString() + "SINC["+formattedParamString(variables[0])+"]"; 
	}
}
