package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class DerivativeOp1D extends UnaryOperation {

	public DerivativeOp1D() {
		super();
		// TODO Auto-generated constructor stub
	}


	public DerivativeOp1D(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}


	public DerivativeOp1D(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}
	
	
	@Override
	public Function create(Function input) {
		String name = "Derivative [backward, first sample zero](" + input.getCompactDescriptor() + ")";
		return sampledResult(input,
				CalculusOperations.derivative(input.getReal()),
				CalculusOperations.derivative(input.getImaginary()), name);
	}
		


	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/operationIcons/DerivativeLarge.png");
//		model.setSmallIcon("/operationIcons/DerivativeSmall.png");
		model.setName("Derivative");
		
		model.setDocPath("/operationdoc/derivative.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/DerivativeOp.png"; 
	}

	
}
