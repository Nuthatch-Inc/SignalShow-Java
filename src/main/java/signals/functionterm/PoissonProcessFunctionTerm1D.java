package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;
import java.util.Objects;
import java.util.Random;
import javax.swing.SpinnerNumberModel;
import signals.core.Core;
import signals.core.DataGenerator;
import signals.core.DataGeneratorTypeModel;

/** One impulse per occupied unit interval. The legacy sequence follows sample order. */
public class PoissonProcessFunctionTerm1D extends AnalyticFunctionTerm1D {
    public enum Sampling { SEQUENCE, COORDINATE, REAL, IMAGINARY }

    private static final int SEED = 2;
    private Sampling sampling = Sampling.SEQUENCE;

    public PoissonProcessFunctionTerm1D() {
        this(null);
    }

    public PoissonProcessFunctionTerm1D(ParameterBlock parameters) {
        super(parameters);
        width_idx = 1; // Retain the historical rate slot and getWidth()/setWidth() API.
    }

    public PoissonProcessFunctionTerm1D(DataGenerator generator, ParameterBlock parameters) {
        super(generator, parameters);
        width_idx = 1;
    }

    public int getSeed() {
        return paramBlock.getIntParameter(SEED);
    }

    public void setSeed(int seed) {
        paramBlock.set(seed, SEED);
    }

    public Sampling getSampling() {
        return sampling;
    }

    public void setSampling(Sampling sampling) {
        this.sampling = Objects.requireNonNull(sampling);
    }

    @Override
    public DataGenerator getInstance(ParameterBlock parameters) {
        var copy = new PoissonProcessFunctionTerm1D(parameters);
        copy.setSampling(sampling);
        return copy;
    }

    @Override
    public double[] create(double[] indices) {
        double[] result = new double[indices.length];
        double amplitude = getAmplitude();
        double probability = -Math.expm1(-getWidth());
        if (sampling == Sampling.SEQUENCE) {
            Random random = new Random(getSeed());
            for (int i = 0; i < result.length; i++) {
                if (random.nextDouble() < probability) result[i] = amplitude;
            }
            return result;
        }

        // A bin's event and phase depend only on its coordinate and seed. Distinct
        // stream keys keep phase draws independent of the occupancy threshold.
        long seed = (long) getSeed() << 32;
        for (int i = 0; i < result.length; i++) {
            long key = seed ^ (long) Math.floor(indices[i]);
            if (draw(key ^ 0x9e3779b97f4a7c15L) >= probability) continue;
            if (sampling == Sampling.COORDINATE) {
                result[i] = amplitude;
            } else {
                double phase = 2 * Math.PI * draw(key ^ 0xd1b54a32d192ed03L) - Math.PI;
                result[i] = amplitude * (sampling == Sampling.REAL ? Math.cos(phase) : Math.sin(phase));
            }
        }
        return result;
    }

    /** SplitMix64 finalizer. The high 53 bits give a uniform sample in [0,1). */
    private static double draw(long key) {
        key = (key ^ (key >>> 30)) * 0xbf58476d1ce4e5b9L;
        key = (key ^ (key >>> 27)) * 0x94d049bb133111ebL;
        return ((key ^ (key >>> 31)) >>> 11) * 0x1.0p-53;
    }

    @Override
    public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setParamClasses(new Class<?>[] { Double.class, Double.class, Integer.class });
        model.setParamNames(new String[] { "Amplitude", "Rate (λ)", "Seed" });
        model.setParamDefaults(new Object[] { 1.0, 0.1, 1 });
        model.setName("Poisson Process");
        model.setSpinnerModels(new SpinnerNumberModel[] {
                new SpinnerNumberModel(1.0, -100000.0, 100000.0, 1.0),
                new SpinnerNumberModel(0.1, 0.0, 100000.0, 0.01),
                new SpinnerNumberModel(1, 0, 100000, 1)
        });
        model.setDocPath("/functiondoc/poissonprocess.html");
    }

    @Override public boolean hasCenter() { return false; }
    @Override public boolean hasWidth() { return false; }

    @Override
    public String getEquation(String[] variables) {
        String mode = switch (sampling) {
            case SEQUENCE -> "sample order";
            case COORDINATE -> "coordinates";
            case REAL -> "real, random phase";
            case IMAGINARY -> "imaginary, random phase";
        };
        return amplitudeMultiplierString() + "Poisson(λ=" + Core.getDisplayOptions().getFormat().format(getWidth())
                + ", seed=" + getSeed() + ", " + mode + ")";
    }
}
