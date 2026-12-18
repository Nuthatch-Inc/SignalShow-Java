package signals.gui.datagenerator;

import signals.core.Core;
import signals.core.OperatorSystem;
import signals.operation.FourierTransformOp;

@SuppressWarnings("serial")
public class OperatorSystemToolBar2D extends OperatorSystemToolBar {

	public OperatorSystemToolBar2D(OperatorSystem system) {
		super(system);
	}

	@Override
	public void plot() {
		var result = getResultForView();
		if (result == null) return;
		var last = system.getCombineOpsRule().getFinalOperation();
		showImage(result, PLOT, last instanceof FourierTransformOp fft && !fft.isInverse());
	}

	@Override
	public void plotFFT() {
		showImage(getResultForView(), FFT);
	}

	@Override
	public void edit() {
		
		CreateOperationSystem2DPanel systemPanel = new CreateOperationSystem2DPanel( system ); 
		Core.getGUI().setContent(systemPanel); 
		setContent( systemPanel, EDIT );
		
	}

}
