package signals.operation;

public class Interpolator {

	/** Zoom in on the center of an array using linear interpolation. */
	public static double[] zoomCenter(double[] input, double zoomFactor) {
		double half = input.length / 2.0;
		double start = half * (1 - 1 / zoomFactor);
		double end = half * (1 + 1 / zoomFactor) - 1;
		return linearInterpolate(input, start, end, input.length);
	}

	/** Linear interpolation with zero extension. An exact knot must never
	 * inspect a missing neighbor. Opposite signs can overflow a subtraction. */
	public static double sample(double[] data, double position) {
		if (data.length == 0 || position <= -1 || position >= data.length) return 0;
		if (Double.isNaN(position)) return Double.NaN;
		int left = (int)Math.floor(position);
		double fraction = position - left;
		double a = left < 0 ? 0 : data[left];
		if (fraction == 0) return a;
		double b = left + 1 < data.length ? data[left + 1] : 0;
		return blend(a, b, fraction);
	}

	/** Linear blend between two samples. Exact endpoints keep their own value. */
	public static double blend(double a, double b, double fraction) {
		if (fraction == 0) return a;
		if (fraction == 1) return b;
		if (fraction == .5 && Double.isFinite(a + b)) return (a + b) / 2;
		if (!Double.isFinite(b - a)) return (1 - fraction) * a + fraction * b;
		return fraction <= .5 ? Math.fma(fraction, b - a, a) : Math.fma(1 - fraction, a - b, b);
	}

	public static double[] linearInterpolate(double[] input, double[] indices) {
		double[] output = new double[indices.length];
		for (int i = 0; i < output.length; i++) output[i] = sample(input, indices[i]);
		return output;
	}

	public static double[] linearInterpolate(double[] input, int samples) {
		if (input.length == samples) return input.clone();
		if (input.length == 0) return new double[samples];
		return linearInterpolate(input, 0, input.length - 1, samples);
	}

	/** Fit both endpoints. A single destination sample takes the first position. */
	public static double[] linearInterpolate(double[] input, double start, double end, int samples) {
		if (!(start >= 0 && end >= 0 && start <= input.length - 1 && end <= input.length - 1)) {
			throw new IndexOutOfBoundsException("The fitted interval must lie inside the input.");
		}
		double[] output = new double[samples];
		for (int i = 0; i < samples; i++) {
			double position = i == 0 ? start : i == samples - 1 ? end : start + i * (end - start) / (samples - 1);
			output[i] = sample(input, position);
		}
		return output;
	}
}
