package signals.demo;

/** Sampling choices belong to the document, independently of rebuilt plots. */
final class SamplingSettings {
    int period = 1;
    double filterWidth;
    boolean reconstruct;
    int spatialTab, frequencyTab;

    boolean automaticWidth = true;

    /** Count the passband bins, with a half contribution from each cutoff. */
    static int passband(int length, int period) {
        int whole = length / period;
        if (length % period == 0) return whole;
        // With fractional spacing no bin lies exactly on the boundary.
        // Keep DC and each pair strictly below length / (2 * period).
        return 1 + 2 * (whole / 2);
    }

    void fit(int length) {
        if (period > length) {
            period = length;
            automaticWidth = true;
        }
        if (automaticWidth) filterWidth = passband(length, period);
    }

    SamplingSettings(int dimension) {
        filterWidth = dimension;
    }

    SamplingSettings copy() {
        SamplingSettings copy = new SamplingSettings(0);
        copy.automaticWidth = automaticWidth;
        copy.period = period; copy.filterWidth = filterWidth; copy.reconstruct = reconstruct;
        copy.spatialTab = spatialTab; copy.frequencyTab = frequencyTab;
        return copy;
    }
}
