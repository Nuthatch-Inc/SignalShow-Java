/**
 * 
 */
package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import signals.core.Constants;
import signals.core.DataGeneratorTypeModel;
import signals.operation.ArrayUtilities;
import signals.operation.Interpolator;

/**
 * @author Juliet
 * Stores data that is not associated with an analytic function. Analogous to a 1D image
 */
public class DataFunctionTerm1D extends AnalyticFunctionTerm1D {
	
	boolean hasDescriptor; 
	String descriptor; 

	public DataFunctionTerm1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	int mode; 

	public DataFunctionTerm1D(ParameterBlock paramBlock) {
		super(paramBlock);
	}

	@Override
	public DataFunctionTerm1D getInstance(ParameterBlock paramBlock) {
		DataFunctionTerm1D result = new DataFunctionTerm1D(paramBlock);
		// Definition copies supply independent samples, but these settings live
		// outside the parameter block and must also survive duplication.
		result.mode = mode;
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

	// The editor displays a full width but stores half of it. Convert to
	// sample count after doubling so odd widths keep their last sample.
	private int scaledWidth() {
		return (int) (2 * getWidth());
	}

	private double[] sampledProfile(double[] indices, int length, int referenceDimension, boolean referenceZeroCentered) {
		double[] output = new double[length];
		if (!hasData()) return output;
		double[] data = getOriginalData();
		if (data.length == 0) return output;

		int center = (int)getCenter();
		double halfWidth = getWidth();
		double start, end;
		if (mode == Constants.CROP_MODE) {
			// Crop the same domain shown in the 1D editor, regardless of how many
			// pixels request samples from it (or the order of those coordinates).
			start = referenceZeroCentered ? -referenceDimension / 2 : 0;
			end = start + referenceDimension - 1;
		} else if (mode == Constants.SCALE_AND_PAD_MODE) {
			int width = scaledWidth();
			start = (double) center - width / 2;
			end = start + width - 1;
		} else {
			return create(length, referenceZeroCentered);
		}
		if (end < start) return output;

		int origin = referenceZeroCentered ? referenceDimension / 2 : 0;
		for (int i = 0; i < length; i++) {
			double coordinate = indices == null ? i - origin : indices[i];
			if (coordinate < start || coordinate > end) continue;
			if (mode == Constants.CROP_MODE
					&& (coordinate < center - halfWidth || coordinate > center + halfWidth)) continue;
			double position = end == start ? 0 : (coordinate - start) * (data.length - 1) / (end - start);
			int left = Math.min((int)Math.floor(position), data.length - 1);
			int right = Math.min(left + 1, data.length - 1);
			double fraction = position - left;
			output[i] = getAmplitude() * (data[left] + fraction * (data[right] - data[left]));
		}
		return output;
	}

	public double[] getResizedData(int dimension, boolean zeroCentered) {

		double[] data = getOriginalData(); 
		double[] interpolated = null; 
		if( dimension == data.length ) interpolated = ArrayUtilities.clone(data);
		else interpolated = Interpolator.linearInterpolate( data, dimension );
		return interpolated;

	}

	public double[] getScaledResizedData( int dimension, boolean zeroCentered ) {

		double[] interpolated = getResizedData(dimension, zeroCentered); 
		double amplitude = getAmplitude(); 

		if( amplitude != 1 ) {

			for( int i = 0; i < interpolated.length; ++i ) {

				interpolated[i] *= amplitude;
			}

		}

		return interpolated; 
	}

	/* (non-Javadoc)
	 * @see signals.core.FunctionTerm#addTo(int, double[])
	 */
	@Override
	public double[] create(int dimension, boolean zeroCentered) {
		
		if (!hasData() || getOriginalData().length == 0) return new double[dimension];

		int center = (int)getCenter(); 
		int width = scaledWidth();

		if( !zeroCentered ) {

			center -= dimension/2; 
		}

		if( dimension == width && center == 0 ) {

			return getScaledResizedData(dimension, zeroCentered);
		}

		double[] output = null; 

		switch( mode ) {

		case Constants.CROP_MODE: 
			output = createCropped(dimension, zeroCentered); 
			break; 
		case Constants.SCALE_AND_PAD_MODE: 
			// Sample only the visible grid, even when the requested width is much larger.
			output = sampledProfile(null, dimension, dimension, zeroCentered);
			break; 
		case Constants.SCALE_AND_WRAP_MODE:
			break; 
		case Constants.SCALE_AND_MIRROR_MODE: 
			break; 
		}

		return output;
	}

	public int boundValue( int value, int min, int max ) {

		return Math.max( min, Math.min( value, max ) );
	}

    private double[] createCropped(int dimension, boolean zeroCentered) {
        int center = (int)getCenter() + (zeroCentered ? dimension / 2 : 0);
        int halfWidth = (int)getWidth();
        int left = Math.max(0, center - halfWidth);
        int right = Math.min(dimension - 1, center + halfWidth);
        if (right < left) return new double[dimension];

        double[] output = getScaledResizedData(dimension, zeroCentered);
        java.util.Arrays.fill(output, 0, left, 0);
        java.util.Arrays.fill(output, right + 1, dimension, 0);
        return output;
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
