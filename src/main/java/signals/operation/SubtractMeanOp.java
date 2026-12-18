package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class SubtractMeanOp extends UnaryOperation {
    public SubtractMeanOp() { this(null); }

    public SubtractMeanOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public SubtractMeanOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return sampledResult(input, ArrayMath.subtractMean(input.getReal()),
                ArrayMath.subtractMean(input.getImaginary()),
                "Subtract Mean [each channel](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Subtract Mean");
        model.setDocPath("/operationdoc/subtractmean.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/SubtractMeanOp.png";
    }
}
