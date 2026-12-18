package signals.operation;

import java.util.Arrays;

public class ArrayMath {

	/** Legacy logarithm of magnitude. Only exact zero gets the historical sentinel. */
	public static double[][] logarithm(double[] real, double[] imaginary) {
		double[] log = new double[real.length];
		for (int i = 0; i < real.length; i++) {
			log[i] = real[i] == 0 && imaginary[i] == 0 ? -100 : logMagnitude(real[i], imaginary[i]);
		}
		return new double[][] {log, new double[real.length]};
	}

	static double logMagnitude(double x, double y) {
		double squared = x * x + y * y;
		if (squared >= Double.MIN_NORMAL && Double.isFinite(squared)) return .5 * Math.log(squared);
		double scale = Math.max(Math.abs(x), Math.abs(y));
		if (scale == 0 || Double.isInfinite(scale)) return Math.log(scale);
		double ratio = Math.min(Math.abs(x), Math.abs(y)) / scale;
		return Math.log(scale) + .5 * Math.log1p(ratio * ratio);
	}

	/**
	 * Invert
	 */
	public static double[][] invert(double[] real, double[] imaginary) {
		double[] outR = new double[real.length];
		double[] outI = new double[real.length];
		for (int i = 0; i < real.length; i++) {
			double x = real[i], y = imaginary[i];
			if (x == 0 && y == 0) continue; // SignalShow keeps zero samples masked.
			double squared = x * x + y * y;
			if (squared >= Double.MIN_NORMAL && Double.isFinite(squared)) {
				outR[i] = x / squared;
				outI[i] = -y / squared;
			} else {
				scaledQuotient(1, 0, x, y, outR, outI, i);
			}
		}
		return new double[][] {outR, outI};
	}

	public static double min(double[] array) {
		if (array.length == 0) return Double.NaN;
		double min = array[0];
		for (int i = 1; i < array.length; i++) min = Math.min(min, array[i]);
		return min;
	}

	public static double max(double[] array) {
		if (array.length == 0) return Double.NaN;
		double max = array[0];
		for (int i = 1; i < array.length; i++) max = Math.max(max, array[i]);
		return max;
	}

	public static double[] sample(double[] input, boolean zeroCentered, int width) {

		int dimension = input.length;
		int firstIndex = zeroCentered ? -dimension / 2 : 0;
		double[] comb = new double[dimension];

		for (int i = 0; i < dimension; i++) { // i in array coordinates
			double x = i + firstIndex;
			comb[i] = (x / width == (int) (x / width)) ? input[i] : 0;
		}

		return comb;

	}

	public static double[] negate(double[] array) {

		double[] negated = new double[array.length];

		for (int i = 0; i < array.length; i++) {

			negated[i] = -array[i];
		}

		return negated;
	}

	// complex multiplication of 2 arrays. will only multiply to first input.length
	public static double[][] multiply(double[] real1, double[] imag1, double[] real2, double[] imag2) {

		int dimension = real1.length;
		double[] productR = new double[dimension];
		double[] productI = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			productR[i] = real1[i] * real2[i] - imag1[i] * imag2[i];
			productI[i] = real1[i] * imag2[i] + real2[i] * imag1[i];
		}

		double[][] output = { productR, productI };
		return output;

	}

	public static double[] modulate(double[] array1, double[] array2) {

		int dimension = array1.length;
		double[] product = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			product[i] = array1[i] * array2[i];

		}

		return product;

	}

	public static double[] subtract(double[] array1, double[] array2) {

		int dimension = array1.length;
		double[] difference = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			difference[i] = array1[i] - array2[i];

		}

		return difference;

	}

	public static double[] add(double[] array1, double[] array2) {

		int dimension = array1.length;
		double[] sum = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			sum[i] = array1[i] + array2[i];

		}

		return sum;

	}

	public static double[] subtract(double[] array1, double value) {

		int dimension = array1.length;
		double[] difference = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			difference[i] = array1[i] - value;

		}

		return difference;

	}

	public static double[] scale(double[] array1, double value) {

		int dimension = array1.length;
		double[] product = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			product[i] = array1[i] * value;

		}

		return product;

	}

	public static double[][] divide(double[] real1, double[] imag1, double[] real2, double[] imag2) {
		return divide(real1, imag1, real2, imag2, real1.length, false);
	}

	private static final double DIVISION_FLOOR = 1e-10;

	static double[][] divide(double[] real1, double[] imag1, double[] real2, double[] imag2,
			int width, boolean regularized) {
		double[] real = new double[real1.length];
		double[] imag = new double[real1.length];
		for (int i = 0; i < real1.length; i++) {
			double a = real1[i], b = imag1[i], c = real2[i], d = imag2[i];
			if (c == 0 && d == 0) {
				// Only a shared zero can suggest a removable singularity. Never
				// treat the start of the next image row as a right neighbor.
				if (regularized || a != 0 || b != 0) continue;
				int x = i % width;
				int step = 1;
				if (x == 0 || x == width - 1 || flat(real2, imag2, i, 1)) {
					if (i < width || i >= real1.length - width || flat(real2, imag2, i, width)) continue;
					step = width;
				}
				int lo = i - step, hi = i + step;
				a = real1[hi] - real1[lo];
				b = imag1[hi] - imag1[lo];
				c = real2[hi] - real2[lo];
				d = imag2[hi] - imag2[lo];
				if (Double.isInfinite(a) || Double.isInfinite(b) || Double.isInfinite(c) || Double.isInfinite(d)) {
					a = real1[hi] * .5 - real1[lo] * .5;
					b = imag1[hi] * .5 - imag1[lo] * .5;
					c = real2[hi] * .5 - real2[lo] * .5;
					d = imag2[hi] * .5 - imag2[lo] * .5;
				}
			}
			double squared = c * c + d * d;
			if (regularized && squared < DIVISION_FLOOR) {
				// A * conjugate(B) / max(|B|², floor). Scaling first preserves
				// products smaller than a double whose quotient is representable.
				real[i] = scaledComponent(a, c, b, d, DIVISION_FLOOR, 0);
				imag[i] = scaledComponent(b, c, -a, d, DIVISION_FLOOR, 0);
				continue;
			}
			double r = a * c + b * d;
			double j = b * c - a * d;
			if (squared >= Double.MIN_NORMAL && Double.isFinite(squared)
					&& Double.isFinite(r) && Double.isFinite(j)
					&& (squared >= 1 || (Math.abs(r) >= Double.MIN_NORMAL && Math.abs(j) >= Double.MIN_NORMAL))) {
				real[i] = r / squared;
				imag[i] = j / squared;
			} else {
				scaledQuotient(a, b, c, d, real, imag, i);
			}
		}
		return new double[][] {real, imag};
	}

	private static boolean flat(double[] real, double[] imag, int i, int step) {
		return real[i + step] == real[i - step] && imag[i + step] == imag[i - step];
	}

	/** Use powers of two to scale products that could overflow or underflow. */
	private static void scaledQuotient(double a, double b, double c, double d,
			double[] real, double[] imag, int i) {
		if (d == 0) {
			real[i] = a / c;
			imag[i] = b / c;
			return;
		}
		if (c == 0) {
			real[i] = b / d;
			imag[i] = -a / d;
			return;
		}
		int exponent = Math.getExponent(Math.max(Math.abs(c), Math.abs(d)));
		double x = Math.scalb(c, -exponent), y = Math.scalb(d, -exponent);
		double squared = x * x + y * y;
		real[i] = scaledComponent(a, c, b, d, squared, 2 * exponent);
		imag[i] = scaledComponent(b, c, -a, d, squared, 2 * exponent);
	}

	/**
	 * Divide a sum of two products by a scaled squared modulus. Each component
	 * needs its own exponent when the real and imaginary magnitudes differ greatly.
	 */
	private static double scaledComponent(double a, double b, double c, double d,
			double squared, int squaredExponent) {
		if (b == 0) a = 0;
		if (d == 0) c = 0;
		if (a == 0 && c == 0) return 0;
		int ea = Math.getExponent(a), ec = Math.getExponent(c);
		int exponent = Math.max(a == 0 ? Integer.MIN_VALUE : ea + Math.getExponent(b),
				c == 0 ? Integer.MIN_VALUE : ec + Math.getExponent(d));
		double first = a == 0 ? 0 : Math.scalb(a, -ea) * Math.scalb(b, ea - exponent);
		double second = c == 0 ? 0 : Math.scalb(c, -ec) * Math.scalb(d, ec - exponent);
		return Math.scalb((first + second) / squared, exponent - squaredExponent);
	}

	public static double magnitude(double real, double imaginary) {
		double squared = real * real + imaginary * imaginary;
		if (squared >= Double.MIN_NORMAL && Double.isFinite(squared)) return Math.sqrt(squared);
		return Math.hypot(real, imaginary);
	}

	// Display phase and Complement Filter have historically ignored
	// components below this absolute threshold. Complex powers use their
	// separate principal argument and keep small nonzero components.
	static double phaseComponent(double value) {
		return Math.abs(value) >= 1E-10 ? value : 0;
	}

	public static double phase(double real, double imag) {
		double dreal = phaseComponent(real);
		double dimag = phaseComponent(imag);
		double dphase = 0;

		if (dreal != 0)
			dphase = Math.atan(dimag / dreal);

		if ((dreal < 0) && (dimag == 0))
			dphase = -Math.PI;

		if ((dreal < 0) && (dimag < 0))
			dphase = dphase - Math.PI;

		if ((dreal < 0) && (dimag > 0))
			dphase = dphase + Math.PI;

		if ((dreal == 0) && (dimag > 0))
			dphase = Math.PI / 2.0;

		if ((dreal >= 0) && (dimag == 0))
			dphase = 0;

		if ((dreal == 0) && (dimag < 0))
			dphase = -Math.PI / 2.0;

		return dphase;
	}

	public static double[] phase(double[] real, double[] imag) {
		double[] phase = new double[real.length];
		for (int i = 0; i < phase.length; i++) phase[i] = phase(real[i], imag[i]);
		return phase;
	}

	public static double[] magnitude(double[] real, double[] imaginary) {

		int dimension = real.length;
		double magnitude[] = new double[dimension];

		for (int i = 0; i < dimension; i++) {
			magnitude[i] = magnitude(real[i], imaginary[i]);
		}

		return magnitude;

	}

	public static double[] squaredMagnitude(double[] real, double[] imaginary) {

		int dimension = real.length;
		double magnitude[] = new double[dimension];

		for (int i = 0; i < dimension; i++) {
			magnitude[i] = imaginary[i] * imaginary[i] + real[i] * real[i];
		}

		return magnitude;

	}

	// Reflect i about the physical origin modulo n. For an odd centered
	// axis, twice the origin is n-1. Otherwise it is zero modulo n.
	private static int reflectedIndex(int i, int n, boolean centered) {
		if (centered && (n & 1) != 0) return n - 1 - i;
		return i == 0 ? 0 : n - i;
	}

	public static double[] reverse(double[] array) {
		return reverse(array, false);
	}

	public static double[] reverse(double[] array, boolean centered) {
		double[] result = new double[array.length];
		for (int i = 0; i < array.length; i++) {
			result[i] = array[reflectedIndex(i, array.length, centered)];
		}
		return result;
	}

	public static double[] reverse2D(double[] input, int width, int height, boolean horizontal) {
		return reverse2D(input, width, height, horizontal, false);
	}

	public static double[] reverse2D(double[] input, int width, int height, boolean horizontal, boolean centered) {
		double[] result = new double[input.length];
		for (int row = 0; row < height; row++) {
			int offset = row * width;
			if (horizontal) {
				for (int x = 0; x < width; x++) {
					result[offset + x] = input[offset + reflectedIndex(x, width, centered)];
				}
			} else {
				// Physical y increases from the bottom, while storage starts at the top.
				int source = height - 1 - reflectedIndex(height - 1 - row, height, centered);
				System.arraycopy(input, source * width, result, offset, width);
			}
		}
		return result;
	}

	/**
	 * Principal root with argument in (-pi, pi]. Use the larger root component
	 * first, then 2uv = y, so tiny offsets from the real axis survive rounding.
	 */
	public static double[][] principalSquareRoot(double[] real, double[] imaginary) {
		double[] u = new double[real.length];
		double[] v = new double[real.length];
		for (int i = 0; i < real.length; i++) {
			double x = real[i], y = imaginary[i];
			if (y == 0) {
				// Both signs of zero on the negative real axis select +i sqrt(|x|).
				if (x < 0) v[i] = Math.sqrt(-x);
				else if (x != 0) u[i] = Math.sqrt(x);
			} else if (Double.isInfinite(y)) {
				u[i] = Double.POSITIVE_INFINITY;
				v[i] = y;
			} else if (Double.isInfinite(x) && Double.isFinite(y)) {
				if (x > 0) u[i] = x;
				else v[i] = Math.copySign(Double.POSITIVE_INFINITY, y);
			} else if (x == 0) {
				double abs = Math.abs(y);
				u[i] = abs < 2 * Double.MIN_NORMAL ? Math.sqrt(abs) / Math.sqrt(2) : Math.sqrt(abs / 2);
				v[i] = Math.copySign(u[i], y);
			} else {
				// Normalize before forming |z| + |x| to avoid overflow and underflow.
				double scale = Math.max(Math.abs(x), Math.abs(y));
				double ratio = Math.min(Math.abs(x), Math.abs(y)) / scale;
				double radius = Math.sqrt(1 + ratio * ratio);
				double major = Math.sqrt(scale) * Math.sqrt((radius + Math.abs(x) / scale) / 2);
				double minor = Math.abs(y) / (2 * major);
				u[i] = x > 0 ? major : minor;
				v[i] = Math.copySign(x > 0 ? minor : major, y);
			}
		}
		return new double[][] {u, v};
	}

	/** Principal z^(a+ib). Retain SignalShow's zero-mask and reciprocal conventions. */
	public static double[][] complexPower(double[] real, double[] imag, double a, double b) {
		if (b == 0) {
			if (a == .5) return principalSquareRoot(real, imag);
			if (a == 1) return new double[][] {real, imag};
			if (a == -1) return invert(real, imag);
		}

		double[] outReal = new double[real.length];
		double[] outImag = new double[real.length];
		for (int i = 0; i < real.length; i++) {
			double x = real[i], y = imag[i];
			if (x == 0 && y == 0) continue;

			if (b == 0 && a == 2) {
				// Cartesian squaring keeps exact axes, including (-i)^2 = -1.
				outReal[i] = Math.abs(x) == Math.abs(y) ? 0 : (x - y) * (x + y);
				outImag[i] = Math.abs(x) < Math.abs(y) ? (2 * x) * y : x * (2 * y);
				continue;
			}
			if (b == 0 && (x == 0 || y == 0 || Math.abs(x) == Math.abs(y))
					&& exactRayPower(x, y, a, outReal, outImag, i)) continue;

			// Display phase suppresses tiny components. A power must keep their sign
			// on either side of the branch cut and use +pi on the cut itself.
			double angle = x < 0 && y == 0 ? Math.PI : Math.atan2(y, x);
			double logRadius = logMagnitude(x, y);
			double magnitude = Math.exp(a * logRadius - b * angle);
			double phase = a * angle + b * logRadius;
			outReal[i] = magnitude * Math.cos(phase);
			outImag[i] = magnitude * Math.sin(phase);
		}
		return new double[][] {outReal, outImag};
	}

	/**
	 * Keep exact axes and diagonals for real powers of samples on those rays.
	 * A tiny residual could reverse a subsequent root on the negative real axis.
	 */
	private static boolean exactRayPower(double x, double y, double power,
			double[] outReal, double[] outImag, int i) {
		// Measure the result in eighth turns (pi/4), reducing the exponent first.
		double turns;
		if (y == 0) turns = x < 0 ? 4 * (power % 2) : 0;
		else if (x == 0) turns = Math.copySign(2, y) * (power % 4);
		else turns = Math.copySign(x < 0 ? 3 : 1, y) * (power % 8);
		if (turns != Math.rint(turns)) return false;

		double magnitude;
		if (x == 0 || y == 0) {
			magnitude = Math.pow(Math.abs(y == 0 ? x : y), power);
		} else {
			double squared = (2 * x) * x;
			magnitude = Double.isFinite(squared) && squared >= Double.MIN_NORMAL
					? Math.pow(squared, power / 2) : Math.exp(power * (Math.log(Math.abs(x)) + .5 * Math.log(2)));
		}

		int octant = ((int) turns) & 7;
		switch (octant) {
			case 0 -> outReal[i] = magnitude;
			case 2 -> outImag[i] = magnitude;
			case 4 -> outReal[i] = -magnitude;
			case 6 -> outImag[i] = -magnitude;
			default -> {
				double component = magnitude / Math.sqrt(2);
				outReal[i] = octant == 3 || octant == 5 ? -component : component;
				outImag[i] = octant > 4 ? -component : component;
			}
		}
		return true;
	}

	/** Complex exponential. The trigonometric library reduces the full angle. */
	public static double[][] exponent(double[] real, double[] imaginary) {
		double[] r = real.clone(), j = imaginary.clone();
		exponentInPlace(r, j, 0);
		return new double[][] {r, j};
	}

	static void exponentInPlace(double[] real, double[] imaginary, double logScale) {
		for (int i = 0; i < real.length; i++) {
			double x = real[i] - logScale, y = imaginary[i];
			double cos = Math.cos(y), sin = Math.sin(y);
			if (x > 709) {
				// The radius can overflow even when a component still fits.
				double reduced = Math.exp(x - 700);
				real[i] = cos == 0 ? 0 : reduced * cos * Math.exp(700);
				imaginary[i] = sin == 0 ? 0 : reduced * sin * Math.exp(700);
			} else {
				double radius = Math.exp(x);
				real[i] = radius * cos;
				imaginary[i] = radius * sin;
			}
		}
	}

	public static double[] log10(double[] array) {

		double[] output = new double[array.length];

		for (int i = 0; i < array.length; ++i) {

			output[i] = (array[i] == 0) ? -100 : Math.log10(array[i]);
		}

		return output;
	}

	public static double[] square(double[] array) {

		double[] output = new double[array.length];

		for (int i = 0; i < array.length; ++i) {

			output[i] = array[i] * array[i];
		}

		return output;

	}

	public static double[] logSquare(double[] array, boolean log, boolean square) {

		double[] output = square ? square(array) : array;
		return (log ? log10(output) : output);
	}

	/**
	 * Subtract a nearby origin before averaging clustered samples. The difference
	 * of two same-sign doubles within a factor of two is exact, so this also
	 * preserves variation smaller than the spacing around the original mean.
	 */
	public static double[] subtractMean(double[] array) {
		double[] result = new double[array.length];
		if (array.length == 0) return result;
		double anchor = array[0], magnitude = Math.abs(anchor);
		boolean tiny = magnitude < Double.MIN_NORMAL;
		double lower = tiny ? -Double.MIN_NORMAL : Math.min(anchor / 2, anchor * 2);
		double upper = tiny ? Double.MIN_NORMAL : Math.max(anchor / 2, anchor * 2);
		// Lift subnormal steps before averaging and downscale very large offsets.
		double scale = magnitude < Double.MIN_NORMAL * 0x1p53 ? Double.MIN_NORMAL
				: magnitude > Double.MAX_VALUE / array.length ? 0x1p1023 : 1;
		for (int i = 0; i < array.length; i++) {
			double value = array[i];
			if (!(value >= lower && value <= upper && Double.isFinite(value))) {
				double mean = mean(array);
				for (int j = 0; j < array.length; j++) result[j] = array[j] - mean;
				return result;
			}
			result[i] = (value - anchor) / scale;
		}
		double offset = mean(result);
		for (int i = 0; i < result.length; i++) result[i] = (result[i] - offset) * scale;
		return result;
	}

	public static double mean(double[] array) {
		if (array.length == 0) return Double.NaN;
		int i = 1;
		while (i < array.length && array[i] == array[0]) i++;
		if (i == array.length) return array[0];

		double total = CalculusOperations.area(array);
		if (Double.isFinite(total)) {
			double quotient = total / array.length;
			if ((array.length & (array.length - 1)) == 0 || total == 0) return quotient;
			// At other lengths a second rounding can move the mean across a
			// sample, e.g. the middle value of [0.1, 0.2, 0.3]. Recover the
			// missing part of the total before correcting the quotient.
			double[] residuals = Arrays.copyOf(array, array.length + 1);
			residuals[array.length] = -total;
			double low = CalculusOperations.area(residuals);
			double remainder = Math.fma(-quotient, array.length, total);
			return quotient + (remainder + low) / array.length;
		}
		// A finite average may still have a sum outside the double range.
		double[] scaled = new double[array.length];
		for (i = 0; i < array.length; i++) {
			if (!Double.isFinite(array[i])) return total;
			scaled[i] = array[i] * 0x1p-1023;
		}
		return (CalculusOperations.area(scaled) / array.length) * 0x1p1023;
	}

	public static double median(double[] array) {

		int dimension = array.length;
		int NOver2 = (int) (dimension / 2);
		double[] clone = ArrayUtilities.clone(array);
		Arrays.sort(clone);
		return clone[NOver2];

	} // median

	public static double variance(double[] array) {

		double mean = mean(array);
		double variance = 0;
		int dimension = array.length;

		for (int i = 0; i < dimension; i++) {

			double difference = array[i] - mean;
			variance += (difference * difference);
		}

		return (variance / (double) (dimension - 1));

	} // variance

	public static double stdev(double[] array) {

		return Math.sqrt(variance(array));
	}

	public static double[] abs(double[] array) {

		int dimension = array.length;
		double[] absVal = new double[dimension];
		for (int i = 0; i < dimension; i++) {

			absVal[i] = Math.abs(array[i]);
		}

		return absVal;

	}// abs

	public static double[] sqrt(double[] array) {

		int dimension = array.length;
		double[] sqrt = new double[dimension];
		for (int i = 0; i < dimension; i++) {

			sqrt[i] = StrictMath.sqrt(array[i]);
		}

		return sqrt;

	}// abs

	/**
	 * Threshold
	 */
	public static double[] threshold(double[] input, double threshold,
			double outputHigh, double outputLow) {

		int dimension = input.length;
		double[] output = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			output[i] = input[i] >= threshold ? outputHigh : outputLow;

		}

		return output;

	}

	public static double[] real(double[] magnitude, double[] phase) {

		int dimension = magnitude.length;
		double[] real = new double[dimension];

		for (int i = 0; i < dimension; ++i) {

			real[i] = magnitude[i] * Math.cos(phase[i]);

		}

		return real;
	}

	public static double[] imaginary(double[] magnitude, double[] phase) {

		int dimension = magnitude.length;
		double[] imag = new double[dimension];

		for (int i = 0; i < dimension; ++i) {

			imag[i] = magnitude[i] * Math.sin(phase[i]);

		}

		return imag;
	}

	/**
	 * Threshold
	 */
	public static double[] clip(double[] input, double outputHigh, double outputLow) {

		int dimension = input.length;
		double[] output = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			if (input[i] > outputHigh) {

				output[i] = outputHigh;

			} else if (input[i] < outputLow) {

				output[i] = outputLow;

			} else {

				output[i] = input[i];
			}

		}

		return output;

	}

}
