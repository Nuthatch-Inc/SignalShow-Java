package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;

public class MinusOp extends BinaryOperation {
	public MinusOp() {
		super();
	}

	public MinusOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public MinusOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_1);
	}

	@Override
	protected String describe(String left, String right) {
		return left + " - " + right;
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return new double[][] {ArrayMath.subtract(a.real(), b.real()), ArrayMath.subtract(a.imag(), b.imag())};
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Difference -");
		model.setDocPath("/operationdoc/minus.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/SubtractOp.png";
	}
}
