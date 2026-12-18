package signals.operation;

import java.util.Arrays;

/**
 * One unnormalized transform of an axis. Rows and columns of the same
 * length reuse the work arrays and, for Bluestein, the transformed kernel.
 * A calculation may reuse one plan for both inputs, in sequence.
 * Only radix-2 tables are shared between calculations.
 */
final class FftPlan {
    private final int length, origin;
    private final int[] reversed;
    private final double[] real, imag, cos, sin;
    private final Bluestein chirp;
    private final MixedRadix mixed;

    FftPlan(int length, boolean centered, boolean inverse) {
        this.length = length;
        origin = centered ? length / 2 : 0;
        boolean radix2 = Integer.bitCount(length) == 1;
        mixed = radix2 ? null : MixedRadix.create(length, inverse);
        boolean bluestein = !radix2 && mixed == null;
        int size = bluestein ? convolutionSize(length) : length;
        int radixSize = mixed == null ? size : mixed.block;
        int[] reversedBlock = FFTCoefficients.getBitReverseIndices(radixSize);
        reversed = mixed == null ? reversedBlock : mixed.permutation(reversedBlock);
        cos = FFTCoefficients.getReal(radixSize, false);
        // A chirp convolution always starts with a forward transform.
        sin = FFTCoefficients.getImaginary(radixSize, !bluestein && inverse);
        real = new double[size];
        imag = new double[size];
        chirp = bluestein ? new Bluestein(length, inverse, reversed, cos, sin) : null;
    }

    private static int convolutionSize(int n) {
        // The linear convolution needs at least 2N-1 slots. Avoid signed
        // wraparound when rounding up to a power-of-two Java array length.
        if (n < 1 || 2L * n - 1 > (1L << 30)) {
            throw new IllegalArgumentException("Unsupported FFT length: " + n);
        }
        return Integer.highestOneBit(2 * n - 2) << 1;
    }

    /** Put coordinate zero first for the DFT. Store each output at its
     * matching physical coordinate. This also handles odd axes and N=2. */
    void transform(double[] sourceReal, double[] sourceImag, double[] outReal, double[] outImag,
            int offset, int stride) {
        if (chirp != null) {
            Arrays.fill(real, 0);
            Arrays.fill(imag, 0);
        }
        int position = origin;
        for (int k = 0; k < length; k++) {
            int src = offset + position * stride;
            int dst = reversed[k];
            double r = sourceReal[src], i = sourceImag[src];
            if (chirp == null) {
                real[dst] = r;
                imag[dst] = i;
            } else {
                real[dst] = r * chirp.real[k] - i * chirp.imag[k];
                imag[dst] = r * chirp.imag[k] + i * chirp.real[k];
            }
            if (++position == length) position = 0;
        }
        if (mixed != null) {
            butterflies(real, imag, cos, sin, mixed.block);
            mixed.combine(real, imag, outReal, outImag, offset, stride, origin);
            return;
        }
        butterflies(real, imag, cos, sin);
        if (chirp != null) chirp.convolve(real, imag, reversed, cos);

        position = origin;
        for (int k = 0; k < length; k++) {
            int dst = offset + position * stride;
            if (chirp == null) {
                outReal[dst] = real[k];
                outImag[dst] = imag[k];
            } else {
                outReal[dst] = real[k] * chirp.real[k] - imag[k] * chirp.imag[k];
                outImag[dst] = real[k] * chirp.imag[k] + imag[k] * chirp.real[k];
            }
            if (++position == length) position = 0;
        }
    }

    /** For N = d * block, transform each sequence x[d*j+r] separately.
     * Each frequency k combines bin k mod block from all d transforms with
     * phase r*k/N turns. Bound d to keep this last pass linear in N. */
    private static final class MixedRadix {
        final int block;
        final double[] cos, sin;

        static MixedRadix create(int n, boolean inverse) {
            // Four-point blocks or larger can share the radix-2 stages.
            // Limit the last sum to 15 terms and keep the existing length bound.
            int block = Integer.lowestOneBit(n);
            if (block < 4 || n <= 0 || n > (1 << 29) || n / block > 15) return null;
            return new MixedRadix(n, block, inverse);
        }

        private MixedRadix(int n, int block, boolean inverse) {
            this.block = block;
            cos = new double[n];
            sin = new double[n];
            // Quarter turns are exact. Conjugate phases share the same magnitudes.
            int quarter = n / 4;
            for (int k = 0; k <= quarter; k++) {
                sin[k] = sin[n / 2 - k] = Math.sin(2 * Math.PI * k / n);
            }
            for (int k = 0; k < n / 2; k++) sin[k + n / 2] = -sin[k];
            System.arraycopy(sin, quarter, cos, 0, n - quarter);
            System.arraycopy(sin, 0, cos, n - quarter, quarter);
            if (!inverse) for (int k = 0; k < n; k++) sin[k] = -sin[k];
        }

        int[] permutation(int[] reversed) {
            int[] order = new int[cos.length];
            int d = order.length / block;
            for (int k = 0; k < order.length; k++) order[k] = (k % d) * block + reversed[k / d];
            return order;
        }

        void combine(double[] real, double[] imag, double[] outReal, double[] outImag,
                int offset, int stride, int position) {
            int n = real.length;
            for (int k = 0; k < n; k++) {
                int bin = k & (block - 1);
                double r = real[bin], i = imag[bin];
                int phase = k;
                for (int j = bin + block; j < n; j += block) {
                    r += real[j] * cos[phase] - imag[j] * sin[phase];
                    i += real[j] * sin[phase] + imag[j] * cos[phase];
                    phase += k;
                    if (phase >= n) phase -= n;
                }
                int dst = offset + position * stride;
                outReal[dst] = r;
                outImag[dst] = i;
                if (++position == n) position = 0;
            }
        }
    }

    /** In-place radix-2 DFT of bit-reversed input. */
    static void butterflies(double[] real, double[] imag, double[] cos, double[] sin) {
        butterflies(real, imag, cos, sin, real.length);
    }

    /** Transform contiguous blocks, each already in bit-reversed order. */
    private static void butterflies(double[] real, double[] imag, double[] cos, double[] sin, int block) {
        int size = real.length;
        if (size == 1) return;
        if (size == 2) {
            double r = real[1], i = imag[1];
            real[1] = real[0] - r;
            imag[1] = imag[0] - i;
            real[0] += r;
            imag[0] += i;
            return;
        }
        // The first two stages need only addition and a signed quarter turn.
        double turn = sin[block / 4];
        for (int k = 0; k < size; k += 4) {
            double a = real[k] + real[k + 1], ai = imag[k] + imag[k + 1];
            double b = real[k] - real[k + 1], bi = imag[k] - imag[k + 1];
            double c = real[k + 2] + real[k + 3], ci = imag[k + 2] + imag[k + 3];
            double d = turn * (real[k + 2] - real[k + 3]);
            double di = turn * (imag[k + 2] - imag[k + 3]);
            real[k] = a + c;
            imag[k] = ai + ci;
            real[k + 1] = b - di;
            imag[k + 1] = bi + d;
            real[k + 2] = a - c;
            imag[k + 2] = ai - ci;
            real[k + 3] = b + di;
            imag[k + 3] = bi - d;
        }
        for (int half = 4; half < block; half *= 2) {
            int step = block / (2 * half);
            for (int start = 0; start < size; start += 2 * half) {
                for (int j = 0, root = 0; j < half; j++, root += step) {
                    int a = start + j, b = a + half;
                    double r = cos[root] * real[b] - sin[root] * imag[b];
                    double i = cos[root] * imag[b] + sin[root] * real[b];
                    real[b] = real[a] - r;
                    imag[b] = imag[a] - i;
                    real[a] += r;
                    imag[a] += i;
                }
            }
        }
    }

    // For s = -1 (forward) or +1 (inverse), factor the Fourier kernel as
    // c[j] c[k] conj(c[j-k]), where c[j] = exp(s i π j²/N).
    private static final class Bluestein {
        final double[] real, imag, kernelReal, kernelImag, inverseSin;

        Bluestein(int n, boolean inverse, int[] reversed, double[] cos, double[] sin) {
            int size = reversed.length;
            real = new double[n];
            imag = new double[n];
            kernelReal = new double[size];
            kernelImag = new double[size];
            inverseSin = FFTCoefficients.getImaginary(size, true);
            for (int k = 0; k < n; k++) {
                // Reduce before converting to radians. k² overflows an int
                // for sample counts commonly reached by imported audio.
                long square = (long) k * k % (2L * n);
                if (square > n) square -= 2L * n;
                double phase = (inverse ? Math.PI : -Math.PI) * square / n;
                real[k] = Math.cos(phase);
                imag[k] = Math.sin(phase);
                kernelReal[reversed[k]] = real[k];
                kernelImag[reversed[k]] = -imag[k];
                if (k != 0) {
                    kernelReal[reversed[size - k]] = real[k];
                    kernelImag[reversed[size - k]] = -imag[k];
                }
            }
            butterflies(kernelReal, kernelImag, cos, sin);
            // Normalize the convolution here. The user-selected scale
            // is applied separately, once, at the original dimensions.
            ArrayUtilities.normalize(kernelReal, size);
            ArrayUtilities.normalize(kernelImag, size);
        }

        void convolve(double[] r, double[] i, int[] reversed, double[] cos) {
            for (int k = 0; k < r.length; k++) {
                double product = r[k] * kernelReal[k] - i[k] * kernelImag[k];
                i[k] = r[k] * kernelImag[k] + i[k] * kernelReal[k];
                r[k] = product;
            }
            for (int k = 0; k < r.length; k++) {
                int j = reversed[k];
                if (k < j) {
                    double a = r[j], b = i[j];
                    r[j] = r[k];
                    i[j] = i[k];
                    r[k] = a;
                    i[k] = b;
                }
            }
            butterflies(r, i, cos, inverseSin);
        }
    }
}
