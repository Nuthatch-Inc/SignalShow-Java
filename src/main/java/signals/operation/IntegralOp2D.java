package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.UnaryOperation;
import signals.gui.operation.DirectionOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;

public class IntegralOp2D extends UnaryOperation implements Directional2DOperation {
	
	public IntegralOp2D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public IntegralOp2D(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}


	boolean x; //true if the integral should be done in the x direction

	public IntegralOp2D(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
		x = true; 
	}
	
	@Override
	public Function create(Function input) {
		String rule = x ? "X, left to right" : "Y, bottom to top";
		String name = "Integral [" + rule + "](" + input.getCompactDescriptor() + ")";
		Function2D image = (Function2D)input;
		int width = image.getDimensionX(), height = image.getDimensionY();
		return sampledResult(input,
				CalculusOperations.integral2D(input.getReal(), width, height, x),
				CalculusOperations.integral2D(input.getImaginary(), width, height, x), name);
	}

	@Override
	public OperationOptionsPanel getOptionsInterface() {
		return new DirectionOptionsPanel(this);
	}

	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/operationIcons/IntegralLarge.png");
//		model.setSmallIcon("/operationIcons/IntegralSmall.png");
		model.setName("Integral");
		
		model.setDocPath("/operationdoc/integral.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/IntegralOp.png"; 
	}


	public boolean isXDirection() {
		
		return x;
	}


	public void setXDirection(boolean x) {
		this.x = x;
	}

	
}
