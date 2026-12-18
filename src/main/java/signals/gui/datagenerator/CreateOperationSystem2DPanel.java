package signals.gui.datagenerator;

import signals.core.OperatorSystem;


@SuppressWarnings("serial")
public class CreateOperationSystem2DPanel extends CreateOperationSystemPanel {

	public CreateOperationSystem2DPanel(OperatorSystem system) {
		super(system, true); // Pass true to start in 2D mode
	}

	@Override
	public void createBinaryPanel() {
		
		binaryOperationPanel = new CreateBinaryOperation2DPanel(broadcaster); 
		
	}

	@Override
	public void createUnaryPanel() {
		
		unaryOperationPanel = new CreateUnaryOperation2DPanel(broadcaster); 
		
	}

	@Override
	public void createCalculator() {
		
		calculator = new OperationCalculator2D(broadcaster); 
		
	}

	@Override
	public void createFunctionSelectorPanel() {
		functionSelectorPanel = new Function2DSelectorPanel(broadcaster, system); 
	}

}
