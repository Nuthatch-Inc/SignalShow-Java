package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class ExponentOp extends UnaryOperation implements ParametricOperation {
    private double exponentReal = 1, exponentImag;

    public ExponentOp() { this(null); }

    public ExponentOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public ExponentOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        String power = StringConversions.complexParameter(exponentReal, exponentImag);
        String name = "(" + input.getCompactDescriptor() + ")^(" + power + ")";
        double[][] output = ArrayMath.complexPower(input.getReal(), input.getImaginary(), exponentReal, exponentImag);
        return sampledResult(input, output[0], output[1], name);
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Exponent");
        model.setDocPath("/operationdoc/exponent.html");
    }

    @Override public String getOpIconPath() {
        return "/operationIcons/RaiseToPowerOp.png";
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
        return index == 0 ? exponentReal : exponentImag;
    }

    @Override public void setValue(int index, double value) {
        if (index == 0) exponentReal = value;
        else exponentImag = value;
    }

    @Override public String getParamDescriptor() {
        return "Raise each sample to the power a + bi";
    }

    @Override public String getParamName(int index) {
        return index == 0 ? "Real (a)" : "Imaginary (b)";
    }
}
