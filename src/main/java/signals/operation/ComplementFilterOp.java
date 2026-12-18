package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;
import signals.gui.operation.ComplementOrderOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;

public class ComplementFilterOp extends UnaryOperation implements ParametricOperation {

	private int order = 1;

	public ComplementFilterOp() {
		super();
	}

	public ComplementFilterOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public ComplementFilterOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	@Override
	public OperationOptionsPanel getOptionsInterface() {
		return new ComplementOrderOptionsPanel(this);
	}

	@Override
	public Function create(Function input) {
		double[] real = input.getReal(), imag = input.getImaginary();
		boolean centered = input.isZeroCentered();
		int width = 0, height = 0;
		double[][] transformed;
		if (input instanceof Function1D) {
			transformed = Transforms.computeFFT1D(real, imag, centered, false, Transforms.NORMALIZE_ROOT_N);
		} else {
			Function2D image = (Function2D) input;
			width = image.getDimensionX();
			height = image.getDimensionY();
			transformed = Transforms.computeFFT2D(real, imag, centered, false, width, height, Transforms.NORMALIZE_ROOT_N);
		}

		double[] magnitude = ArrayMath.magnitude(transformed[0], transformed[1]);
		double max = ArrayMath.max(magnitude);

		// The forward transform owns these channels. Reuse them for the
		// inverse kernel and preserve SignalShow's phase convention at zero.
		real = transformed[0];
		imag = transformed[1];
		for (int i = 0; i < magnitude.length; i++) {
			double ratio = magnitude[i] == 0 ? 0 : magnitude[i] / max;
			double amplitude = gain(ratio, order);
			// Multiply by the conjugate unit phasor without an angle round trip.
			double x = ArrayMath.phaseComponent(real[i]);
			double y = ArrayMath.phaseComponent(imag[i]);
			if (y == 0) {
				real[i] = x < 0 ? -amplitude : amplitude;
				imag[i] = 0;
			} else if (x == 0) {
				real[i] = 0;
				imag[i] = y > 0 ? -amplitude : amplitude;
			} else {
				real[i] = amplitude * (x / magnitude[i]);
				imag[i] = -amplitude * (y / magnitude[i]);
			}
		}

		String name = "Complement Filter{ " + input.getCompactDescriptor() + " }";
		if (input instanceof Function1D) {
			double[][] output = Transforms.computeFFT1D(real, imag, centered, true, Transforms.NORMALIZE_ROOT_N);
			return FunctionFactory.createFunction1D(output[0], output[1], centered, name);
		}
		double[][] output = Transforms.computeFFT2D(real, imag, centered, true, width, height, Transforms.NORMALIZE_ROOT_N);
		return FunctionFactory.createFunction2D(output[0], output[1], centered, name, width, height);
	}

	/** Sum (1 - r)^k for k = 0 through order, where r is the relative magnitude. */
	private static double gain(double ratio, int order) {
		if (ratio == 0) return order + 1.0;
		if (ratio == 1 || order == 0) return 1;
		// Keep small orders cheap and avoid a pass over the whole image per term.
		if (order <= 8) {
			double q = 1 - ratio, sum = 1;
			for (int k = 0; k < order; k++) sum = 1 + q * sum;
			return sum;
		}
		// The finite geometric sum. log1p and expm1 retain small nonzero bins.
		return -Math.expm1((order + 1.0) * Math.log1p(-ratio)) / ratio;
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {

		super.initTypeModel(model);
		model.setName("Complement Filter");

		model.setDocPath("/operationdoc/complementfilter.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/ComplementFilterOp.png"; 
	}

	public int getNumParams() {
		return 1;
	}

	public String getParamDescriptor() {
		return "Order";
	}

	public String getParamName(int index) {
		return "Order";
	}

	public double getValue(int index) {
		return order;
	}

	public void setValue(int index, double value) {
		order = Math.max(0, (int) value);
	}

}
