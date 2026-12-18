package signals.functionterm;

/** Evaluate periodic waves relative to their nearest quarter turn. */
final class SinusoidPhase {
    private SinusoidPhase() {}

    static double[] samples(CosineFunctionTerm1D term, double[] x, boolean sine) {
        double width = term.getWidth(), center = term.getCenter(), phase = term.getInitialPhase() % 360;
        if (width == 0 || !Double.isFinite(width) || !Double.isFinite(center) || !Double.isFinite(phase)) {
            throw new IllegalArgumentException("A sinusoid requires a finite, nonzero period and finite center and phase.");
        }
        double amplitude = term.getAmplitude();
        int rotation = (int) Math.rint(phase / 90);
        phase -= rotation * 90;
        int channel = rotation + (sine ? 3 : 0);

        // Keep the quarter period and products in range. Reduce very
        // distant positions first so that a turn still has both low bits.
        double scale = Math.abs(width) < 0x1p-900 ? 0x1p600 : Math.abs(width) > 0x1p900 ? 0x1p-600 : 1;
        double period = width * scale;
        double quarter = period / 4;
        double limit = Math.abs(width) * 0x1p44;
        center = (center % width) * scale;
        double[] values = new double[x.length];
        for (int i = 0; i < x.length; ++i) {
            double point = (Math.abs(x[i]) < limit ? x[i] : x[i] % width) * scale;
            double delta = point - center;
            double turns = Math.rint(delta / quarter + phase / 90);
            double rest = Math.fma(-turns, quarter, delta);
            double degrees;
            if (center == 0 && phase == 0) {
                degrees = 360 * rest / period;
            } else {
                // Keep the low part of x - center. A small shift can decide
                // the sign of the sample when position and phase cancel.
                double low = Math.abs(point) >= Math.abs(center)
                        ? (point - delta) - center : point - (delta + center);
                double spatial = 360 * rest;
                // Cancel the phase and spatial products before adding the
                // shift error, which can be smaller than both rounding errors.
                double sum = Math.fma(phase, period, spatial) + Math.fma(360, rest, -spatial);
                degrees = rest == 0 && low == 0 ? phase : Math.fma(360, low, sum) / period;
            }
            values[i] = amplitude * component(channel + (int)(long)turns, degrees);
        }
        return values;
    }

    static double component(int quadrant, double degrees) {
        double radians = Math.toRadians(degrees);
        return switch (quadrant & 3) {
            case 0 -> Math.cos(radians);
            case 1 -> degrees == 0 ? 0 : -Math.sin(radians);
            case 2 -> -Math.cos(radians);
            default -> degrees == 0 ? 0 : Math.sin(radians);
        };
    }
}
