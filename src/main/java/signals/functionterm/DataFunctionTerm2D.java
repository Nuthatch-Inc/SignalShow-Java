/**
 * 
 */
package signals.functionterm;

import java.awt.Rectangle;
import java.awt.image.renderable.ParameterBlock;

import javax.media.jai.Interpolation;
import javax.media.jai.InterpolationBilinear;
import javax.media.jai.PlanarImage;

import signals.core.DataGeneratorTypeModel;
import signals.gui.plot.ImageDisplayMath;
import signals.operation.Interpolator;

/**
 * @author Juliet
 * Stores data that is not associated with an analytic function. Analogous to a 1D image
 */
public class DataFunctionTerm2D extends ImageFunctionTerm2D {
	
	public DataFunctionTerm2D() {
		super();
		// TODO Auto-generated constructor stub
	}

	int data_idx, xdim_idx, ydim_idx; 
	
	public DataFunctionTerm2D(ParameterBlock paramBlock) {
		super(paramBlock);
		data_idx = 0; 
		xdim_idx = 1; 
		ydim_idx = 2;
	}

	/* (non-Javadoc)
	 * @see signals.function.ImageFunctionTerm2D#create(int, int, boolean)
	 */
	@Override
	public double[] create(int x_dimension, int y_dimension,
			boolean zeroCentered) {
		if (!hasData()) return new double[x_dimension*y_dimension];
		
		// Reuse raw samples only for an untransformed image on its original grid.
		double centerX = zeroCentered ? 0 : x_dimension / 2.0;
		double centerY = zeroCentered ? 0 : y_dimension / 2.0;
		if( x_dimension == getXDimension() && y_dimension == getYDimension()
				&& getWidth() == x_dimension && getHeight() == y_dimension
				&& getCenterX() == centerX && getCenterY() == centerY
				&& getAmplitude() == 1 ) {
			
			return getOriginalData(); 
		}
		
		//resize image
		return super.create(x_dimension, y_dimension, zeroCentered);
	}

	/** Fit pixel centers to the requested size, extending edge samples only
	 * inside the rectangle. Zero padding outside is handled by the caller. */
	@Override
	protected double[] scaledPixels(int width, int height, Rectangle region) {
		int w = getXDimension(), h = getYDimension();
		double[] data = getOriginalData(), out = new double[region.width * region.height];
		double amplitude = getAmplitude();
		double[] x = new double[region.width];
		for (int i = 0; i < x.length; i++) x[i] = position(region.x + i, w, width);
		int pixel = 0;
		for (int j = 0; j < region.height; j++) {
			double y = position(region.y + j, h, height);
			int upper = (int)y * w;
			double t = y - (int)y;
			for (double u : x) {
				double a = sampleRow(data, upper, u);
				double value = t == 0 ? a : Interpolator.blend(a, sampleRow(data, upper + w, u), t);
				out[pixel++] = amplitude * value;
			}
		}
		return out;
	}

	private static double position(int pixel, int source, int target) {
		return Math.clamp((pixel + .5) * source / target - .5, 0, source - 1);
	}

	private static double sampleRow(double[] data, int offset, double x) {
		int k = offset + (int)x;
		return x == (int)x ? data[k] : Interpolator.blend(data[k], data[k + 1], x - (int)x);
	}

	@SuppressWarnings("unchecked")
	public void initTypeModel( DataGeneratorTypeModel model ) {
		
		super.initTypeModel(model);
		
		Class[] sourceClasses = { double[].class, Integer.class, Integer.class };
		model.setSourceClasses( sourceClasses );
		
		String[] sourceNames = { "original data", "original width", "original height" }; 
		model.setSourceNames( sourceNames ); 
		
//		model.setLargeIcon("/functionIcons/Data1DLarge.png");
//		model.setSmallIcon("/functionIcons/Data1DSmall.png");
		model.setName("Data");
		
		model.setDocPath("/functiondoc/data2D.html");
	}

	@Override
	public Interpolation getInterpolation() {
		return new InterpolationBilinear();
	}
	
	@Override
	public PlanarImage loadImage() {
		
		return (PlanarImage) ImageDisplayMath.data2Image( getOriginalData(), getXDimension(), getYDimension() ); 
	
	}
	
	public double[] getOriginalData() {
		
		return (double[])paramBlock.getSource(data_idx);
	}
	
	public int getXDimension() {
		
		return (Integer)paramBlock.getSource(xdim_idx);
	}
	
	public int getYDimension() {
		
		return (Integer)paramBlock.getSource(ydim_idx);
	}

	public boolean hasData() {
		return paramBlock.getNumSources() > 0;
	}
	
}
