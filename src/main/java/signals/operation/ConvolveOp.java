package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;

public class ConvolveOp extends BinaryOperation {
	public ConvolveOp() {
		super();
	}

	public ConvolveOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public ConvolveOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_2);
	}

	@Override
	protected String describe(String left, String right) {
		return "Convolve [circular, unnormalized](" + left + ", " + right + ")";
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return Transforms.circularProduct(a.real(), a.imag(), b.real(), b.imag(),
				a.width(), a.height(), a.centered(), false, b.temporary());
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Convolve");
		model.setDocPath("/operationdoc/convolve.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/ConvolveOp.png";
	}
}
