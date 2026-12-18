package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;

public class AutoCorrelateOp extends UnaryOperation {

	public AutoCorrelateOp() {
		super();
		// TODO Auto-generated constructor stub
	}


	public AutoCorrelateOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}


	public AutoCorrelateOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	@Override
	public Function create(Function input) {
		boolean centered = input.isZeroCentered();
		String name = "AutoCorrelate [circular, unnormalized](" + input.getCompactDescriptor() + ")";
		double[] real = input.getReal(), imag = input.getImaginary();
		int width = input instanceof Function2D image ? image.getDimensionX() : real.length;
		int height = input instanceof Function2D image ? image.getDimensionY() : 1;
		double[][] output = Transforms.circularProduct(real, imag, real, imag, width, height, centered, true, false);
		if (input instanceof Function1D) {
			return FunctionFactory.createFunction1D(output[0], output[1], centered, name);
		}
		return FunctionFactory.createFunction2D(output[0], output[1], centered, name, width, height);
	}

	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/operationIcons/AutocorrelateLarge.png");
//		model.setSmallIcon("/operationIcons/AutocorrelateSmall.png");
		model.setName("AutoCorrelate");
		
		model.setDocPath("/operationdoc/autocorrelate.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/AutocorrelateOp.png"; 
	}

	
}
