package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class OffsetOp extends UnaryOperation implements ParametricOperation {
    double offsetReal = 1, offsetImag;

    public OffsetOp() { this(null); }

    public OffsetOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public OffsetOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        String offset = StringConversions.complexParameter(offsetReal, offsetImag);
        double[] real = input.getReal(), imag = input.getImaginary();
        double[] r = new double[real.length], i = new double[real.length];
        for (int k = 0; k < real.length; ++k) {
            r[k] = real[k] + offsetReal;
            i[k] = imag[k] + offsetImag;
        }
        return sampledResult(input, r, i, "Offset [" + offset + "](" + input.getCompactDescriptor() + ")");
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Offset");
        model.setDocPath("/operationdoc/offset.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/OffsetOp.png";
    }

    public void parameterChanged(int index, String newVal) {
        setValue(index, Double.parseDouble(newVal));
    }

    @Override public OperationOptionsPanel getOptionsInterface() {
        return new ParameterOptionsPanel(this);
    }

    @Override public int getNumParams() {
        return 2;
    }

    @Override public double getValue(int index) {
        return index == 0 ? offsetReal : offsetImag;
    }

    @Override public void setValue(int index, double value) {
        if (index == 0) offsetReal = value;
        else offsetImag = value;
    }

    @Override public String getParamDescriptor() {
        return "Add a + bi to each sample";
    }

    @Override public String getParamName(int index) {
        return index == 0 ? "Real (a)" : "Imaginary (b)";
    }
}
