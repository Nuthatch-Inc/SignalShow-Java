package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class MagnitudeOp extends UnaryOperation {
    public MagnitudeOp() { this(null); }

    public MagnitudeOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public MagnitudeOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return realResult(input, ArrayMath.magnitude(input.getReal(), input.getImaginary()),
                "|" + input.getCompactDescriptor() + "|");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Magnitude");
        model.setDocPath("/operationdoc/magnitude.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/MagnitudeOp.png";
    }
}
