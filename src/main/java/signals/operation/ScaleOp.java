package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class ScaleOp extends UnaryOperation implements ParametricOperation {
    double scaleFactorReal = 1, scaleFactorImag;

    public ScaleOp() { this(null); }

    public ScaleOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ScaleOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        String factor = StringConversions.complexParameter(scaleFactorReal, scaleFactorImag);
        double[] real = input.getReal(), imag = input.getImaginary();
        double[] r = new double[real.length], i = new double[real.length];
        for (int k = 0; k < real.length; ++k) {
            r[k] = real[k] * scaleFactorReal - imag[k] * scaleFactorImag;
            i[k] = imag[k] * scaleFactorReal + real[k] * scaleFactorImag;
        }
        return sampledResult(input, r, i, "Scale [" + factor + "](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Scale");
        model.setDocPath("/operationdoc/scale.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/ScaleOp.png";
    }

    @Override public OperationOptionsPanel getOptionsInterface() {
        return new ParameterOptionsPanel(this);
    }

    @Override public int getNumParams() {
        return 2;
    }

    @Override public double getValue(int index) {
        return index == 0 ? scaleFactorReal : scaleFactorImag;
    }

    @Override public void setValue(int index, double value) {
        if (index == 0) scaleFactorReal = value;
        else scaleFactorImag = value;
    }

    @Override public String getParamDescriptor() {
        return "Multiply each sample by a + bi";
    }

    @Override public String getParamName(int index) {
        return index == 0 ? "Real (a)" : "Imaginary (b)";
    }
}
