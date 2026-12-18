package signals.operation;

import java.util.Arrays;

/** Raw complex products on the first input's periodic grid. */
final class CircularProduct {
    private static final int ONE_AXIS = Integer.MAX_VALUE;

    private record Input(double[] real, double[] imag, int count, double peakR, double peakI) {
        static Input measure(double[] real, double[] imag) {
            int count = 0;
            double r = 0, i = 0;
            for (int k = 0; k < real.length; k++) {
                double a = Math.abs(real[k]), b = Math.abs(imag[k]);
                if (a != 0 || b != 0) count++;
                r = Math.max(r, a);
                i = Math.max(i, b);
            }
            return new Input(real, imag, count, r, i);
        }

        boolean finite() { return Double.isFinite(peakR) && Double.isFinite(peakI); }
        boolean present(int k) { return real[k] != 0 || imag[k] != 0; }
        boolean imaginaryDominant() { return peakI > peakR; }

        // Keep the FFT, product and unnormalized inverse away from overflow and underflow.
        int shift() {
            int e = exponent(Math.max(peakR, peakI));
            return Math.abs(e) > 440 ? e : 0;
        }

        int gap() {
            double high = Math.max(peakR, peakI), low = Math.min(peakR, peakI);
            if (low == 0) return ONE_AXIS;
            return low < high / 4096 ? exponent(high) - exponent(low) : 0;
        }

        private static int exponent(double value) {
            return value < Double.MIN_NORMAL ? Math.getExponent(Math.scalb(value, 54)) - 54
                    : Math.getExponent(value);
        }

        double[] plane(boolean imaginary, int boost) {
            double[] data = imaginary ? imag : real;
            int power = -shift();
            if (imaginaryDominant() != imaginary) power += boost;
            if (power == 0 || (imaginary ? peakI : peakR) == 0) return data;
            double[] scaled = data.clone();
            scale(scaled, power);
            return scaled;
        }
    }

    static double[][] apply(double[] ar, double[] ai, double[] br, double[] bi,
            int width, int height, boolean centered, boolean correlate, boolean temporaryRight) {
        Input a = Input.measure(ar, ai);
        Input b = ar == br && ai == bi ? a : Input.measure(br, bi);
        if (!a.finite() || !b.finite()) {
            return Transforms.fftProduct(ar, ai, br, bi, width, height, centered, correlate, temporaryRight);
        }
        int x0 = centered ? width / 2 : 0;
        int y0 = height - 1 - (centered ? height / 2 : 0);
        double[][] result;
        if ((long) a.count * b.count <= 4L * ar.length) {
            result = direct(a, b, width, height, x0, y0, correlate);
        } else {
            // Two sets larger in total than the grid must overlap at every shift.
            boolean limited = (long) a.count + b.count <= ar.length;
            // Inspect the supports before the FFT can consume an aligned operand.
            Axis x = limited ? Axis.product(a, b, width, 1, x0, correlate) : null;
            Axis y = limited ? Axis.product(a, b, height, width, y0, correlate) : null;
            // If both large components lie on the same axis, only the imaginary
            // output mixes a large and a small component. Otherwise it is the real
            // output. Each product in that channel receives exactly one boost.
            int cross = a.imaginaryDominant() == b.imaginaryDominant() ? 1 : 0;
            int gapA = a.gap(), gapB = b.gap(), gap = Math.min(gapA, gapB);
            int boost = gap == ONE_AXIS ? 0 : gap;
            boolean replay = boost != 0 && gapA != ONE_AXIS && gapB != ONE_AXIS;
            // When the other output contains small × small, only retain the
            // boosted cross channel. Recompute the rest at their original ratio.
            double[] mixed = replay ? transform(a, b, width, height, centered, correlate, boost, false)[cross] : null;
            result = transform(a, b, width, height, centered, correlate, replay ? 0 : boost, temporaryRight);
            if (replay) result[cross] = mixed;
            int scale = a.shift() + b.shift();
            scale(result[1 - cross], scale);
            if (gap == ONE_AXIS) Arrays.fill(result[cross], 0);
            else scale(result[cross], scale - boost);
            if (limited) x.clearGaps(result, y);
        }
        if (a == b && correlate) {
            // Autocorrelation at a lag equal to its own negative is real.
            for (int y = 0; y < ((height & 1) == 0 ? 2 : 1); y++) {
                int row = (y0 + y * (height / 2)) % height;
                result[1][row * width + x0] = 0;
                if ((width & 1) == 0) result[1][row * width + (x0 + width / 2) % width] = 0;
            }
        }
        return result;
    }

    private static double[][] transform(Input a, Input b, int width, int height, boolean centered,
            boolean correlate, int boost, boolean temporaryRight) {
        double[] ar = a.plane(false, boost), ai = a.plane(true, boost);
        double[] br = a == b ? ar : b.plane(false, boost);
        double[] bi = a == b ? ai : b.plane(true, boost);
        return Transforms.fftProduct(ar, ai, br, bi, width, height, centered, correlate, temporaryRight);
    }

    private static void scale(double[] values, int power) {
        if (power != 0) for (int i = 0; i < values.length; i++) values[i] = Math.scalb(values[i], power);
    }

    // Sum only pairs which can contribute. This keeps unvisited positions
    // exactly zero for Signum and Invert, without rounding away small samples.
    private static double[][] direct(Input a, Input b, int width, int height, int x0, int y0, boolean correlate) {
        double[][] result = new double[2][a.real.length];
        if (a.count == 0 || b.count == 0) return result;
        double[][] correction = new double[2][];
        Input taps = a.count < b.count ? a : b;
        Input signal = taps == a ? b : a;
        int[] indices = new int[taps.count];
        for (int i = 0, n = 0; i < taps.real.length; i++) if (taps.present(i)) indices[n++] = i;
        for (int i = 0; i < signal.real.length; i++) {
            if (!signal.present(i)) continue;
            for (int j : indices) {
                int s = signal == a ? i : j, t = signal == a ? j : i;
                int k;
                if (height == 1) k = position(s, t, x0, width, correlate);
                else {
                    int col = position(s % width, t % width, x0, width, correlate);
                    int row = position(s / width, t / width, y0, height, correlate);
                    k = row * width + col;
                }
                double u = a.real[s], v = a.imag[s], r = b.real[t], p = correlate ? -b.imag[t] : b.imag[t];
                add(result, correction, 0, k, u * r - v * p);
                add(result, correction, 1, k, u * p + v * r);
            }
        }
        for (int channel = 0; channel < 2; channel++) {
            double[] low = correction[channel];
            if (low != null) for (int k = 0; k < low.length; k++) result[channel][k] += low[k];
        }
        return result;
    }

    // A small tap can otherwise disappear between two large opposite taps.
    // A single impulse or an exactly represented sum needs no extra plane.
    private static void add(double[][] result, double[][] correction, int channel, int k, double value) {
        if (value == 0) return;
        double previous = result[channel][k];
        double sum = previous + value;
        result[channel][k] = sum;
        if (previous == 0 || !Double.isFinite(sum)) return;
        double error = CalculusOperations.residual(previous, value, sum);
        if (error == 0) return;
        if (correction[channel] == null) correction[channel] = new double[result[channel].length];
        correction[channel][k] += error;
    }

    // Project each finite window onto the two axes. Removing the largest gap
    // finds a containing arc even after a wrapped translation. A common tap
    // spacing that divides the period also excludes intervening samples.
    private record Axis(int size, int start, int span, int spacing) {
        static Axis product(Input a, Input b, int size, int pitch, int origin, boolean correlate) {
            if (size == 1) return new Axis(1, 0, 0, 1);
            var left = project(a, size, pitch);
            var right = a == b ? left : project(b, size, pitch);
            int tap = correlate ? (right.start + right.span) % size : right.start;
            return new Axis(size, position(left.start, tap, origin, size, correlate),
                    left.span + right.span, gcd(left.spacing, right.spacing));
        }

        private static Axis project(Input input, int size, int pitch) {
            int across = input.real.length / size, step = pitch == 1 ? size : 1;
            int first = -1, last = -1, longest = 0, start = 0, spacing = size;
            for (int i = 0; i < size; i++) {
                int j = 0;
                while (j < across && !input.present(i * pitch + j * step)) j++;
                if (j == across) continue;
                if (first < 0) first = i;
                else {
                    int gap = i - last;
                    if (gap > longest) {
                        longest = gap;
                        start = i;
                    }
                    if (spacing > 1) spacing = gcd(spacing, gap);
                }
                last = i;
            }
            int boundary = size - last + first;
            return boundary >= longest ? new Axis(size, first, last - first, spacing)
                    : new Axis(size, start, size - longest, spacing);
        }

        private static int gcd(int a, int b) {
            while (b != 0) {
                int remainder = a % b;
                a = b;
                b = remainder;
            }
            return a;
        }

        boolean excludes(int coordinate) {
            int offset = coordinate < start ? coordinate - start + size : coordinate - start;
            return offset > span || spacing > 1 && offset % spacing != 0;
        }

        void clearGaps(double[][] result, Axis vertical) {
            for (int row = 0; row < vertical.size; row++) {
                boolean empty = vertical.excludes(row);
                for (int col = 0; col < size; col++) {
                    if (empty || excludes(col)) {
                        result[0][row * size + col] = 0;
                        result[1][row * size + col] = 0;
                    }
                }
            }
        }
    }

    private static int position(int s, int t, int origin, int size, boolean correlate) {
        int value = correlate ? s - t + origin : s + t - origin;
        return value < 0 ? value + size : value >= size ? value - size : value;
    }
}
