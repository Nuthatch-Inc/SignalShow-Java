package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

/** Circular 1D translation using the periodic Fourier interpolant. */
public class FractionalDelayOp extends UnaryOperation implements ParametricOperation {
    private double delay = .5;

    public FractionalDelayOp() { this(null); }

    public FractionalDelayOp(ParameterBlock params) {
        this(params, CombineOpsRule.UNARY_OP_TIER_2);
    }

    public FractionalDelayOp(ParameterBlock params, int priority) {
        super(params, priority);
    }

    @Override public Function create(Function input) {
        double[][] shifted = FractionalDelay.apply(input.getReal(), input.getImaginary(), delay);
        String label = "Fractional Delay [" + StringConversions.parameter(delay)
                + " samples, wrap](" + input.getCompactDescriptor() + ")";
        return sampledResult(input, shifted[0], shifted[1], label);
    }

    @Override public void initTypeModel(DataGeneratorTypeModel model) {
        super.initTypeModel(model);
        model.setName("Fractional Delay");
        model.setDocPath("/operationdoc/fractional-delay.html");
    }

    @Override public String getOpIconPath() { return "/operationIcons/TranslateOp.png"; }
    @Override public OperationOptionsPanel getOptionsInterface() { return new ParameterOptionsPanel(this); }
    @Override public String getParamDescriptor() { return "Shift right for positive values. Ends wrap."; }
    @Override public String getParamName(int i) { return "Delay (samples)"; }
    @Override public int getNumParams() { return 1; }
    @Override public double getValue(int i) { return delay; }
    @Override public void setValue(int i, double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Enter a finite delay.");
        delay = value;
    }
}
