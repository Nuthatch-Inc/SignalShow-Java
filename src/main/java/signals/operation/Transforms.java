package signals.operation;

import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;

public class Transforms {
	
	public static final int NORMALIZE_ROOT_N = 0; 
	public static final int NORMALIZE_N = 1; 
	public static final int NORMALIZE_NONE = 2; 

	public static Function fft1D( Function input, boolean inverse, int normalization ) {

		double[] real = input.getReal(); 
		double[] imag = input.getImaginary(); 
		boolean zeroCentered = input.isZeroCentered(); 

		double[][] output = computeFFT1D( real, imag, zeroCentered, inverse, normalization );
		String name = fftLabel(input, inverse, normalization, real.length);
		return FunctionFactory.createFunction1D( output[0], output[1], zeroCentered, name ); 

	}

	public static Function fft2D( Function input, boolean inverse, int normalization ) {

		double[] real = input.getReal(); 
		double[] imag = input.getImaginary(); 
		boolean zeroCentered = input.isZeroCentered(); 
		int x_dimension = ((Function2D)input).getDimensionX();
		int y_dimension = ((Function2D)input).getDimensionY();

		double[][] output = computeFFT2D( real, imag, zeroCentered, inverse, x_dimension, y_dimension, normalization );
		String name = fftLabel(input, inverse, normalization, real.length);
		return FunctionFactory.createFunction2D( output[0], output[1], zeroCentered, name, x_dimension, y_dimension ); 
	}
	
	// The plot and a copied result share this description. Both transform
	// directions use the selected divisor, including for rectangular images.
	private static String fftLabel(Function input, boolean inverse, int normalization, int samples) {
		String scale = switch (normalization) {
			case NORMALIZE_N -> "Divide by " + samples;
			case NORMALIZE_ROOT_N -> "Divide by √" + samples;
			default -> "No Normalization";
		};
		return (inverse ? "Inverse FFT" : "FFT") + " [" + scale + "](" + input.getCompactDescriptor() + ")";
	}

	//DCT assumes range of indices is [0, N-1]
	public static double[][] computeDCT1D( double[] real, double[] imaginary ) {
		
		//create complex variable flipped, whose first half is real and imaginary, and whose second half
		// is the flipped version of real and imaginary
		
		int dimension = real.length; 
		int twoN = 2 * dimension; 
		
		double[] flippedR = new double[twoN]; 
		double[] flippedI = new double[twoN]; 
		
		double piOver2N = Math.PI / (double)( twoN ); 
		
		double[] multiplierR = new double[dimension]; 
		double[] multiplierI = new double[dimension];

		//create "flipped" arrays. These are even-dimensioned (size 2 N)
		for( int i = 0; i < dimension; i++ ) {
			
			//calculate "first half forward, second half flipped" arrays
			flippedR[twoN - 1 - i] = flippedR[i] = real[i]; 
			flippedI[twoN - 1- i] = flippedI[i] = imaginary[i]; 
			
			//calculate multiplier arrays
			multiplierR[i] = Math.cos( piOver2N * i ); 
			multiplierI[i] = -Math.sin( piOver2N * i ); 
		}
	
		//perform the forward FFT on flippedR and flippedI. Don't checkerboard (assume 0 start). Don't normalize.
		double[][] transformed = computeFFT1D(flippedR, flippedI, false, false, NORMALIZE_NONE); 
		
		//must call in this order!
		double[][] product = ArrayMath.multiply( multiplierR, multiplierI, transformed[0], transformed[1] );
		
		double[] productR = product[0];
		double[] productI = product[1];
		
		double[] outputR = new double[dimension]; 
		double[] outputI = new double[dimension]; 
		
		outputR[0] = productR[0]; 
		outputI[0] = productI[0];
	
		double sqrt2 = Math.sqrt( 2.0 ); 
		
		for( int i = 1; i < dimension; i++ ) {
			
			outputR[i] = sqrt2 * productR[i]; 
			outputI[i] = sqrt2 * productI[i];
		}
		
		double[][] output = { outputR, outputI }; 
		return output; 
		
	}//DCT
	
	
	public static double[][] computeInverseDCT1D( double[] real, double[] imaginary ) {
		
		int dimension = real.length; 
		int twoN = 2 * dimension; 
		
		double[] multiplierR = new double[twoN]; 
		double[] multiplierI = new double[twoN]; 
		
		double piOver2N = Math.PI / (double)( twoN ); 
		
		double[] inputR = new double[twoN]; 
		double[] inputI = new double[twoN]; 
		
		double a = 1.0 / Math.sqrt( 2.0 ); 
		
		for( int i = 0; i < dimension; i++ ) {
			
			//create multiplier
			multiplierR[i] = Math.cos( piOver2N * i ); 
			multiplierI[i] = Math.sin( piOver2N * i ); 
		}
		
		for( int i = dimension; i < twoN; i++ ) {
			
			//create multiplier
			multiplierR[i] = -Math.cos( piOver2N * i ); 
			multiplierI[i] = -Math.sin( piOver2N * i ); 
		}
		
		//special cases
		inputR[0] = real[0]; 
		inputI[0] = imaginary[0]; 
		
		for( int i = 1; i < dimension; i++ ) {
			
			//create input
			inputR[twoN - i] = inputR[i] = a * real[i]; 
			inputI[twoN - i] = inputI[i] = a * imaginary[i]; //0 at N
			
		}
		
		//multiply
		double[][] product = ArrayMath.multiply( multiplierR, multiplierI, inputR, inputI );
		
		//ifft
		double[][] transformed = computeFFT1D(product[0], product[1], false, true, NORMALIZE_NONE);
		
		//another normalization question
		double[] outputR = new double[dimension]; 
		double[] outputI = new double[dimension]; 
		
		for( int i = 0; i < dimension; i++ ) {
			
			outputR[i] = transformed[0][i] / twoN; 
			outputI[i] = transformed[1][i] / twoN; 
		}
		
		double[][] output = { outputR, outputI }; 
		return output; 
		
	}//IDCT
	
	/** Circular convolution, or correlation with the conjugate of B's spectrum.
	 * Both inputs are on the first grid. The only disposable input planes
	 * are the private arrays allocated when aligning the second signal. */
	static double[][] circularProduct(double[] ar, double[] ai, double[] br, double[] bi,
			int width, int height, boolean centered, boolean correlate, boolean temporaryRight) {
		checkGrid(ar, ai, width, height);
		checkGrid(br, bi, width, height);
		return CircularProduct.apply(ar, ai, br, bi, width, height, centered, correlate, temporaryRight);
	}

	static double[][] fftProduct(double[] ar, double[] ai, double[] br, double[] bi,
			int width, int height, boolean centered, boolean correlate, boolean temporaryRight) {
		GridTransform forward = new GridTransform(width, height, centered, false);
		double[][] a = forward.apply(ar, ai, NORMALIZE_NONE, false);
		boolean shared = ar == br && ai == bi;
		if (shared && correlate) {
			for (int k = 0; k < ar.length; k++) {
				double r = a[0][k], j = a[1][k];
				a[0][k] = r * r + j * j;
				a[1][k] = 0;
			}
		} else {
			double[][] b = shared ? a : forward.apply(br, bi, NORMALIZE_NONE, temporaryRight);
			for (int k = 0; k < ar.length; k++) {
				double r = a[0][k], j = a[1][k], u = b[0][k], v = correlate ? -b[1][k] : b[1][k];
				a[0][k] = r * u - j * v;
				a[1][k] = r * v + j * u;
			}
		}
		return inverseInPlace(a[0], a[1], centered, width, height);
	}

	/** Magnitude cepstrum or its zero-phase inverse. */
	public static double[][] cepstrum1D(double[] real, double[] imaginary, boolean zeroCentered, boolean inverse) {
		return Cepstrum.compute(real, imaginary, zeroCentered, real.length, 1, inverse, CepstrumOp.Mode.MAGNITUDE);
	}

	public static double[][] cepstrum2D(double[] real, double[] imaginary, boolean zeroCentered, boolean inverse,
			int width, int height) {
		return Cepstrum.compute(real, imaginary, zeroCentered, width, height, inverse, CepstrumOp.Mode.MAGNITUDE);
	}

	private static void checkGrid(double[] re, double[] im, int width, int height) {
		if (width <= 0 || height <= 0 || (long) width * height != re.length || im.length != re.length) {
			throw new IllegalArgumentException("Both FFT channels must match the positive image dimensions.");
		}
	}

	public static double[][] computeFFT2D(double[] re, double[] im, boolean zeroCentered, boolean inverse,
			int width, int height, int normalization) {
		checkGrid(re, im, width, height);
		return new GridTransform(width, height, zeroCentered, inverse).apply(re, im, normalization, false);
	}

	/** Each FftPlan reads a complete row or column before writing it. The
	 * caller must own both spectrum arrays to consume them in place. */
	static double[][] inverseInPlace(double[] re, double[] im, boolean centered, int width, int height) {
		return new GridTransform(width, height, centered, true).apply(re, im, NORMALIZE_N, true);
	}

	/** A private pair of axis plans. A circular product transforms its two
	 * inputs in sequence, so the second input can reuse the first plan's
	 * workspace and precomputed Bluestein kernels. */
	private static final class GridTransform {
		private final int width;
		private final FftPlan rows, columns;

		GridTransform(int width, int height, boolean centered, boolean inverse) {
			this.width = width;
			rows = new FftPlan(width, centered, inverse);
			if (height == 1) columns = null;
			else columns = width == height ? rows : new FftPlan(height, centered, inverse);
		}

		double[][] apply(double[] re, double[] im, int normalization, boolean inPlace) {
			double[] outReal = inPlace ? re : new double[re.length];
			double[] outImag = inPlace ? im : new double[im.length];
			for (int offset = 0; offset < re.length; offset += width) {
				rows.transform(re, im, outReal, outImag, offset, 1);
			}
			// Raster order starts at the top. Read and write each column from
			// the bottom, so increasing physical Y agrees with increasing frequency.
			if (columns != null) {
				for (int x = 0; x < width; x++) {
					columns.transform(outReal, outImag, outReal, outImag, re.length - width + x, -width);
				}
			}
			return scaleFFT(outReal, outImag, normalization);
		}
	}

	public static double[][] bitReverseCopy( double[][] array, int numBitsCol, int numBitsRow ) {

		int numRows = array.length; 
		int numCols = array[0].length; 
		double[][] copy = new double[numRows][numCols]; 

		int[] reversedColIndex = FFTCoefficients.getBitReverseIndices(numCols);
		int[] reversedRowIndex = FFTCoefficients.getBitReverseIndices(numRows);


		for( int row = 0; row < numRows; row++ ) {

			//int reversedRowIndex = reverseBits( row , numBitsRow );

			for( int col = 0; col < numCols; col++ ) {

				copy[reversedRowIndex[row]][reversedColIndex[col]] = array[row][col]; 
			}
		} 

		return copy;

	} 

	public static double[][] computeFFT1D(double[] real, double[] imaginary,
			boolean zeroCentered, boolean inverse, int normalization) {
		if (real.length == 0 || real.length != imaginary.length) {
			throw new IllegalArgumentException("Both FFT channels must have the same positive length.");
		}
		return new GridTransform(real.length, 1, zeroCentered, inverse).apply(real, imaginary, normalization, false);
	}

	private static double[][] scaleFFT(double[] real, double[] imaginary, int normalization) {
		if (normalization == NORMALIZE_N || normalization == NORMALIZE_ROOT_N) {
			double divisor = normalization == NORMALIZE_N ? real.length : Math.sqrt(real.length);
			ArrayUtilities.normalize(real, divisor);
			ArrayUtilities.normalize(imaginary, divisor);
		}
		return new double[][] { real, imaginary };
	}

	public static double[][] butterfly(double[] real, double[] imaginary, double[] realCoef,
			double[] imagCoef, int lgDimension, int dimension) {
		double[] outReal = bitReverseCopy(real, lgDimension);
		double[] outImag = bitReverseCopy(imaginary, lgDimension);
		FftPlan.butterflies(outReal, outImag, realCoef, imagCoef);
		return new double[][] { outReal, outImag };
	}

	/** Rotate a centered sequence to put its physical origin first. */
	public static double[] swapHalves(double[] input) {
		int origin = input.length / 2, tail = input.length - origin;
		double[] output = new double[input.length];
		System.arraycopy(input, origin, output, 0, tail);
		System.arraycopy(input, 0, output, tail, origin);
		return output;
	}

	public static double[] bitReverseCopy( double[] array, int numBits ) {

		int dimension = array.length; 
		double[] copy = new double[dimension]; 
		
		int[] bitReverseIndices = FFTCoefficients.getBitReverseIndices(dimension); 

		for( int i = 0; i < dimension; i++ ) {

			int reversedIndex = bitReverseIndices[i];
			copy[reversedIndex] = array[i]; 
		} 

		return copy;

	} 



}
