package signals.operation;

public class CalculusOperations {

	/** The last inclusive sum, without building an array at every demo frame. */
	public static double area(double[] input) {
		return prefix(input, null, 0, 1, input.length);
	}

	/** Backward difference at unit spacing, with a zero at the first sample. */
	public static double[] derivative(double[] input) {
		return derivative2D(input, input.length, 1, true);
	}

	public static double[] integral(double[] input) {
		return integral2D(input, input.length, 1, true);
	}

	public static double[] derivative2D(double[] input, int width, int height, boolean x) {
		double[] result = new double[width * height];
		if (x) {
			for (int row = 0; row < height; row++) {
				int start = row * width;
				for (int k = start + 1; k < start + width; k++) result[k] = input[k] - input[k - 1];
			}
		} else {
			// The next lower sample occupies the row below in top-first storage.
			for (int k = 0; k < result.length - width; k++) result[k] = input[k] - input[k + width];
		}
		return result;
	}

	/** Prefixes run from the left or from the bottom, regardless of axis labels. */
	public static double[] integral2D(double[] input, int width, int height, boolean x) {
		double[] result = new double[width * height];
		if (x) {
			for (int row = 0; row < height; row++) prefix(input, result, row * width, 1, width);
		} else {
			for (int col = 0; col < width; col++) prefix(input, result, result.length - width + col, -width, height);
		}
		return result;
	}

	// TwoSum recovers the rounding error of a finite addition.
	private static double residual(double a, double b, double sum) {
		double part = sum - a;
		return (a - (sum - part)) + (b - part);
	}

	// Retain the low part of each sum. If bits lost from that correction
	// could change the rounded answer, finish the line at full precision.
	private static double prefix(double[] input, double[] output, int start, int step, int count) {
		if (count == 0) return 0;
		double sum = input[start], total = sum;
		if (output != null) output[start] = sum;
		if (!Double.isFinite(sum)) {
			return nonfiniteTail(input, output, start, step, count);
		}
		double correction = 0, tail = 0, bound = 0;
		for (int n = 1, pos = start + step; n < count; n++, pos += step) {
			double value = input[pos];
			double next = sum + value;
			if (!Double.isFinite(next)) {
				if (!Double.isFinite(value)) return nonfiniteTail(input, output, pos, step, count - n);
				return widePrefix(input, output, start, step, count, n);
			}
			double error = residual(sum, value, next);
			if (error != 0) {
				if (!Double.isFinite(error)) {
					return widePrefix(input, output, start, step, count, n);
				}
				double adjusted = correction + error;
				double low = residual(correction, error, adjusted);
				correction = adjusted;
				if (low != 0) {
					double combined = tail + low;
					double omitted = residual(tail, low, combined);
					if (omitted != 0) bound = Math.nextUp(bound + Math.abs(omitted));
					tail = combined;
				}
			}
			sum = next;
			if (output == null && n < count - 1) continue;
			total = correction == 0 ? sum : sum + correction;
			if (tail != 0 || bound != 0) {
				double low = residual(sum, correction, total);
				double extra = low + tail;
				double omitted = residual(low, tail, extra);
				double rounded = total + extra;
				if (omitted != 0 || bound != 0) {
					// The nearest midpoint can be closer just below a power of two.
					double margin = Math.ulp(Math.nextDown(Math.abs(rounded))) * .5;
					double limit = Math.nextUp(Math.abs(residual(total, extra, rounded)) + Math.abs(omitted));
					if (!Double.isFinite(rounded) || limit + bound >= margin) {
						return widePrefix(input, output, start, step, count, n);
					}
				}
				total = rounded;
			}
			if (output != null) output[pos] = total;
		}
		return total;
	}

	// After the first nonfinite input, normal floating point addition
	// determines the remainder of the line.
	private static double nonfiniteTail(double[] input, double[] output, int pos, int step, int count) {
		double total = input[pos];
		if (output != null) output[pos] = total;
		for (int left = count - 1; left > 0; left--) {
			pos += step;
			total += input[pos];
			if (output != null) output[pos] = total;
		}
		return total;
	}

	// Reconstruct exact binary input values only on ambiguous lines, including
	// prefixes that overflow and later return to range. Leave earlier outputs
	// in place so their signed zeros remain intact.
	private static double widePrefix(double[] input, double[] output, int start, int step, int count, int from) {
		var sum = java.math.BigDecimal.ZERO;
		for (int pos = start, n = 0; n < count; n++, pos += step) {
			double value = input[pos];
			if (!Double.isFinite(value)) {
				return nonfiniteTail(input, output, pos, step, count - n);
			}
			if (value != 0) sum = sum.add(new java.math.BigDecimal(value));
			if (output != null && n >= from) output[pos] = sum.doubleValue();
		}
		return sum.doubleValue();
	}
}
