package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import java.text.NumberFormat;

import signals.core.CombineOpsRule;
import signals.core.Core;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.ParameterOptionsPanel;

public class ExponentOp extends UnaryOperation implements ParametricOperation {
	private double exponentReal = 1.0;
	private double exponentImag;

	public ExponentOp() {
		this(new ParameterBlock());
	}

	public ExponentOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public ExponentOp(ParameterBlock paramBlock) {
		this(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	@Override
	public OperationOptionsPanel getOptionsInterface() {
		return new ParameterOptionsPanel(this);
	}

	@Override
	public Function create(Function input) {
		NumberFormat format = Core.getDisplayOptions().getFormat();
		String power = format.format(exponentReal);
		if (exponentImag != 0) {
			power += (exponentImag < 0 ? " - " : " + ") + format.format(Math.abs(exponentImag)) + "i";
		}
		// Parenthesize the base so a sum, negative input or previous power stays grouped.
		String name = "(" + input.getCompactDescriptor() + ")^(" + power + ")";
		double[][] output = ArrayMath.complexPower(input.getReal(), input.getImaginary(), exponentReal, exponentImag);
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
		model.setName("Exponent");
		model.setDocPath("/operationdoc/exponent.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/RaiseToPowerOp.png";
	}

	public void parameterChanged(int index, String newVal) {
		setValue(index, Double.parseDouble(newVal));
	}

	@Override
	public int getNumParams() {
		return 2;
	}

	@Override
	public double getValue(int index) {
		return index == 0 ? exponentReal : exponentImag;
	}

	@Override
	public void setValue(int index, double value) {
		if (index == 0) exponentReal = value;
		else exponentImag = value;
	}

	@Override
	public String getParamDescriptor() {
		return "Raise each sample to the power a + bi";
	}

	@Override
	public String getParamName(int index) {
		return index == 0 ? "Real (a)" : "Imaginary (b)";
	}
}
