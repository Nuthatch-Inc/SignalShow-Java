package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;

public class CorrelateOp extends BinaryOperation {
	public CorrelateOp() {
		super();
	}

	public CorrelateOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public CorrelateOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_2);
	}

	@Override
	protected String describe(String left, String right) {
		return "Correlate [circular, unnormalized](" + left + ", reference=" + right + ")";
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return Transforms.circularProduct(a.real(), a.imag(), b.real(), b.imag(),
				a.width(), a.height(), a.centered(), true, b.temporary());
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Correlate");
		model.setDocPath("/operationdoc/correlate.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/CorrelateOp.png";
	}
}
