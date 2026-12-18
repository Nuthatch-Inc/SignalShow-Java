package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class SignumOp extends UnaryOperation {
    public SignumOp() { this(null); }

    public SignumOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public SignumOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return sampledResult(input, signs(input.getReal()), signs(input.getImaginary()),
                "Signum [per component](" + input.getCompactDescriptor() + ")");
    }

    private static double[] signs(double[] samples) {
        double[] result = new double[samples.length];
        for (int i = 0; i < samples.length; i++) {
            result[i] = samples[i] > 0 ? 1 : samples[i] < 0 ? -1 : 0;
        }
        return result;
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Signum");
        model.setDocPath("/operationdoc/sgn.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/SignumOp.png";
    }
}
