package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class PhaseOp extends UnaryOperation {
    public PhaseOp() { this(null); }

    public PhaseOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public PhaseOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return realResult(input, ArrayMath.phase(input.getReal(), input.getImaginary()),
                "Phase [radians](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Phase");
        model.setDocPath("/operationdoc/phase.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/PhaseOp.png";
    }
}
