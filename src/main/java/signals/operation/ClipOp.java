package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class ClipOp extends UnaryOperation implements ParametricOperation {
    double minVal, maxVal = 1;

    public ClipOp() { this(null); }

    public ClipOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ClipOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        String limits = StringConversions.parameter(minVal) + " to " + StringConversions.parameter(maxVal);
        String name = "Clip [each channel, " + (minVal > maxVal ? "reversed limits " : "")
                + limits + "](" + input.getCompactDescriptor() + ")";
        return sampledResult(input, ArrayMath.clip(input.getReal(), maxVal, minVal),
                ArrayMath.clip(input.getImaginary(), maxVal, minVal), name);
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Clip");
        model.setDocPath("/operationdoc/clip.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/ClipOp.png";
    }

    @Override public OperationOptionsPanel getOptionsInterface() {
        return new ParameterOptionsPanel(this);
    }

    @Override public int getNumParams() {
        return 2;
    }

    @Override public double getValue(int index) {
        return index == 0 ? minVal : maxVal;
    }

    @Override public void setValue(int index, double value) {
        if (index == 0) minVal = value;
        else maxVal = value;
    }

    @Override public String getParamDescriptor() {
        if (minVal > maxVal) return "Reversed limits.\nLower Minimum or raise Maximum.";
        return "Clip each signed channel separately.\nKeep Minimum at or below Maximum.";
    }

    @Override public String getParamName(int index) {
        return index == 0 ? "Minimum" : "Maximum";
    }
}
