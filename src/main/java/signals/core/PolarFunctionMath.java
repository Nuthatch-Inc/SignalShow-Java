package signals.core;

public class PolarFunctionMath {

	// Sort |x| and |y| so rotations and reflections can share one radial
	// evaluation. Row m contains (m,0) through (m,min(m,shortAxis)).
	// A rectangle never needs the rest of the enclosing square.
	private static int rowStart(int m, int shortAxis) {
		int end = Math.min(m, shortAxis);
		return Math.toIntExact((end + 1L) * (2L * m - end) / 2);
	}

	public static double[] sliceRadius(int width, int height, boolean centered) {
		int maxX = centered ? width / 2 : width - 1;
		int maxY = centered ? height / 2 : height - 1;
		int longAxis = Math.max(maxX, maxY), shortAxis = Math.min(maxX, maxY);
		double[] radii = new double[rowStart(longAxis + 1, shortAxis)];
		int k = 0;
		for (int m = 0; m <= longAxis; m++) {
			for (int n = 0; n <= Math.min(m, shortAxis); n++) {
				radii[k++] = Math.sqrt((double) m * m + (double) n * n);
			}
		}
		return radii;
	}

	public static double[] reflect(double[] values, int width, int height, boolean centered) {
		int originX = centered ? width / 2 : 0, originY = centered ? height / 2 : 0;
		int maxX = centered ? originX : width - 1;
		int maxY = centered ? originY : height - 1;
		int longAxis = Math.max(maxX, maxY), shortAxis = Math.min(maxX, maxY);
		// Accept callers passing a full triangular slice as in older versions.
		if (values.length > rowStart(longAxis + 1, shortAxis)) shortAxis = longAxis;
		int[] starts = new int[longAxis + 1];
		for (int m = 0; m < starts.length; m++) starts[m] = rowStart(m, shortAxis);
		double[] output = new double[width * height];
		for (int row = 0; row < height; row++) {
			int y = Math.abs(height - 1 - row - originY);
			for (int col = 0; col < width; col++) {
				int x = Math.abs(col - originX);
				output[row * width + col] = values[starts[Math.max(x, y)] + Math.min(x, y)];
			}
		}
		return output;
	}

	public static double[] refelectZeroCentered(double[] values, int width, int height) {
		return reflect(values, width, height, true);
	}

	public static double[] reflectZeroStart(double[] values, int width, int height) {
		return reflect(values, width, height, false);
	}

	/**
	 * Given x and y indices, calculates the radius
	 * @param xIndices
	 * @param yIndices
	 * @return
	 */
	public static double[] radius( double[] xIndices, double[] yIndices ) {
	
		int dimension = xIndices.length; 
		double[] radius = new double[dimension]; 
	
		for( int i = 0; i < dimension; ++i ) {
	
			radius[i] = Math.sqrt( xIndices[i]*xIndices[i] + yIndices[i]*yIndices[i] );
		}
	
		return radius; 
	}

}
