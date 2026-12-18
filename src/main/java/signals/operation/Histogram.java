package signals.operation;

public class Histogram {

	/** Statistics of the whole displayed channel, with the same divisor as Chirplet. */
	public record Statistics(double mean, double deviation) {}

	public static Statistics statistics(double[] values) {
		double mean = ArrayMath.mean(values);
		if (!Double.isFinite(mean)) return new Statistics(mean, Double.NaN);
		double scale = 0;
		for (double value : values) scale = Math.max(scale, Math.abs(value - mean));
		if (scale == 0) return new Statistics(mean, 0);

		// Scale before squaring. Halve both operands when their difference
		// would overflow even though the standard deviation fits.
		double factor = 1;
		if (!Double.isFinite(scale)) {
			factor = .5;
			scale = Double.MAX_VALUE;
		}
		double center = mean * factor;
		double sum = 0, squares = 0, error = 0;
		for (double value : values) {
			double delta = (value * factor - center) / scale;
			sum += delta;
			double term = delta * delta - error;
			double next = squares + term;
			error = (next - squares) - term;
			squares = next;
		}
		// The mean of adjacent doubles may be halfway between them. Remove
		// that residual offset in scaled units before taking the square root.
		double residual = sum / values.length;
		double variance = Math.fma(-residual, residual, squares / values.length);
		double deviation = Math.sqrt(Math.max(0, variance)) * scale / factor;
		return new Statistics(mean, deviation);
	}

	/** Equal-width bins. A displayed boundary belongs to the bin on its right.
	 * The last bin also includes the upper limit. */
	public static final class Axis {
		private final double[] edges;
		private final double minimum, maximum, factor, start, span;

		public Axis(int count, double low, double high) {
			minimum = low;
			maximum = high;
			// The interval may overflow even when both bounds are finite.
			factor = Double.isInfinite(high - low) ? .5 : 1;
			start = low * factor;
			span = high * factor - start;
			edges = new double[count];
			// Delay division until after multiplication. Rounding 12/30
			// first would put the zero edge on [-2, 3] just above zero.
			boolean wide = span > Double.MAX_VALUE / count;
			for (int i = 0; i < count; ++i) {
				if (wide) edges[i] = Math.fma(i / (double)count, span, start) / factor;
				else if (low < 0 && high > 0) edges[i] = ((count - i) * low + i * high) / count;
				else edges[i] = low + i * span / count;
			}
		}

		public double[] lowerEdges() { return edges.clone(); }

		public int index(double value) {
			if (value <= minimum) return 0;
			if (value >= maximum) return edges.length - 1;
			int bin = Math.min(edges.length - 1, (int)((value * factor - start) / span * edges.length));
			// A nearby value can round to an exact boundary in bin units.
			// Compare to the same limits shown in the readout.
			if (bin > 0 && value < edges[bin]) return bin - 1;
			if (bin + 1 < edges.length && value >= edges[bin + 1]) return bin + 1;
			return bin;
		}

		public double center(int bin) {
			double high = bin + 1 == edges.length ? maximum : edges[bin + 1];
			double low = edges[bin], width = high - low;
			return Double.isFinite(width) ? low + width * .5 : low * .5 + high * .5;
		}

		public double[] counts(double[] samples) {
			double[] counts = new double[edges.length];
			for (double sample : samples) counts[index(sample)]++;
			return counts;
		}
	}

	public static int[] binTag(double[] input, int numBins, double minBinVal, double maxBinVal) {
		var axis = new Axis(numBins, minBinVal, maxBinVal);
		int[] tags = new int[input.length];
		for (int i = 0; i < tags.length; i++) tags[i] = axis.index(input[i]);
		return tags;
	}

	/**
	 * Calculate Cumulative Histogram
	 *
	 * @param input     - data to take the histogram of
	 * @param numBings  - the number of bins to use in the histogram
	 * @param minBinVal - the value of the first bin. A typical value is the minimum
	 *                  data value or 0.
	 * @param maxBinVal - the value to use for the last bin. A typical value is the
	 *                  maximum data value or 255.
	 *                  precondition - maxBinVal > minBinVal
	 */
	public static double[] cumulativeHistogram(double[] input, int numBins, double minBinVal, double maxBinVal) {

		double[] histogram = histogram(input, numBins, minBinVal, maxBinVal);
		double[] chist = new double[numBins];
		chist[0] = histogram[0];

		for (int i = 1; i < numBins; i++) {

			chist[i] = chist[i - 1] + histogram[i];
		}

		return chist;

	}

	public static double[] binIndices(int numBins, double minBinVal, double maxBinVal) {
		return new Axis(numBins, minBinVal, maxBinVal).edges;
	}

	public static double[] integerBinIndices(int minBinVal, int maxBinVal) {

		int numBins = maxBinVal - minBinVal + 1;
		double[] indices = new double[numBins];
		for (int i = 0; i < numBins; ++i) {
			indices[i] = minBinVal + i;
		}
		return indices;
	}

	/**
	 * Calculate Histogram
	 *
	 * @param input     - data to take the histogram of
	 * @param numBins   - the number of bins to use in the histogram
	 * @param minBinVal - the minimum value of the first bin. A typical value is the
	 *                  minimum data value or 0.
	 * @param maxBinVal - the maximum value to use for the last bin. A typical value
	 *                  is the maximum data value or 255.
	 *                  precondition - maxBinVal > minBinVal
	 */
	public static double[] histogram(double[] input, int numBins, double minBinVal, double maxBinVal) {
		return new Axis(numBins, minBinVal, maxBinVal).counts(input);
	}

	/**
	 * Calculates the histogram for distributions that are only defined at integers
	 */
	public static double[] integerHistogram(double[] input, int minBinVal, int maxBinVal) {

		int numBins = maxBinVal - minBinVal + 1;

		double[] histogram = new double[numBins];

		int dimension = input.length;

		for (int i = 0; i < dimension; i++) {

			int bin = (int) input[i] - minBinVal;
			histogram[bin] += 1;

		}

		return histogram;

	}

	/**
	 * Calculate PDF
	 * Calculates the histogram, then divides each element by the total number of
	 * pixels
	 *
	 * @param input     - data to take the histogram of
	 * @param numBings  - the number of bins to use in the histogram
	 * @param minBinVal - the value of the first bin. A typical value is the minimum
	 *                  data value or 0.
	 * @param maxBinVal - the value to use for the last bin. A typical value is the
	 *                  maximum data value or 255.
	 *                  precondition - maxBinVal > minBinVal
	 */
	public static double[] PDF(double[] input, int numBins, double minBinVal, double maxBinVal) {

		double[] histogram = histogram(input, numBins, minBinVal, maxBinVal);
		double[] pdf = new double[numBins];
		double dimension = (double) (input.length);

		for (int i = 0; i < numBins; i++) {

			pdf[i] = histogram[i] / dimension;
		}

		return pdf;

	}

	/**
	 * Calculate CDF
	 *
	 * @param input     - data to take the histogram of
	 * @param numBings  - the number of bins to use in the histogram
	 * @param minBinVal - the value of the first bin. A typical value is the minimum
	 *                  data value or 0.
	 * @param maxBinVal - the value to use for the last bin. A typical value is the
	 *                  maximum data value or 255.
	 *                  precondition - maxBinVal > minBinVal
	 */
	public static double[] CDF(double[] input, int numBins, double minBinVal, double maxBinVal) {

		double[] histogram = histogram(input, numBins, minBinVal, maxBinVal);
		double[] cdf = new double[numBins];
		double dimension = (double) (input.length);
		cdf[0] = (double) histogram[0] / dimension;

		for (int i = 1; i < numBins; i++) {

			cdf[i] = cdf[i - 1] + histogram[i] / dimension;
		}

		return cdf;

	}

	public static double[] equalizeHistogram(double[] input, int numBins, double minBinVal, double maxBinVal) {

		// first, combine calchisto and binTag in order to:
		// 1. figure out which bin each data item belongs in and
		// 2. create the histogram, which will be used to create the lookup table

		int dimension = input.length;

		int[] binTag = new int[dimension]; // for each item in array, stores which bin it belongs in
		int[] histogram = new int[numBins];

		double range = maxBinVal - minBinVal;

		for (int i = 0; i < dimension; i++) {

			// subtracting the minimum brings the values between 0 and range
			// dividing by range brings the values between 0 and 1
			// multiplying by numbins brings the values between 0 and numbins
			// then round to convert to an integer
			int bin = (int) Math.round(numBins * (input[i] - minBinVal) / range);

			if (bin < 0)
				bin = 0;
			else if (bin > numBins - 1)
				bin = numBins - 1;

			histogram[bin]++;
			binTag[i] = bin;

		}

		// next, create the lookup table by finding the cdf, then for each cdf entry,
		// multiplying by range and adding in the minimum.

		double[] lut = new double[numBins];
		double rangeOverDimension = range / (double) (dimension);

		lut[0] = rangeOverDimension * (double) histogram[0] + minBinVal; // only add in minBinVal once

		for (int i = 1; i < numBins; i++) {

			lut[i] = lut[i - 1] + rangeOverDimension * (double) histogram[i];
		}

		// finally, apply the lookup table

		double[] applied = new double[dimension];

		for (int i = 0; i < dimension; i++) {

			applied[i] = lut[binTag[i]];
		}

		return applied;

	}

}
