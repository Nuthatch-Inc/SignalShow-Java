package signals.functionterm;

/** The chirp's phase is π ((x − center) / width)^n plus an initial phase in degrees. */
final class ChirpPhase {
    private ChirpPhase() {}

    static double[] samples(ChirpFunctionTerm1D term, double[] coordinates, boolean radiusGrid) {
        double amplitude = term.getAmplitude(), center = term.getCenter(), width = term.getWidth();
        int order = term.getOrder();
        boolean squaredRadius = radiusGrid && center == 0 && order % 2 == 0;
        int exponent = squaredRadius ? Math.abs(order) / 2 : Math.abs(order);
        double phase = term.getInitialPhase() % 360;
        int quarter = (int)Math.rint(phase / 90);
        double degrees = phase - quarter * 90;
        int channel = quarter + (term.sine() ? 3 : 0);

        Power scale = new Power(), coordinate = new Power();
        scale.set(width, 0, Math.abs(order));
        double[] samples = new double[coordinates.length];
        for (int i = 0; i < samples.length; i++) {
            double x = coordinates[i];
            double base = squaredRadius ? Math.rint(x * x) : x - center;
            double shiftError = center == 0 ? 0 : Math.abs(x) >= Math.abs(center)
                    ? (x - base) - center : x - (base + center);

            // An integer raised to a positive integer retains its parity.
            // Recover it before a high power loses the last bit or overflows.
            if (order > 2 && shiftError == 0) {
                double step = squaredRadius ? width * width : width;
                double k = Math.rint(base / step);
                if (Math.abs(k) < 0x1p53 && Math.fma(-k, step, base) == 0
                        && (!squaredRadius || Math.fma(width, width, -step) == 0)) {
                    samples[i] = amplitude * component(channel + 2 * (int)((long)k & 1), degrees);
                    continue;
                }
            }
            coordinate.set(base, shiftError, exponent);
            if (order > 2 && shiftError == 0 && scale.lo == 0
                    && Math.abs(coordinate.hi) >= 0x1p52 * scale.hi) {
                coordinate.reduce(base, exponent, scale.hi);
            }
            double value = order < 0 ? evaluate(scale, coordinate, channel, degrees)
                    : evaluate(coordinate, scale, channel, degrees);
            if (!Double.isFinite(value)) {
                // Separate powers can overflow for a finite ratio (e.g. 8^256 / 16^256).
                double halfTurns = Math.pow((x - center) / width, order) % 2;
                double q = Math.rint(Math.fma(2, halfTurns, degrees / 90));
                value = component(channel + (int)q, Math.fma(halfTurns - .5 * q, 180, degrees));
            }
            samples[i] = amplitude * value;
        }
        return samples;
    }

    private static double evaluate(Power a, Power b, int channel, double degrees) {
        // Subtract a whole number of quarter turns before converting to radians.
        // The two products below retain the distance on either side of an exact node.
        double q = Math.rint(Math.fma(2, a.hi / b.hi, degrees / 90));
        double remainder = Math.fma(-.5 * q, b.hi, a.hi);
        double correction = Math.fma(-.5 * q, b.lo, a.lo);
        double offset = (Math.fma(degrees, b.hi, 180 * remainder)
                + Math.fma(degrees, b.lo, 180 * correction)) / b.hi;
        int quadrant = channel + quarters(q);
        if (Math.abs(offset) > 45) {
            double additional = Math.rint(offset / 90);
            offset = Math.fma(-additional, 90, offset);
            quadrant += quarters(additional);
        }
        return component(quadrant, offset);
    }

    // At 2^54 and above, every representable integer is a multiple of four.
    private static int quarters(double q) {
        return Math.abs(q) < 0x1p54 ? (int)((long)q & 3) : 0;
    }

    private static double component(int quadrant, double degrees) {
        double radians = Math.toRadians(degrees);
        return switch (quadrant & 3) {
            case 0 -> Math.cos(radians);
            case 1 -> degrees == 0 ? 0 : -Math.sin(radians);
            case 2 -> -Math.cos(radians);
            default -> degrees == 0 ? 0 : Math.sin(radians);
        };
    }

    /** Reuse two words per power. A rounded square alone can move a sample across a quadrant. */
    private static final class Power {
        double hi, lo;

        // When even a compensated power can lose low bits, take the integer
        // numerator modulo one full turn. Each binary shift of the base scales
        // both powers by 2^n, so their ratio stays the same.
        void reduce(double base, int n, double denominator) {
            if (!(denominator >= Double.MIN_NORMAL)) return;
            int shift = 0;
            while (base != Math.rint(base) || denominator != Math.rint(denominator)) {
                base *= 2;
                denominator = Math.scalb(denominator, n);
                shift += n;
                if (!(denominator <= 0x1p52)) return;
            }
            if (!(Math.abs(base) < 0x1p53 && denominator <= 0x1p52)) return;
            long modulus = 2 * (long)denominator;
            long result = 1, factor = (long)base % modulus;
            while (n != 0) {
                if ((n & 1) != 0) result = productMod(result, factor, modulus);
                n >>>= 1;
                if (n != 0) factor = productMod(factor, factor, modulus);
            }
            hi = Math.scalb((double)result, -shift);
            lo = 0;
        }

        // Both factors fit exactly in 53 bits. If their product might not fit
        // in a long, reduce its high part before adding the exact low bits.
        private static long productMod(long a, long b, long modulus) {
            if (modulus <= 0x80000000L) return (a * b) % modulus;
            double product = (double)a * b;
            long tail = (long)Math.fma((double)a, b, -product);
            return ((long)(product % modulus) + tail) % modulus;
        }

        void set(double base, double error, int n) {
            if (n == 2) {
                hi = base * base;
                lo = Math.fma(base, base, -hi) + 2 * base * error;
                return;
            }
            hi = 1;
            lo = 0;
            while (n != 0) {
                if ((n & 1) != 0) {
                    double product = hi * base;
                    double tail = Math.fma(hi, base, -product) + Math.fma(lo, base, hi * error);
                    hi = product + tail;
                    lo = (product - hi) + tail;
                }
                n >>>= 1;
                if (n == 0) break;
                double square = base * base;
                double correction = Math.fma(base, base, -square) + 2 * base * error;
                base = square + correction;
                error = (square - base) + correction;
            }
        }
    }
}
