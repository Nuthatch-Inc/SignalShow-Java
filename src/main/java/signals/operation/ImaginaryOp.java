package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class ImaginaryOp extends UnaryOperation {
    public ImaginaryOp() { this(null); }

    public ImaginaryOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ImaginaryOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        return realResult(input, input.getImaginary(), "Im{" + input.getCompactDescriptor() + "}");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Imaginary");
        model.setDocPath("/operationdoc/imaginary.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/ImagOp.png";
    }
}
