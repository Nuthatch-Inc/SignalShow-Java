package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.UnaryOperation;

public class IntegralOp1D extends UnaryOperation {

	public IntegralOp1D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public IntegralOp1D(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}

	public IntegralOp1D(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}
	
	@Override
	public Function create(Function input) {
		String name = "Integral [inclusive running sum](" + input.getCompactDescriptor() + ")";
		return sampledResult(input,
				CalculusOperations.integral(input.getReal()),
				CalculusOperations.integral(input.getImaginary()), name);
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

	
}
