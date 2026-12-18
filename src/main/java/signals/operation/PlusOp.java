package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;

public class PlusOp extends BinaryOperation {
	public PlusOp() {
		super();
	}

	public PlusOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public PlusOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_1);
	}

	@Override
	protected String describe(String left, String right) {
		return left + " + " + right;
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return new double[][] {ArrayMath.add(a.real(), b.real()), ArrayMath.add(a.imag(), b.imag())};
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Sum +");
		model.setDocPath("/operationdoc/plus.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/PlusOp.png";
	}
}
