package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;
import javax.swing.SpinnerNumberModel;
import signals.core.DataGeneratorTypeModel;

/** Integer-order Bessel profile using distance from the center. */
public class BesselFunctionTerm1D extends AnalyticFunctionTerm1D {
    private static final int ORDER_INDEX = 3;
    private static final int MAX_ORDER = 100000;
    private static final String ORDER_ERROR = "Bessel order must be a whole number from 0 to " + MAX_ORDER + ".";

    public BesselFunctionTerm1D() {}

    public BesselFunctionTerm1D(ParameterBlock paramBlock) {
        super(paramBlock);
    }

    /** Retain the integer storage used by the editor and the project format. */
    public boolean hasValidOrder() {
        return paramBlock != null && paramBlock.getNumParameters() > ORDER_INDEX
                && getParameter(ORDER_INDEX) instanceof Integer n && n >= 0 && n <= MAX_ORDER;
    }

    @Override
    public boolean hasOrder() {
        return true;
    }

    @Override
    public int getOrder() {
        if (!hasValidOrder()) throw new IllegalArgumentException(ORDER_ERROR);
        return paramBlock.getIntParameter(ORDER_INDEX);
    }

    @Override
    public void setOrder(int order) {
        setOrder((double)order);
    }

    public void setOrder(double order) {
        if (!(order >= 0 && order <= MAX_ORDER) || order != Math.rint(order)) {
            throw new IllegalArgumentException(ORDER_ERROR);
        }
        paramBlock.set((int)order, ORDER_INDEX);
    }

    @Override
    public void setParameter(Object value, int index) {
        if (index == ORDER_INDEX) {
            if (!(value instanceof Number number)) throw new IllegalArgumentException(ORDER_ERROR);
            setOrder(number.doubleValue());
        } else {
            super.setParameter(value, index);
        }
    }

    protected boolean signedArgument() {
        return false;
    }

    @Override
    public double[] create(double[] indices) {
        double width = getWidth(), center = getCenter(), amplitude = getAmplitude();
        if (!Double.isFinite(width) || width == 0) throw new IllegalArgumentException("Bessel width must be finite and nonzero.");
        int order = getOrder();
        boolean reflectOdd = signedArgument() && order % 2 == 1;
        double[] samples = new double[indices.length];
        for (int i = 0; i < samples.length; i++) {
            double u = (indices[i] - center) / width;
            double value = Bessel.nonnegativeJn(order, Math.PI * Math.abs(u));
            // For integer order, J_n(-z) = (-1)^n J_n(z).
            samples[i] = amplitude * (reflectOdd && u < 0 ? -value : value);
        }
        return samples;
    }

    @Override
    public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        int initialOrder = signedArgument() ? 1 : 0;
        model.setName(signedArgument() ? "Signed Bessel" : "Bessel");
        model.setParamClasses(new Class<?>[]{Double.class, Double.class, Double.class, Integer.class});
        model.setParamNames(new String[]{"A₀", "x₀", "b", "Order (n)"});
        model.setParamDefaults(new Object[]{1., 0., 32., initialOrder});
        model.setSpinnerModels(new SpinnerNumberModel[]{
                new SpinnerNumberModel(1., -100000., 100000., .1),
                new SpinnerNumberModel(0., -100000., 100000., 1.),
                new SpinnerNumberModel(32., -100000., 100000., 1.),
                new SpinnerNumberModel(initialOrder, 0, MAX_ORDER, 1)
        });
        model.setDocPath("/functiondoc/bessel.html");
    }

    @Override
    public String getEquation(String[] variables) {
        String u = formattedParamString(variables[0]);
        String argument = signedArgument() ? "(" + u + ")" : "|" + u + "|";
        return amplitudeMultiplierString() + "J" + getOrder() + "[π × " + argument + "]";
    }
}
