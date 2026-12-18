/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;
import java.util.Random;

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
		Counts counts = Counts.forMean(mean);
		Random rand = new Random(getSeed());
		for (int i = 0; i < dimension; i++) noise[i] = counts.sample(rand.nextDouble());
		return noise;
	}

	/** Start at the mode to avoid both exp(mean) overflow and exp(-mean) underflow. */
	private record Counts(int first, double[] cdf) {
		private static boolean hasTail(double weight, double ratio) {
			// The ratios decrease away from the mode. Bound the entire
			// remaining tail by a geometric series, relative to the peak.
			return weight * ratio > (1 - ratio) * (Math.ulp(1.0) / 4);
		}

		static Counts forMean(double mean) {
			int mode = (int)mean, first = mode, last = mode;
			double weight = 1;
			while (first > 0 && hasTail(weight, first / mean)) {
				weight *= first / mean;
				first--;
			}
			weight = 1;
			while (hasTail(weight, mean / (last + 1))) {
				last++;
				weight *= mean / last;
			}

			// Keep just the observable interval, not 100,000 empty bins.
			double[] cdf = new double[last - first + 1];
			cdf[mode - first] = 1;
			for (int k = mode; k > first; k--) cdf[k - first - 1] = cdf[k - first] * k / mean;
			for (int k = mode; k < last; k++) cdf[k - first + 1] = cdf[k - first] * mean / (k + 1);
			for (int i = 1; i < cdf.length; i++) cdf[i] += cdf[i - 1];
			double total = cdf[cdf.length - 1];
			for (int i = 0; i < cdf.length; i++) cdf[i] /= total;
			return new Counts(first, cdf);
		}

		int sample(double draw) {
			if (draw == 0) return 0;
			int lo = 0, hi = cdf.length - 1;
			while (lo < hi) {
				int mid = (lo + hi) >>> 1;
				if (draw < cdf[mid]) hi = mid;
				else lo = mid + 1;
			}
			return first + lo;
		}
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
