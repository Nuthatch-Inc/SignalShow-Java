package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class InvertOp extends UnaryOperation {
    public InvertOp() { this(null); }

    public InvertOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public InvertOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        double[][] output = ArrayMath.invert(input.getReal(), input.getImaginary());
        return sampledResult(input, output[0], output[1],
                "Invert [1/z, zero stays zero](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Invert");
        model.setDocPath("/operationdoc/invert.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/InvertOp.png";
    }
}
