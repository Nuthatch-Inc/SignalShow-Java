/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.Constants;
import signals.core.DataGeneratorTypeModel;
import signals.operation.Interpolator;

/**
 * @author Juliet
 * Stores data that is not associated with an analytic function. Analogous to a 1D image
 */
public class DataFunctionTerm1D extends AnalyticFunctionTerm1D {
	
	private boolean hasDescriptor;
	private String descriptor;

	public DataFunctionTerm1D() {
		super();
	}

	private int mode;
	private double scaleFactor = 1;

	public DataFunctionTerm1D(ParameterBlock paramBlock) {
		super(paramBlock);
	}

	@Override
	public DataFunctionTerm1D getInstance(ParameterBlock paramBlock) {
		DataFunctionTerm1D result = new DataFunctionTerm1D(paramBlock);
		// Definition copies supply independent samples, but these settings live
		// outside the parameter block and must also survive duplication.
		result.mode = mode;
		result.scaleFactor = scaleFactor;
		result.hasDescriptor = hasDescriptor;
		result.descriptor = descriptor;
		return result;
	}

	/** Optional label supplied with imported data, before equation formatting. */
	public String getDescriptor() {
		return hasDescriptor ? descriptor : null;
	}

	public void setDescriptor(String descriptor) {
		this.descriptor = descriptor;
		hasDescriptor = true; 
	}



	/**
	 * @return the mode
	 */
	public int getMode() {
		return mode;
	}

	/**
	 * @param mode the mode to set
	 */
	public void setMode(int mode) {
		this.mode = mode;
	}

	
	
	@Override
	public String getEquation(String[] variables) {
		if( hasDescriptor ) return descriptor; 
		else return super.getEquation(variables);
	}

	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm1D#addTo(double[], double[])
	 */
	@Override
	public double[] create(double[] indices) {
		return create(indices, indices.length, indices.length > 0 && indices[0] != 0);
	}

	@Override
	public double[] create(double[] indices, int referenceDimension, boolean referenceZeroCentered) {
		return sampledProfile(indices, indices.length, referenceDimension, referenceZeroCentered);
	}

	public double getScaleFactor() { return scaleFactor; }

	public void setScaleFactor(double factor) {
		if (!Double.isFinite(factor) || factor <= 0) throw new IllegalArgumentException("Scale must be positive.");
		scaleFactor = factor;
	}

	public boolean usesFactor() { return mode == Constants.SCALE_BY_FACTOR_MODE; }

	/** Keep the spacing handle on the positive side of a centered unit-scale profile. */
	public double unitHandleDistance() {
		return hasData() ? Math.max(1, (getOriginalData().length - 1) / 2) : 1;
	}

	// Width is displayed in samples, stored as a half-width. Convert only after doubling.
	private int scaledWidth() {
		return (int) (2 * getWidth());
	}

	/** Number of positions inside the support on a unit-spaced plot, including
	 * interpolated edges and ignoring the amplitudes of the stored samples. */
	public int positionsOnGrid(int length, boolean centered) {
		if (!hasData() || length == 0 || getOriginalData().length == 0) return 0;
		int origin = centered ? length / 2 : 0;
		double low, high;
		if (usesFactor()) {
			int n = getOriginalData().length, offset = centered ? n / 2 : 0;
			// Zero-valued taps just outside the stored samples form the boundary.
			low = Math.floor(getCenter() - scaleFactor * (offset + 1)) + 1;
			high = Math.ceil(getCenter() + scaleFactor * (n - offset)) - 1;
		} else if (mode == Constants.SCALE_AND_PAD_MODE) {
			int width = scaledWidth();
			low = (double)(int)getCenter() - width / 2;
			high = low + width - 1;
		} else {
			low = Math.ceil((int)getCenter() - getWidth());
			high = Math.floor((int)getCenter() + getWidth());
		}
		return (int) Math.max(0, Math.min(high, length - 1 - origin) - Math.max(low, -origin) + 1);
	}

	@Override
	public double[] create(int dimension, boolean zeroCentered) {
		return sampledProfile(null, dimension, dimension, zeroCentered);
	}

	private double[] sampledProfile(double[] indices, int length, int referenceDimension, boolean centered) {
		if (!hasData() || getOriginalData().length == 0) return new double[length];
		double[] data = getOriginalData();
		double amplitude = getAmplitude();
		int origin = centered ? referenceDimension / 2 : 0;
		if (usesFactor()) {
			double[] result = new double[length];
			int offset = centered ? data.length / 2 : 0;
			double center = getCenter();
			for (int i = 0; i < length; i++) {
				double x = indices == null ? i - origin : indices[i];
				double position = (x - center) / scaleFactor + offset;
				result[i] = amplitude * Interpolator.sample(data, position);
			}
			return result;
		}

		int center = (int)getCenter();
		double halfWidth = getWidth();
		double start, end;
		if (mode == Constants.CROP_MODE) {
			// Crop the domain of the original 1D editor, independent of
			// how many pixels requested it or in which order.
			start = -origin;
			end = start + referenceDimension - 1;
		} else if (mode == Constants.SCALE_AND_PAD_MODE) {
			int width = scaledWidth();
			start = (double)center - width / 2;
			end = start + width - 1;
		} else {
			throw new IllegalArgumentException("Unsupported sampled profile mode.");
		}

		if (indices == null && data.length == length && start == -origin && end == length - 1 - origin
				&& (mode != Constants.CROP_MODE || center - halfWidth <= start && center + halfWidth >= end)) {
			return getScaledResizedData(length, centered);
		}
		double[] output = new double[length];
		for (int i = 0; i < length; i++) {
			double coordinate = indices == null ? i - origin : indices[i];
			if (coordinate < start || coordinate > end) continue;
			if (mode == Constants.CROP_MODE
					&& (coordinate < center - halfWidth || coordinate > center + halfWidth)) continue;
			double position = end == start ? 0 : (coordinate - start) * (data.length - 1) / (end - start);
			output[i] = amplitude * Interpolator.sample(data, position);
		}
		return output;
	}

	public double[] getResizedData(int dimension, boolean zeroCentered) {
		return Interpolator.linearInterpolate(getOriginalData(), dimension);
	}

	public double[] getScaledResizedData(int dimension, boolean zeroCentered) {
		double[] result = getResizedData(dimension, zeroCentered);
		double amplitude = getAmplitude();
		if (amplitude != 1) {
			for (int i = 0; i < result.length; i++) result[i] *= amplitude;
		}
		return result;
	}

	public int boundValue(int value, int min, int max) {
		return Math.max(min, Math.min(value, max));
	}

	@SuppressWarnings("unchecked")
	public void initTypeModel( DataGeneratorTypeModel model ) {

		super.initTypeModel(model);

		Class[] sourceClasses = { double[].class };
		model.setSourceClasses( sourceClasses );

		String[] sourceNames = { "original data" }; 
		model.setSourceNames( sourceNames ); 

//		model.setLargeIcon("/functionIcons/Data1DLarge.png");
//		model.setSmallIcon("/functionIcons/Data1DSmall.png");
		model.setName("Data");
		model.setParamNames(new String[]{"A₀", "x₀", "Width"});
		
		model.setDocPath("/functiondoc/data1D.html");
	}

	public double[] getOriginalData() {

		return (double[])paramBlock.getSource(0);
	}
	
	public boolean hasData() {
		
		return paramBlock.getNumSources() > 0;
	}

	/* (non-Javadoc)
	 * @see signals.function.AnalyticFunctionTerm1D#isHalfWidthDefined()
	 */
	@Override
	public boolean isHalfWidthDefined() {
		return true;
	}
	
}
