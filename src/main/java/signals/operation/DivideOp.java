package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.gui.operation.CheckBoxOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;

public class DivideOp extends BinaryOperation implements BooleanOperation {
	private boolean regularized;

	public DivideOp() {
		super();
	}

	public DivideOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public DivideOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.BINARY_OP_TIER_2);
	}

	@Override
	public boolean isSelected() {
		return regularized;
	}

	@Override
	public void setSelected(boolean value) {
		regularized = value;
	}

	@Override
	public OperationOptionsPanel getOptionsInterface() {
		return new CheckBoxOptionsPanel(this, "Regularize small divisors");
	}

	@Override
	public Function create(Function inputA, Function inputB) {
		double[] a = inputA.getReal();
		int width = inputA instanceof Function2D f ? f.getDimensionX() : a.length;
		double[][] output = ArrayMath.divide(a, inputA.getImaginary(), inputB.getReal(),
				inputB.getImaginary(), width, regularized);
		String name = inputA.getCompactDescriptor() + " / " + inputB.getCompactDescriptor();
		if (regularized) name = "Regularized{" + name + "}";
		if (inputA instanceof Function2D f) {
			return FunctionFactory.createFunction2D(output[0], output[1], inputA.isZeroCentered(),
					name, width, f.getDimensionY());
		}
		return FunctionFactory.createFunction1D(output[0], output[1], inputA.isZeroCentered(), name);
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
		model.setName("Divide /");
		
		model.setDocPath("/operationdoc/divide.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/DivideOp.png"; 
	
	}

}
