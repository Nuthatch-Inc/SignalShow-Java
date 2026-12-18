package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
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
		var panel = new CheckBoxOptionsPanel(this, "Regularize small divisors");
		panel.add(super.getOptionsInterface());
		return panel;
	}

	@Override
	protected String describe(String left, String right) {
		return regularized ? "Regularized{" + left + " / " + right + "}" : left + " / " + right;
	}

	@Override
	protected double[][] combine(Samples a, Samples b) {
		return ArrayMath.divide(a.real(), a.imag(), b.real(), b.imag(), a.width(), regularized);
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
