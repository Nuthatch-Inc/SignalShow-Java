package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class ConjugateOp extends UnaryOperation {
    public ConjugateOp() { this(null); }

    public ConjugateOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ConjugateOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        double[] imaginary = input.getImaginary().clone();
        for (int i = 0; i < imaginary.length; i++) imaginary[i] = -imaginary[i];
        return sampledResult(input, input.getReal().clone(), imaginary,
                "(" + input.getCompactDescriptor() + ")*");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Conjugate");
        model.setDocPath("/operationdoc/conjugate.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/ConjugateOp.png";
    }
}
