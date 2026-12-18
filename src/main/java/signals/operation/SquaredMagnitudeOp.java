package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class SquaredMagnitudeOp extends UnaryOperation {
    public SquaredMagnitudeOp() { this(null); }

    public SquaredMagnitudeOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public SquaredMagnitudeOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return realResult(input, ArrayMath.squaredMagnitude(input.getReal(), input.getImaginary()),
                "|" + input.getCompactDescriptor() + "|²");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Squared Magnitude");
        model.setDocPath("/operationdoc/squaredmagnitude.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/SquaredMagnitudeOp.png";
    }
}
