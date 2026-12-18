package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;
import java.util.Arrays;
import java.util.Random;

import javax.swing.SpinnerNumberModel;
import signals.core.DataGeneratorTypeModel;
import signals.core.StringConversions;

/** Counts successes, with the mean and number of trials specified by the student. */
public class BinomialNoiseFunctionTerm1D extends NoiseFunctionTerm1D {
    public static final int MAX_TRIALS = 100_000;
    public static final int TRIALS = 1;
    private boolean legacySequence;

    public BinomialNoiseFunctionTerm1D() {}
    public BinomialNoiseFunctionTerm1D(ParameterBlock parameters) { super(parameters); }

    @Override public BinomialNoiseFunctionTerm1D getInstance(ParameterBlock parameters) {
        var copy = new BinomialNoiseFunctionTerm1D(parameters);
        copy.legacySequence = legacySequence;
        return copy;
    }

    public int getN() { return paramBlock.getIntParameter(TRIALS); }
    public double getP() { return getCenter() / getN(); }

    public boolean hasValidParameters() {
        int n = getN();
        return n >= 1 && n <= MAX_TRIALS && getCenter() >= 0 && getCenter() <= n;
    }

    /** Older projects drew one uniform value per trial. Keep their exact samples. */
    public void useLegacySequence() { legacySequence = true; }

    public boolean usesInverseCdf() {
        return !legacySequence && getN() > 32;
    }

    @Override public double[] create(int dimension) {
        if (!hasValidParameters()) throw new IllegalArgumentException(
                "Binomial Noise needs 1 to 100000 trials and a mean between zero and the trial count.");
        double[] noise = new double[dimension];
        int n = getN();
        double p = getP();
        if (p == 0 || dimension == 0) return noise;
        if (p == 1) {
            Arrays.fill(noise, n);
        } else if (usesInverseCdf()) {
            DiscreteCounts.binomial(n, p).fill(noise, getSeed());
        } else {
            Random rand = new Random(getSeed());
            for (int i = 0; i < dimension; i++) {
                for (int j = 0; j < n; j++) if (rand.nextDouble() <= p) noise[i]++;
            }
        }
        return noise;
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Binomial Noise");
        model.setParamClasses(new Class<?>[]{Double.class, Integer.class, Integer.class});
        model.setParamNames(new String[]{"Mean (μ)", "Trials (n)", "Seed"});
        model.setParamDefaults(new Object[]{.5, 1, 1});
        model.setSpinnerModels(new SpinnerNumberModel[]{
                new SpinnerNumberModel(.5, 0.0, (double)MAX_TRIALS, .1),
                new SpinnerNumberModel(1, 1, MAX_TRIALS, 1),
                new SpinnerNumberModel(1, 0, 100000, 1)
        });
        model.setDocPath("/functiondoc/binomialnoise.html");
    }

    @Override public SpinnerNumberModel[] getSpinnerModels() {
        var models = super.getSpinnerModels();
        models[getCenterIndex()].setMaximum((double)getN());
        return models;
    }

    @Override public boolean hasAmplitude() { return false; }
    @Override public boolean isIntegerDefined() { return true; }

    @Override public String getEquation(String[] variables) {
        return "B～(" + getN() + ", " + StringConversions.parameter(getP()) + ")";
    }
}
