package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class AbsoluteValueOp extends UnaryOperation {
    public AbsoluteValueOp() { this(null); }

    public AbsoluteValueOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public AbsoluteValueOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return sampledResult(input, ArrayMath.abs(input.getReal()), ArrayMath.abs(input.getImaginary()),
                "Absolute Value [per component](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Absolute Value");
        model.setDocPath("/operationdoc/absolutevalue.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/AbsoluteValueOp.png";
    }
}
