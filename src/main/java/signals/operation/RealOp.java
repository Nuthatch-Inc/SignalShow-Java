package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class RealOp extends UnaryOperation {
    public RealOp() { this(null); }

    public RealOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public RealOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return realResult(input, input.getReal(), "Re{" + input.getCompactDescriptor() + "}");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Real");
        model.setDocPath("/operationdoc/real.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/RealOp.png";
    }
}
