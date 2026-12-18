package signals.operation;

import java.util.Arrays;

/** Shift a periodically repeated signal. Both origins use the same array permutation. */
final class FractionalDelay {
    static double[][] apply(double[] real, double[] imag, double delay) {
        int n = real.length;
        double wrapped = n < 2 ? 0 : delay % n;
        int whole = (int) Math.round(wrapped);
        double fraction = wrapped - whole;
        if (fraction == 0) {
            return new double[][] {ArrayUtilities.translate1D(real, whole), ArrayUtilities.translate1D(imag, whole)};
        }

        var transform = new FractionalDelay(n, fraction);
        double[] r = new double[n], i = new double[n];
        // The two real sequences are independent except for the single
        // unpaired frequency. Keep a weak channel out of the other's FFT.
        double crossR = transform.shift(real, r, whole);
        double crossI = transform.shift(imag, i, whole);
        if (crossR != 0 || crossI != 0) {
            for (int j = 0; j < n; j += 2) {
                r[j] -= crossI;
                r[j + 1] += crossI;
                i[j] += crossR;
                i[j + 1] -= crossR;
            }
        }
        return new double[][] {r, i};
    }

    private final FftPlan forward;
    private final double[] r, i, cos, sin;

    private FractionalDelay(int n, double fraction) {
        forward = new FftPlan(n, false, false);
        r = new double[n];
        i = new double[n];
        cos = new double[n / 2 + 1];
        sin = new double[n / 2 + 1];
        for (int k = 1; k <= n / 2; k++) {
            double angle = 2 * Math.PI * ((double) k / n) * fraction;
            cos[k] = 2 * k == n && Math.abs(fraction) == .5 ? 0 : Math.cos(angle);
            sin[k] = Math.sin(angle);
        }
    }

    /** Return the coefficient that multiplies i (−1)^j in the delayed sequence. */
    private double shift(double[] input, double[] output, int whole) {
        int n = input.length;
        boolean even = (n & 1) == 0;
        boolean constant = true, alternating = even;
        double max = 0;
        for (int j = 0; j < n; j++) {
            constant &= input[j] == input[0];
            alternating &= input[j] == ((j & 1) == 0 ? input[0] : -input[0]);
            max = Math.max(max, Math.abs(input[j]));
        }
        if (constant) {
            Arrays.fill(output, input[0]);
            return 0;
        }
        int parity = (whole & 1) == 0 ? 1 : -1;
        if (alternating) {
            double amplitude = parity * input[0];
            double value = cos[n / 2] * amplitude;
            for (int j = 0; j < n; j += 2) {
                output[j] = value;
                output[j + 1] = -value;
            }
            return sin[n / 2] * amplitude;
        }

        // Scale both transforms together if the input is near the range limits.
        int exponent = Math.getExponent(max);
        int scale = Math.abs(exponent) > 500 ? exponent : 0;
        for (int j = 0; j < n; j++) r[j] = scale == 0 ? input[j] : Math.scalb(input[j], -scale);
        double nyquist = 0;
        if (even) {
            for (int j = 0; j < n; j++) i[j] = (j & 1) == 0 ? r[j] : -r[j];
            nyquist = ArrayMath.mean(i);
        }
        Arrays.fill(i, 0);
        forward.transform(r, i, r, i, 0, 1);
        for (int k = 1; 2 * k < n; k++) {
            // exp(−2πikd/N) and its conjugate for the negative frequency.
            rotateAndConjugate(k, cos[k], -sin[k]);
            rotateAndConjugate(n - k, cos[k], sin[k]);
        }
        if (even) {
            // Use −N/2 for the unpaired bin, as in Chirplet. Its sine
            // contributes to the other channel after inversion.
            r[n / 2] = n * nyquist * cos[n / 2];
            i[n / 2] = 0;
        }
        // IFFT(X) = conjugate(FFT(conjugate(X))) / n. We need only the
        // real part here. Reuse the plan, including its non-power-of-two kernel.
        i[0] = -i[0];
        forward.transform(r, i, r, i, 0, 1);
        int index = Math.floorMod(-whole, n);
        for (int j = 0; j < n; j++) {
            double value = r[index] / n;
            output[j] = scale == 0 ? value : Math.scalb(value, scale);
            if (++index == n) index = 0;
        }
        return even ? Math.scalb(nyquist * sin[n / 2] * parity, scale) : 0;
    }

    private void rotateAndConjugate(int k, double c, double s) {
        double re = r[k], im = i[k];
        r[k] = c * re - s * im;
        i[k] = -(s * re + c * im);
    }
}
