package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

/** Demo convention: normalize each channel with a usable signed sum independently. */
public class NormalizeOp extends UnaryOperation {
    public NormalizeOp() {}

    public NormalizeOp(ParameterBlock paramBlock, int priority) {
        super(paramBlock, priority);
    }

    public NormalizeOp(ParameterBlock paramBlock) {
        super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
    }

    // Whole-period trig samples can leave a tiny residual even in a correctly
    // rounded sum. Compare with absolute mass so small positive filters still scale.
    private static final double CANCELLATION = 32 * Math.ulp(1.0);

    private record Channel(double scale, double sum, boolean empty) {
        boolean cancels() { return !empty && sum == 0; }

        double[] apply(double[] input) {
            double[] result = input.clone();
            if (sum != 0) {
                for (int i = 0; i < result.length; ++i) result[i] = (result[i] / scale) / sum;
            }
            return result;
        }
    }

    private static Channel measure(double[] input) {
        double mass = 0;
        for (double value : input) mass += Math.abs(value);
        if (mass == 0) return new Channel(1, 0, true);

        double scale = 1;
        if (!Double.isFinite(mass) || mass < Double.MIN_NORMAL) {
            // Bring very large or subnormal filters into a safe range before summing.
            scale = 0;
            for (double value : input) scale = Math.max(scale, Math.abs(value));
            if (!Double.isFinite(scale)) throw new IllegalArgumentException("Use finite filter samples.");
            input = input.clone();
            mass = 0;
            for (int i = 0; i < input.length; ++i) mass += Math.abs(input[i] /= scale);
        }
        double sum = CalculusOperations.area(input);
        return new Channel(scale, Math.abs(sum) <= CANCELLATION * mass ? 0 : sum, false);
    }

    public static String notice(Function filter) {
        Channel real = measure(filter.getReal()), imag = measure(filter.getImaginary());
        if (real.empty && imag.empty) return "Both channels are zero. The output will be zero.";
        if (real.cancels() && imag.cancels()) return "Both channels stay unscaled (sums near zero).";
        if (real.cancels()) return "Real samples stay unscaled (sum near zero).";
        if (imag.cancels()) return "Imaginary samples stay unscaled (sum near zero).";
        return null;
    }

    @Override
    public Function create(Function input) {
        double[] real = input.getReal(), imag = input.getImaginary();
        return sampledResult(input, measure(real).apply(real), measure(imag).apply(imag),
                "normalize(" + input.getCompactDescriptor() + ")");
    }

    @Override
    public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Normalize Filter/Reference");
        model.setDocPath("/operationdoc/convolve.html");
    }

    public int getNumParams() {
        return 0;
    }

    @Override
    public String getOpIconPath() {
        return "/operationIcons/ScaleOp.png";
    }
}
