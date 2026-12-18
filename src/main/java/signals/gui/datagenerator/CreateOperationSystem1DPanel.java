package signals.gui.datagenerator;

import signals.core.OperatorSystem;


@SuppressWarnings("serial")
public class CreateOperationSystem1DPanel extends CreateOperationSystemPanel {

	public CreateOperationSystem1DPanel(OperatorSystem system) {
		super(system);
	}

	@Override
	public void createBinaryPanel() {
		
		binaryOperationPanel = new CreateBinaryOperation1DPanel(broadcaster); 
		
	}

	@Override
	public void createUnaryPanel() {
		
		unaryOperationPanel = new CreateUnaryOperation1DPanel(broadcaster); 
		
	}
	
	@Override
	public void createCalculator() {
		
		calculator = new OperationCalculator1D(broadcaster); 
		
	}

	@Override
	public void createFunctionSelectorPanel() {
		functionSelectorPanel = new Function1DSelectorPanel(broadcaster, system); 
	}
	
}
