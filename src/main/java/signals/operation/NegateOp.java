package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class NegateOp extends UnaryOperation {
    public NegateOp() { this(null); }

    public NegateOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public NegateOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        double[] real = input.getReal(), imag = input.getImaginary();
        double[] r = new double[real.length], i = new double[real.length];
        for (int k = 0; k < real.length; ++k) {
            r[k] = -real[k];
            i[k] = -imag[k];
        }
        return sampledResult(input, r, i, "Negate(" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Negate");
        model.setDocPath("/operationdoc/negate.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/NegateOp.png";
    }
}
