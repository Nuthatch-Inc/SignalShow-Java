package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;

public class SquareRootOp extends UnaryOperation {

	public SquareRootOp() {
		this(new ParameterBlock());
	}

	public SquareRootOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public SquareRootOp(ParameterBlock paramBlock) {
		this(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	protected double[][] roots(double[] real, double[] imaginary) {
		return ArrayMath.principalSquareRoot(real, imaginary);
	}

	protected String expression(String input) {
		return "\u221A(" + input + ")";
	}

	@Override
	public Function create(Function input) {
		double[][] output = roots(input.getReal(), input.getImaginary());
		String name = expression(input.getCompactDescriptor());
		if (input instanceof Function1D) {
			return FunctionFactory.createFunction1D(output[0], output[1], input.isZeroCentered(), name);
		}
		Function2D image = (Function2D) input;
		return FunctionFactory.createFunction2D(output[0], output[1], input.isZeroCentered(), name,
				image.getDimensionX(), image.getDimensionY());
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Square Root");
		model.setDocPath("/operationdoc/sqrt.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/SquareRootOp.png";
	}
}
