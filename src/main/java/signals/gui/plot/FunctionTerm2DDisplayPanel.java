package signals.gui.plot;

import java.awt.Dimension;

import signals.core.FunctionTerm2D;

@SuppressWarnings("serial")
public class FunctionTerm2DDisplayPanel extends ImageDisplayPanel {

	FunctionTerm2D currentFunction;
	private boolean fitPreview;

	/** Pin the natural size so shrinking the preview cannot collapse the next layout. */
	public void fitPreviewToEditor() {
		if (hasAxes && !fitPreview) {
			setPreferredSize(getPreferredSize());
			fitPreview = true;
		}
	}

	@Override public void doLayout() {
		if (fitPreview) {
			int side = displayDimension.width;
			Dimension full = getPreferredSize();
			int reduction = Math.max(full.width - getWidth(), full.height - getHeight());
			side = Math.max(144, side - Math.max(0, reduction));
			if (side != plottingMath.getWidth()) {
				plottingMath.setWidth(side);
				plottingMath.setHeight(side);
				key.setBarHeight(side - 60);
				imageAxesPanel.setPreferredSize(new Dimension(side + AXIS_BAR_WIDTH, side + AXIS_BAR_HEIGHT));
				if (x_dimension > 0 && y_dimension > 0) setupAxes();
			}
		}
		super.doLayout();
	}

	public FunctionTerm2DDisplayPanel( Dimension displayDimension ) {
		
		super( displayDimension );
	}
	
	/**
	 * @param currentFunction the currentFunction to set
	 */
	public void setFunctionTerm( FunctionTerm2D currentFunction ) {

		this.currentFunction = currentFunction;
		refreshView(); 
	}
	
	public void refreshView() {
		
		if( currentFunction != null ) {
			
			double[] data = currentFunction.create( x_dimension, y_dimension, zeroCentered );
			display( data );
		}
	}

}
