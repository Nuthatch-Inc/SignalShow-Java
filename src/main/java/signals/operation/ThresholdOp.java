package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class ThresholdOp extends UnaryOperation implements ParametricOperation {
    double minVal, maxVal = 1, threshold = .5;

    public ThresholdOp() { this(null); }

    public ThresholdOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ThresholdOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        String name = "Threshold [each channel, ≥ " + StringConversions.parameter(threshold) + " → "
                + StringConversions.parameter(maxVal) + ", below → " + StringConversions.parameter(minVal)
                + "](" + input.getCompactDescriptor() + ")";
        return sampledResult(input,
                ArrayMath.threshold(input.getReal(), threshold, maxVal, minVal),
                ArrayMath.threshold(input.getImaginary(), threshold, maxVal, minVal), name);
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Threshold");
        model.setDocPath("/operationdoc/threshold.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/ThresholdOp.png";
    }

    @Override public OperationOptionsPanel getOptionsInterface() {
        return new ParameterOptionsPanel(this);
    }

    @Override public int getNumParams() {
        return 3;
    }

    @Override public double getValue(int index) {
        return index == 0 ? maxVal : index == 1 ? minVal : threshold;
    }

    @Override public void setValue(int index, double value) {
        if (index == 0) maxVal = value;
        else if (index == 1) minVal = value;
        else threshold = value;
    }

    @Override public String getParamDescriptor() {
        return "Compare each signed channel separately.\nAt or above → Maximum. Below → Minimum.";
    }

    @Override public String getParamName(int index) {
        return index == 0 ? "Maximum" : index == 1 ? "Minimum" : "Threshold";
    }
}
