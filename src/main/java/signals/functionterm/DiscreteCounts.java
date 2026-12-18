package signals.functionterm;

import java.util.Random;
import java.util.function.IntToDoubleFunction;

/** Seeded inverse-CDF sampling for count distributions with decreasing tail ratios. */
final class DiscreteCounts {
    private final int first;
    private final double[] cdf;

    static DiscreteCounts poisson(double mean) {
        return new DiscreteCounts((int)mean, Integer.MAX_VALUE,
                k -> k / mean, k -> mean / (k + 1));
    }

    static DiscreteCounts binomial(int trials, double p) {
        double q = 1 - p;
        int mode = Math.min(trials, (int)((trials + 1) * p));
        return new DiscreteCounts(mode, trials,
                k -> k * q / ((trials - k + 1) * p),
                k -> (trials - k) * p / ((k + 1) * q));
    }

    private static boolean hasTail(double weight, double ratio) {
        // Bound the entire remaining tail by a geometric series relative to the peak.
        return weight * ratio > (1 - ratio) * (Math.ulp(1.0) / 4);
    }

    /** Ratios give adjacent probabilities without exponentials or factorials. */
    private DiscreteCounts(int mode, int limit, IntToDoubleFunction left, IntToDoubleFunction right) {
        int low = mode, high = mode;
        double weight = 1;
        while (low > 0 && hasTail(weight, left.applyAsDouble(low))) {
            weight *= left.applyAsDouble(low);
            low--;
        }
        weight = 1;
        while (high < limit && hasTail(weight, right.applyAsDouble(high))) {
            weight *= right.applyAsDouble(high);
            high++;
        }

        first = low;
        cdf = new double[high - low + 1];
        cdf[mode - low] = 1;
        for (int k = mode; k > low; k--) cdf[k - low - 1] = cdf[k - low] * left.applyAsDouble(k);
        for (int k = mode; k < high; k++) cdf[k - low + 1] = cdf[k - low] * right.applyAsDouble(k);
        for (int i = 1; i < cdf.length; i++) cdf[i] += cdf[i - 1];
        double total = cdf[cdf.length - 1];
        for (int i = 0; i < cdf.length; i++) cdf[i] /= total;
    }

    void fill(double[] counts, int seed) {
        Random rand = new Random(seed);
        for (int i = 0; i < counts.length; i++) {
            double draw = rand.nextDouble();
            int lo = 0, hi = cdf.length - 1;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (draw < cdf[mid]) hi = mid;
                else lo = mid + 1;
            }
            counts[i] = draw == 0 ? 0 : first + lo;
        }
    }
}
