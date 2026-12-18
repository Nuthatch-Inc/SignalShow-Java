package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;

public class TimesOp extends BinaryOperation {
	public TimesOp() {
		super();
	}

	public TimesOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public TimesOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_2);
	}

	@Override
	protected String describe(String left, String right) {
		return left + " x " + right;
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return ArrayMath.multiply(a.real(), a.imag(), b.real(), b.imag());
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Multiply x");
		model.setDocPath("/operationdoc/times.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/TimesOp.png";
	}
}
