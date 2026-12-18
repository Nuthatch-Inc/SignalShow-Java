package signals.gui.plot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

import signals.core.Deconstructable;



@SuppressWarnings("serial")
public class ImageCursorGraphic extends InteractiveImageGraphic implements Deconstructable {

	protected Color cursorColorX, cursorColorXBright, cursorColorXDark;
	protected Color cursorColorY, cursorColorYBright, cursorColorYDark;

	protected Line2D.Double cursorX, cursorY;
	protected Rectangle2D.Double cursorBoxX, cursorBoxY;

	boolean draggingCursorX, draggingCursorY;
	private int lastDragPixel;

	double cursorLocationX, cursorLocationY;
	boolean dirtyCursorX, dirtyCursorY; 

	protected boolean cursorOn; 

	boolean mouseListenersAdded;

	ImageCursorPanel imageCursorPanel;

	/**
	 * @param function
	 */
	public ImageCursorGraphic( Dimension displayDimension ) {
		
		super( displayDimension );

		cursorOn = false;

		cursorColorXBright = new Color( 0, 187, 255 );
		cursorColorX = cursorColorXDark = new Color( 0, 153, 221 );
		draggingCursorX = false;

		cursorColorYBright = Color.yellow;
		cursorColorY = cursorColorYDark = Color.orange;
		draggingCursorY = false;

		mouseListenersAdded = false;
		dirtyCursorX = true; 
		dirtyCursorY = true;
	
	}
	
	private SpectrumPreview spectrum;
	private SpectrumPreview.Pixels peaks;

	void setSpectrum(SpectrumPreview spectrum) {
		if (this.spectrum != null && spectrum == null) imageAxesPanel.setToolTipText(null);
		this.spectrum = spectrum;
	}

	@Override public void display(double[] data) {
		if (spectrum == null) {
			peaks = null;
			super.display(data);
			return;
		}
		renderSpectrum(data, true);
		display();
	}

	private void renderSpectrum(double[] samples, boolean autoscale) {
		peaks = spectrum.fit(sampleGrid);
		image = imageMath.getPeakImage(peaks, samples, autoscale);
		// A tooltip on the thumbnail canvas would intercept the click that expands it.
		if (imageCursorPanel != null && imageCursorPanel.hasToolBar) {
			imageAxesPanel.setToolTipText("With the cursor on, click to read a bin. Shared pixels use the bin with the greatest magnitude.");
		}
	}

	@Override protected boolean renderedAtPreviewSize() { return spectrum != null; }

	@Override protected void previewSizeChanged() {
		setDirty();
		if (spectrum != null && data != null) {
			renderSpectrum(data, false);
			imagePanel.set(image);
			imageAxesPanel.repaint();
		}
	}

	@Override public void deconstruct() {
		peaks = null;
		spectrum = null;
		super.deconstruct();
	}
	
	public void createImageAxesPanel() {
		
		imageAxesPanel = new CursorImageAxesPanel();
	}
	
	/**
	 * @param imageCursorPanel the imageCursorPanel to set
	 */
	public void setImageCursorPanel(ImageCursorPanel imageCursorPanel) {
		this.imageCursorPanel = imageCursorPanel;
	}

	public void addMouseListeners() {

		if( !mouseListenersAdded ) { 
			imageAxesPanel.addMouseListener( new CursorMouseListener() );
			imageAxesPanel.addMouseMotionListener( new CursorMouseMotionListener() );
			mouseListenersAdded = true; 
		}
	}

	/**
	 * @return the cursorLocation
	 */
	public double getCursorLocationX() {
		return cursorLocationX;
	}

	/**
	 * @param cursorLocation the cursorLocation to set
	 */
	public void setCursorLocationX(double cursorLocationX) {
		this.cursorLocationX = cursorLocationX;
		dirtyCursorX = true; 
		repaint();
	}

	/**
	 * @return the cursorLocation
	 */
	public double getCursorLocationY() {
		return cursorLocationY;
	}

	/**
	 * @param cursorLocation the cursorLocation to set
	 */
	public void setCursorLocationY(double cursorLocationY) {
		this.cursorLocationY = cursorLocationY;
		dirtyCursorY = true; 
		repaint();
	}

	/**
	 * @param cursorOn the cursorOn to set
	 */
	public void setCursorOn(boolean cursorOn) {
		this.cursorOn = cursorOn;
		if (!cursorOn) draggingCursorX = draggingCursorY = false;
		if (sampleGrid == null) return;
		((CursorImageAxesPanel)imageAxesPanel).createCursorX(); 
		((CursorImageAxesPanel)imageAxesPanel).createCursorY();
		repaint();
	}

	public void setDirty() {
		
		dirtyCursorX = true; 
		dirtyCursorY = true;
	}
	
	public void dragCursorX(MouseEvent e) {
		if (e.getX() < 0 || e.getX() >= plottingMath.getWidth()) return;
		int position = sampleGrid.columnAt(e.getX());
		if (imageCursorPanel != null) imageCursorPanel.setCursorLocationX(position);
		else setCursorLocationX(position);
	}

	public void dragCursorY(MouseEvent e) {
		if (e.getY() < 0 || e.getY() >= plottingMath.getHeight()) return;
		int position = sampleGrid.rowAt(e.getY());
		if (imageCursorPanel != null) imageCursorPanel.setCursorLocationY(position);
		else setCursorLocationY(position);
	}

	public class CursorImageAxesPanel extends ImageAxesPanel {
		
		
		public void paintComponent(Graphics g) {

			super.paintComponent(g);
			drawCursorX( (Graphics2D)g ); 
			drawCursorY( (Graphics2D)g ); 

		}
		
		/**
		 * draw the stroke 
		 * @param g2
		 */
		public void drawCursorX( Graphics2D g2 ) {

			if( cursorOn ) { 

				if( dirtyCursorX ) {

					createCursorX(); 
					dirtyCursorX = false;
				}

				g2.setStroke( lineStroke );
				g2.setColor( cursorColorX );
				g2.draw( cursorX );
			}

		}

		/**
		 * draw the stroke 
		 * @param g2
		 */
		public void drawCursorY( Graphics2D g2 ) {

			if( cursorOn ) { 

				if( dirtyCursorY ) {

					createCursorY(); 
					dirtyCursorY = false;
				}

				g2.setStroke( lineStroke );
				g2.setColor( cursorColorY );
				g2.draw( cursorY );
			}

		}

		
		public void createCursorX() { 

			double plotCursorX = sampleGrid.pixelX(cursorLocationX - sampleGrid.origin());
			cursorX = PlottingGraphics.yAxis(plottingMath.getHeight(), plotCursorX, 0);
			cursorBoxX = new Rectangle2D.Double(plotCursorX - 3, 0, 6, plottingMath.getHeight());
		}

		public void createCursorY() { 

			double plotCursorY = sampleGrid.pixelY(cursorLocationY - sampleGrid.origin());
			cursorY = PlottingGraphics.xAxis(plottingMath.getWidth(), plotCursorY, 0);
			cursorBoxY = new Rectangle2D.Double(0, plotCursorY - 3, plottingMath.getWidth(), 6);
		}

	}

	public class CursorMouseMotionListener extends MouseMotionAdapter {

		public void mouseMoved(MouseEvent e) {

			if( cursorOn ) {

				boolean containsX = cursorBoxX.contains(e.getX(), e.getY()); 

				if( containsX && cursorColorX == cursorColorXDark ) {

					cursorColorX = cursorColorXBright;
					repaint(); 

				} else if( !containsX && cursorColorX == cursorColorXBright ) {

					cursorColorX = cursorColorXDark;
					repaint();
				}

				boolean containsY = cursorBoxY.contains(e.getX(), e.getY()); 

				if( containsY && cursorColorY == cursorColorYDark ) {

					cursorColorY = cursorColorYBright;
					repaint(); 

				} else if( !containsY && cursorColorY == cursorColorYBright ) {

					cursorColorY = cursorColorYDark;
					repaint();
				}

			}	

		}

		@Override public void mouseDragged(MouseEvent e) {
			if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) moveCursor(e);
		}
	}

	private void moveCursor(MouseEvent e) {
		if (!draggingCursorX && !draggingCursorY) return;
		int pixel = draggingCursorX ? e.getX() : e.getY();
		if (pixel == lastDragPixel) return;
		lastDragPixel = pixel;
		if (draggingCursorX) dragCursorX(e);
		else dragCursorY(e);
	}

	public class CursorMouseListener extends MouseAdapter {
		@Override public void mouseClicked(MouseEvent e) {
			if (!cursorOn || peaks == null || imageCursorPanel == null
					|| e.getButton() != MouseEvent.BUTTON1 || e.isPopupTrigger()) return;
			int bin = peaks.binAt(e.getX(), e.getY());
			if (bin < 0) return;
			imageCursorPanel.setCursorLocationX(sampleGrid.origin() + sampleGrid.firstX() + bin % x_dimension);
			imageCursorPanel.setCursorLocationY(sampleGrid.origin() + sampleGrid.firstY()
					+ y_dimension - 1 - bin / x_dimension);
		}

		@Override public void mousePressed(MouseEvent e) {
			if (!cursorOn || e.getButton() != MouseEvent.BUTTON1 || e.isPopupTrigger()) return;
			draggingCursorX = cursorBoxX.contains(e.getPoint());
			draggingCursorY = !draggingCursorX && cursorBoxY.contains(e.getPoint());
			lastDragPixel = draggingCursorX ? e.getX() : e.getY();
		}

		@Override public void mouseReleased(MouseEvent e) {
			if (e.getButton() != MouseEvent.BUTTON1) return;
			try {
				if (!e.isPopupTrigger()) moveCursor(e);
			} finally {
				draggingCursorX = draggingCursorY = false;
			}
		}

	} //end inner class CursorMouseListener 

}
