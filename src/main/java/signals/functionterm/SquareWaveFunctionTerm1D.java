/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;
import java.math.BigDecimal;

import javax.swing.SpinnerNumberModel;

import signals.core.DataGenerator;
import signals.core.DataGeneratorTypeModel;
import signals.core.StringConversions;

/**
 * @author Juliet
 * Represents a 1D SquareWave Function
 */
public class SquareWaveFunctionTerm1D extends AnalyticFunctionTerm1D { 
	
	public SquareWaveFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public SquareWaveFunctionTerm1D(DataGenerator datagenerator,
			ParameterBlock paramBlock) {
		super(datagenerator, paramBlock);
		// TODO Auto-generated constructor stub
	}

	public static int phase_idx = 3; 
	
	/**
	 * @param paramBlock
	 */
	public SquareWaveFunctionTerm1D(ParameterBlock paramBlock) {
		
		super(paramBlock);
		
	}

	/**
	 * @return the initial phase
	 */
	public double getInitialPhase() {
		
		return paramBlock.getDoubleParameter(phase_idx);
	}
	
	/**
	 * @param phase the initial phase to set
	 */
	public void setInitialPhase(double phase) {
		
		paramBlock.set( phase, phase_idx );

	}
	
	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm1D#create(double[])
	 */
	@Override
	public double[] create(double[] indices) {
		double width = getWidth(), center = getCenter(), amplitude = getAmplitude();
		double phase = getInitialPhase() % 360;
		if (width == 0 || !Double.isFinite(width) || !Double.isFinite(center) || !Double.isFinite(phase))
			throw new IllegalArgumentException("Square Wave requires a finite, nonzero period and finite center and phase.");

		// Work in degrees times period. A rounded cosine can have either sign
		// at an exact quarter turn, changing a zero into a full-height sample.
		double turn = 360 * Math.abs(width);
		double offset = width * phase - center * 360;
		boolean grid = onExactGrid(width) && onExactGrid(center) && onExactGrid(phase);
		double[] samples = new double[indices.length];
		for (int i = 0; i < samples.length; i++) {
			double x = indices[i];
			double position = Math.fma(360, x, offset);
			double turns = Math.rint(position / turn);
			double distance = Math.abs(Math.fma(-turns, turn, position));
			double margin = turn / 4 - distance;
			// The common sample grid is exact. For fractional parameters,
			// recompute uncertain signs rather than declaring a band of zeros.
			if (!(grid && onExactGrid(x))) {
				double scale = Math.abs(x) * 360 + Math.abs(center) * 360 + turn;
				if (!(Math.abs(margin) > 16 * Math.ulp(scale)))
					margin = exactSign(x, center, width, phase);
			}
			samples[i] = margin > 0 ? amplitude : margin < 0 ? -amplitude : 0;
		}
		return samples;
	}

	// Up to 20 fractional bits in width × phase, plus 21 whole bits,
	// leave enough of the 53-bit significand for the factor 360 and sums.
	private static boolean onExactGrid(double value) {
		return Math.abs(value) < 0x1p21 && value * 1024 == Math.rint(value * 1024);
	}

	private static int exactSign(double x, double center, double width, double phase) {
		var period = new BigDecimal(width);
		var degrees = BigDecimal.valueOf(360);
		var turn = period.abs().multiply(degrees);
		var position = new BigDecimal(x).subtract(new BigDecimal(center)).multiply(degrees)
				.add(period.multiply(new BigDecimal(phase)));
		var remainder = position.remainder(turn).abs();
		return turn.compareTo(remainder.min(turn.subtract(remainder)).multiply(BigDecimal.valueOf(4)));
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
		
		//parameter classes with exponent
		Class[] param_classes = { Double.class, Double.class, Double.class, Double.class };
		model.setParamClasses( param_classes );
		
		String[] param_names = { "A"+'\u2080', "x"+'\u2080', "X"+'\u2080', '\u03D5'+""+'\u2080'+" ("+'\u00B0'+")" }; 
		model.setParamNames( param_names );
		
		Object[] param_defaults = { new Double(1), new Double( 0 ), new Double( 32 ), new Double( 0 )}; 
		model.setParamDefaults( param_defaults );
		
//		model.setLargeIcon("/functionIcons/SquareWave1DLarge.png");
//		model.setSmallIcon("/functionIcons/SquareWave1DSmall.png");
		model.setName("Square Wave");
		
		SpinnerNumberModel amplitudeSpinnerModel = new SpinnerNumberModel( 1.0, -100000.0, 100000.0, 0.1);
		SpinnerNumberModel centerSpinnerModel = new SpinnerNumberModel( 0.0, -100000.0, 100000.0, 1.0);
		SpinnerNumberModel widthSpinnerModel = new SpinnerNumberModel( 32.0, -100000.0, 100000.0, 1.0);
		SpinnerNumberModel phaseSpinnerModel = new SpinnerNumberModel( 0.0, -100000.0, 100000.0, 90 );
		
		SpinnerNumberModel[] spinnerModels = { amplitudeSpinnerModel, centerSpinnerModel, 
				widthSpinnerModel, phaseSpinnerModel };
		model.setSpinnerModels(spinnerModels);
		
		model.setDocPath("/functiondoc/squarewave.html");
	}
	
	@Override
	public String getEquation(String[] variables) {
	
		return amplitudeMultiplierString() + "SGN[cos[2\u03C0("+formattedParamString(variables[0])+")"+ StringConversions.PhaseString(getInitialPhase())+"]]"; 
	}
}
