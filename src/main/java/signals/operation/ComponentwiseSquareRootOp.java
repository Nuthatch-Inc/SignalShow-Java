package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.DataGeneratorTypeModel;

/** The original SignalShow operation, for workflows that treat the channels independently. */
public final class ComponentwiseSquareRootOp extends SquareRootOp {

	public ComponentwiseSquareRootOp() {
		super();
	}

	public ComponentwiseSquareRootOp(ParameterBlock paramBlock) {
		super(paramBlock);
	}

	@Override
	protected double[][] roots(double[] real, double[] imaginary) {
		return new double[][] {ArrayMath.sqrt(real), ArrayMath.sqrt(imaginary)};
	}

	@Override
	protected String expression(String input) {
		return "Componentwise \u221A(" + input + ")";
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Componentwise Square Root");
		model.setDocPath("/operationdoc/componentwise-sqrt.html");
	}
}
