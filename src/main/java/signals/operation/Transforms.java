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
		String name = "FFT{ " + input.getCompactDescriptor() + " }"; 
		return FunctionFactory.createFunction1D( output[0], output[1], zeroCentered, name ); 

	}

	public static Function fft2D( Function input, boolean inverse, int normalization ) {

		double[] real = input.getReal(); 
		double[] imag = input.getImaginary(); 
		boolean zeroCentered = input.isZeroCentered(); 
		int x_dimension = ((Function2D)input).getDimensionX();
		int y_dimension = ((Function2D)input).getDimensionY();

		double[][] output = computeFFT2D( real, imag, zeroCentered, inverse, x_dimension, y_dimension, normalization );
		String name = "FFT{ " + input.getCompactDescriptor() + " }"; 
		return FunctionFactory.createFunction2D( output[0], output[1], zeroCentered, name, x_dimension, y_dimension ); 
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
	
	/**
	* Magnitude cepstrum: IFFT(log(abs(FFT(input)))).
	* Inverse mode uses IFFT(exp(FFT(input))); discarded spectral phase is not restored.
	*/ 
	public static double[][] cepstrum1D( double real[], double imaginary[], boolean zeroCentered, boolean inverse ) {
		
		double[][] transformed = computeFFT1D( real, imaginary, zeroCentered, false, NORMALIZE_NONE);
		
		double[][] output = inverse ? ArrayMath.exponent( transformed[0], transformed[1]) : 
					ArrayMath.logarithm( transformed[0], transformed[1]); 
		
		return computeFFT1D( output[0], output[1], zeroCentered, true, NORMALIZE_N );
		
	} 
	
	public static double[][] cepstrum2D( double real[], double imaginary[], boolean zeroCentered, boolean inverse, 
					int x_dimension, int y_dimension ) {
		
		double[][] transformed = computeFFT2D( real, imaginary, zeroCentered, false,
								x_dimension, y_dimension, NORMALIZE_NONE); 
		
		double[][] output = inverse ? ArrayMath.exponent( transformed[0], transformed[1]) : 
					ArrayMath.logarithm( transformed[0], transformed[1]); 
		
		return computeFFT2D( output[0], output[1], zeroCentered, true,
							x_dimension, y_dimension, NORMALIZE_N );
		
	} 

	public static double[][] computeFFT2D(double[] re, double[] im, boolean zeroCentered, boolean inverse,
			int width, int height, int normalization) {
		if (width <= 0 || height <= 0 || (long) width * height != re.length || im.length != re.length) {
			throw new IllegalArgumentException("Both FFT channels must match the positive image dimensions.");
		}
		double[] outReal = new double[re.length], outImag = new double[im.length];
		FftPlan rows = new FftPlan(width, zeroCentered, inverse);
		for (int offset = 0; offset < re.length; offset += width) {
			rows.transform(re, im, outReal, outImag, offset, 1);
		}

		// Raster order starts at the top. Read and write each column from
		// the bottom, so increasing physical Y agrees with increasing frequency.
		FftPlan columns = width == height ? rows : new FftPlan(height, zeroCentered, inverse);
		for (int x = 0; x < width; x++) {
			columns.transform(outReal, outImag, outReal, outImag, re.length - width + x, -width);
		}
		return scaleFFT(outReal, outImag, normalization);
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
		int n = real.length;
		double[] outReal = new double[n], outImag = new double[n];
		FftPlan plan = new FftPlan(n, zeroCentered, inverse);
		plan.transform(real, imaginary, outReal, outImag, 0, 1);
		return scaleFFT(outReal, outImag, normalization);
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
