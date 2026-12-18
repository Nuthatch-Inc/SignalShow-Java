package signals.core;

import java.awt.image.renderable.ParameterBlock;

public abstract class UnaryOperation extends Operation {

	public UnaryOperation() {
		super();
	}

	public UnaryOperation(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	/** Preserve the source grid, including the shape of a rectangular image. */
	protected static Function sampledResult(Function input, double[] real, double[] imaginary, String name) {
		if (input instanceof Function2D image) {
			return FunctionFactory.createFunction2D(real, imaginary, input.isZeroCentered(), name,
					image.getDimensionX(), image.getDimensionY());
		}
		return FunctionFactory.createFunction1D(real, imaginary, input.isZeroCentered(), name);
	}

	protected static Function realResult(Function input, double[] values, String name) {
		return sampledResult(input, values, new double[values.length], name);
	}

	public abstract Function create( Function input );
}
