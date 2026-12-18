package signals.gui.plot;

import java.lang.ref.SoftReference;
import java.util.HashMap;

import signals.core.PolarFunctionMath;

/**
 * Creates and stores indices
 * @author Juliet
 *
 */
public class Indices {
	
	@SuppressWarnings("unchecked")
	protected HashMap<String, SoftReference> indices1D; 
	@SuppressWarnings("unchecked")
	protected HashMap<String, SoftReference> angleIndices; 
	@SuppressWarnings("unchecked")
	protected HashMap<String, SoftReference> sliceRadius; 

	// Protected constructor is sufficient to suppress unauthorized calls to the constructor
	@SuppressWarnings("unchecked")
	protected Indices() {
		
		indices1D = new HashMap<String, SoftReference>(); 
		angleIndices = new HashMap<String, SoftReference>(); 
		sliceRadius = new HashMap<String, SoftReference>(); 
	}

	/**
	 * SingletonHolder is loaded on the first execution of Singleton.getInstance() 
	 * or the first access to SingletonHolder.instance , not before.
	 */
	private static class SingletonHolder { 
		private final static Indices INSTANCE = new Indices();
	}

	public static Indices getInstance() {
		return SingletonHolder.INSTANCE;
	}
	
	public static double[] indices1D( int dimension, boolean zeroCentered ) {
		
		return (double[]) getInstance().getIndices1D(dimension, zeroCentered).get();
	}
	
	public static double[] angleIndices( int x_dimension, int y_dimension, boolean zeroCentered ) {
		
		return (double[]) getInstance().getAngleIndices(x_dimension, y_dimension, zeroCentered).get();
	}
	
	public static double[] sliceRadius( int x_dimension, int y_dimension, boolean zeroCentered ) {
		
		return (double[]) getInstance().getSliceRadius(x_dimension, y_dimension, zeroCentered).get();
	}
	
	@SuppressWarnings("unchecked")
	private SoftReference getIndices1D( int dimension, boolean zeroCentered ) {
		
		String key = dimension + " " + zeroCentered; 
		SoftReference indices = null; 
		if( !indices1D.containsKey(key) || indices1D.get(key).get() == null ) {
			
			indices = new SoftReference( createIndices1D( dimension, zeroCentered ) );
			indices1D.put( key, indices );
			
		} else indices = indices1D.get(key); 
		
		return indices; 
	}
	
	@SuppressWarnings("unchecked")
	private SoftReference getAngleIndices( int x_dimension, int y_dimension, boolean zeroCentered  ) {
		
		String key = x_dimension + " " + y_dimension + " " + zeroCentered; 
		SoftReference indices = null; 
		if( !angleIndices.containsKey(key) || angleIndices.get(key).get() == null  ) {
			
			indices = new SoftReference(createAngles(x_dimension, y_dimension, zeroCentered));
			angleIndices.put( key, indices );
			
		} else indices = angleIndices.get(key); 
		
		return indices; 
	}
	
	@SuppressWarnings("unchecked")
	private SoftReference getSliceRadius( int x_dimension, int y_dimension, boolean zeroCentered  ) {
		
		String key = x_dimension + " " + y_dimension + " " + zeroCentered; 
		SoftReference indices = null; 
		if( !sliceRadius.containsKey(key) || sliceRadius.get(key).get() == null  ) {
			
			indices = new SoftReference(PolarFunctionMath.sliceRadius(x_dimension, y_dimension, zeroCentered));
			sliceRadius.put( key, indices );
			
		} else indices = sliceRadius.get(key); 
		
		return indices; 
	}
	
	private double[] createIndices1D( int dimension, boolean zeroCentered ) {
		
		int firstIndex = zeroCentered ? (-dimension/2) : 0; 

		double[] indices = new double[dimension]; 

		for( int i = 0; i < dimension;  ++i ) {

			indices[i] = firstIndex++;

		}
		
		return indices; 
		
	}
	
	private static double[] createAngles(int width, int height, boolean centered) {
		double[] angles = new double[width * height];
		if (!centered) {
			for (int row = 0; row < height; row++) {
				int y = height - 1 - row;
				for (int x = 0; x < width; x++) {
					angles[row * width + x] = Math.toDegrees(Math.atan2(y, x));
				}
			}
			angles[(height - 1) * width] = 90;
			return angles;
		}

		// The origin is counted from the bottom. On even axes the negative
		// half extends one sample farther than the positive half.
		int originX = width / 2, originRow = height - 1 - height / 2;
		for (int y = 0; y <= height / 2; y++) {
			int upper = (originRow - y) * width, lower = (originRow + y) * width;
			for (int x = 0; x <= width / 2; x++) {
				int left = originX - x, right = originX + x;
				// Evaluate one angle per quadrant group. SignalShow assigns
				// 90° to the undefined origin and 180° to the negative x axis.
				double angle = x == 0 ? 90 : Math.toDegrees(Math.atan((double) y / x));
				if (upper >= 0) {
					if (right < width) angles[upper + right] = angle;
					if (x > 0) angles[upper + left] = 180 - angle;
				}
				if (y > 0) {
					if (right < width) angles[lower + right] = -angle;
					if (x > 0) angles[lower + left] = angle - 180;
				}
			}
		}
		return angles;
	}
}
