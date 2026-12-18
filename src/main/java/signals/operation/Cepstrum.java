package signals.operation;

import static signals.operation.Transforms.*;
import signals.operation.CepstrumOp.Mode;

/** FFT, complex log or exponential, normalized inverse FFT. No input mutations. */
final class Cepstrum {
	private static final double LOG_FLOOR = Math.log(1e-10);
	private static final double LOG_TWO = Math.log(2);
	private static final double TAU = 2 * Math.PI;

	private Cepstrum() {}

	static double[][] compute(double[] real, double[] imaginary, boolean centered,
			int width, int height, boolean inverse, Mode mode) {
		int shift = 0;
		if (!inverse) {
			// Leave headroom for the FFT of large signals and preserve weak
			// signals through the internal divisions of an arbitrary-size FFT.
			double peak = 0;
			for (int i = 0; i < real.length; i++) {
				double x = Math.abs(real[i]), y = Math.abs(imaginary[i]);
				if (x > peak) peak = x;
				if (y > peak) peak = y;
			}
			if (peak > 0 && Double.isFinite(peak) && Math.abs(Math.getExponent(peak)) > 800) {
				shift = Math.getExponent(peak);
				real = scaled(real, -shift);
				imaginary = scaled(imaginary, -shift);
			}
		}
		double[][] spectrum = computeFFT2D(real, imaginary, centered, false, width, height, NORMALIZE_NONE);
		double[] r = spectrum[0], j = spectrum[1];
		if (inverse) {
			// Normalize before the unscaled IFFT sums could overflow. Restore
			// the common power of two only after division by the sample count.
			double maxLog = Double.NEGATIVE_INFINITY;
			for (double x : r) if (x > maxLog) maxLog = x;
			if (Double.isFinite(maxLog) && Math.abs(maxLog) > 600) {
				shift = (int) Math.max(-1023, Math.min(1023, maxLog / LOG_TWO));
			}
			ArrayMath.exponentInPlace(r, j, shift * LOG_TWO);
		} else {
			double logScale = shift * LOG_TWO;
			for (int i = 0; i < r.length; i++) {
				double x = r[i], y = j[i];
				boolean zero = x == 0 && y == 0;
				double log = ArrayMath.logMagnitude(x, y) + logScale;
				r[i] = mode == Mode.LEGACY ? (zero ? -100 : log) : Math.max(LOG_FLOOR, log);
				j[i] = mode == Mode.COMPLEX && !zero ? Math.atan2(y, x) : 0;
			}
			if (mode == Mode.COMPLEX) unwrap(j, width, height, centered);
		}
		double[][] output = inverseInPlace(r, j, centered, width, height);
		if (inverse && shift != 0) {
			for (double[] channel : output) {
				for (int i = 0; i < channel.length; i++) channel[i] = Math.scalb(channel[i], shift);
			}
		}
		return output;
	}


	private static double[] scaled(double[] input, int shift) {
		double[] result = new double[input.length];
		for (int i = 0; i < input.length; i++) result[i] = Math.scalb(input[i], shift);
		return result;
	}

	private static double increment(double delta) {
		double wrapped = delta - TAU * Math.floor((delta + Math.PI) / TAU);
		return wrapped == -Math.PI && delta > 0 ? Math.PI : wrapped;
	}

	// Walk increasing DFT bins from DC, along X first and then physical Y
	// (upward in a raster). Image unwrapping can depend on this path.
	private static void unwrap(double[] phase, int w, int h, boolean centered) {
		int zeroX = centered ? w / 2 : 0;
		int zeroY = h - 1 - (centered ? h / 2 : 0);
		for (int row = 0; row < h; row++) unwrapLine(phase, row * w, zeroX, 1, w);
		for (int col = 0; col < w; col++) unwrapLine(phase, col, zeroY, -w, h);
		double dc = phase[zeroY * w + zeroX];
		double turnsX = winding(phase[zeroY * w + (zeroX + w - 1) % w] - dc);
		double turnsY = winding(phase[((zeroY + 1) % h) * w + zeroX] - dc);
		if (turnsX == 0 && turnsY == 0) return;
		for (int y = 0; y < h; y++) {
			int row = ((zeroY - y + h) % h) * w;
			for (int x = 0; x < w; x++) {
				phase[row + (zeroX + x) % w] -= TAU * (turnsX * x / w + turnsY * y / h);
			}
		}
	}

	private static void unwrapLine(double[] phase, int base, int zero, int step, int length) {
		int stride = Math.abs(step);
		double previous = phase[base + zero * stride], value = previous;
		for (int i = 1; i < length; i++) {
			int index = base + (zero + (step > 0 ? i : -i) + length) % length * stride;
			double next = phase[index];
			value += increment(next - previous);
			phase[index] = value;
			previous = next;
		}
	}

	private static double winding(double span) {
		return Math.rint((span + increment(-span)) / TAU);
	}
}
