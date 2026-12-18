/**
 * 
 */
package signals.gui.datagenerator;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.function.Consumer;

import signals.core.Core;
import signals.core.FunctionTerm1D;
import signals.functionterm.AnalyticFunctionTerm;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.CombFunctionTerm1D;
import signals.gui.plot.FunctionTerm1DThumbnailGraphic;
import signals.gui.plot.PlottingGraphics;
import signals.gui.plot.PlottingMath; 
import signals.gui.ThumbnailGraphic;

/**
 * @author Juliet
 * Allows the user to interact with and adjust 1D currentFunction terms
 */
@SuppressWarnings("serial")
public class AnalyticInteractivePlot extends AnalyticFunctionTerm1DEditor {
	
	public static final int LINE_WIDTH = 8; 
	public static final int HALF_LINE_WIDTH = 4; 

	protected AnalyticInteractivePlotGraphic graphic; 

	boolean hasAmplitude, hasWidth, hasCenter; 
	Line2D.Double amplitudeLine, centerLine, widthLine;
	Rectangle2D.Double amplitudeBox, centerBox, widthBox;  
	
	double amplitude, center, width; 
	
	boolean linesOn;
	
	EditAnalyticFunctionTermPanel editor; 
	
	Color amplitudeLineColorDark, amplitudeLineColorBright, centerLineColorDark, centerLineColorBright, 
			widthLineColorDark, widthLineColorBright, amplitudeLineColor, centerLineColor, widthLineColor;
	
	private Consumer<MouseEvent> drag;
	private boolean horizontalLine, moved;
	private int lastPixel;
	
	public AnalyticInteractivePlot(GUIEventBroadcaster broadcaster,
			GUIEvent.Descriptor modifiedDescriptor, EditAnalyticFunctionTermPanel editor) {
		
		super(broadcaster, modifiedDescriptor);
		
		this.editor = editor;
		setBackground( Color.white ); 
		setOpaque( true );
		graphic = new AnalyticInteractivePlotGraphic( null, null );
		setPreferredSize( ThumbnailGraphic.getLargeDimension() );
		setMaximumSize( ThumbnailGraphic.getLargeDimension() );
		setMinimumSize(new Dimension(260, 170));
		addMouseMotionListener( new LineMouseMotionListener() );
		addMouseListener( new LineMouseListener() );
		setBorder();
		linesOn = false;
		
		amplitudeLineColor = amplitudeLineColorDark = new Color( 187, 0, 34); 
		amplitudeLineColorBright = Color.red;
		centerLineColor = centerLineColorDark = Color.orange;  
		centerLineColorBright = new Color( 255, 255, 51 );
		widthLineColor = widthLineColorDark = new Color( 0, 85, 0 ); 
		widthLineColorBright = new Color( 0, 238, 17 );
	}
	
	public void setBorder() {
		
		setBorder( Core.getBorders().getLineBorder() );
	}

	public void setIndices( double[] indices ) {

		super.setIndices(indices);
		graphic.setIndices( indices );
		repaint();
	}

	public void setFunctionTerm( AnalyticFunctionTerm term ) {

		super.setFunctionTerm(term);
		graphic.setFunction( currentFunction ); 
		updateAmplitude(); 
		updateCenter();
		updateWidth();
		repaint();
	}
	
	public void updateAmplitude() {
		
		if( currentFunction.hasAmplitude() ) {
			amplitude = currentFunction.getAmplitude();
			hasAmplitude = true; 
		} else {
			hasAmplitude = false; 
		}
	}

	public void updateCenter() {
		
		if( currentFunction.hasCenter() ) {
			center = currentFunction instanceof CombFunctionTerm1D comb ? comb.sampleCenter() : currentFunction.getCenter();
			hasCenter = true; 
		} else {
			hasCenter = false; 
		}
	}
	
	public void updateWidth() {
		
		if( currentFunction.hasWidth() ) { 
			if (currentFunction instanceof CombFunctionTerm1D comb) width = comb.sampleSpacing();
			else if (currentFunction instanceof DataFunctionTerm1D data && data.usesFactor())
				width = data.getScaleFactor() * data.unitHandleDistance();
			else width = currentFunction.getWidth();
			hasWidth = true; 
		} else {

			hasWidth = false;
		}
	}
	
	
	public void paintComponent( Graphics g ) {

		super.paintComponent(g);
		graphic.paintLargeGraphic((Graphics2D)g, getWidth(), getHeight());
	}
	
	public void dragWidth( MouseEvent e ) {

		double initWidth = graphic.getPlottingMath().plotToMathX( e.getX() );
		if ( initWidth <= graphic.getPlottingMath().getXWindowMax() && initWidth > center ) {
			double newWidth = initWidth - center; 
			editor.setWidth( newWidth );
		}
	}
	
	public void dragAmplitude(MouseEvent e) {
		PlottingMath math = graphic.getPlottingMath();
		double value = math.plotToMathY(e.getY());
		double min = math.getYWindowMin(), max = math.getYWindowMax();
		double nudge = PlottingMath.windowNudgeScalar * (max - min);
		if (e.getY() < Math.round(math.mathToPlotY(max))) {
			value = max + nudge;
			math.setYWindowMax(value);
		} else if (e.getY() > Math.round(math.mathToPlotY(min))) {
			value = min - nudge;
			math.setYWindowMin(value);
		}
		editor.setAmplitude(value);
	}

	public void dragCenter( MouseEvent e ) {
		
		PlottingMath plottingMath = graphic.getPlottingMath();
		 double newCenter = plottingMath.plotToMathX( e.getX() );
		 if ( newCenter <= plottingMath.getXWindowMax() && newCenter >= plottingMath.getXWindowMin()) {

			 editor.setCenter( newCenter );
		 }
	}
	
	public class LineMouseMotionListener extends MouseMotionAdapter {

		public void mouseMoved(MouseEvent e) {
			
			if (e == null) return;

			if (hasAmplitude && amplitudeBox != null) {
				boolean contains = amplitudeBox.contains(e.getX(), e.getY());
				
				if( contains && amplitudeLineColor == amplitudeLineColorDark ) {
					
					amplitudeLineColor = amplitudeLineColorBright; 
					repaint(); 
					
				} else if( !contains && amplitudeLineColor == amplitudeLineColorBright ) {
					 
					amplitudeLineColor = amplitudeLineColorDark;
					repaint();
				}
				
			}
			
			if (hasCenter && centerBox != null) {
				boolean contains = centerBox.contains(e.getX(), e.getY());
				
				if( contains && centerLineColor == centerLineColorDark ) {
					
					centerLineColor = centerLineColorBright;
					repaint(); 
					
				} else if( !contains && centerLineColor == centerLineColorBright ) {
					
					centerLineColor = centerLineColorDark;
					repaint();
				}
				
			}
			
			if (hasWidth && widthBox != null) {
				boolean contains = widthBox.contains(e.getX(), e.getY());
				
				if( contains && widthLineColor == widthLineColorDark ) {
					
					widthLineColor = widthLineColorBright;
					repaint(); 
					
				} else if( !contains && widthLineColor == widthLineColorBright ) {
					 
					widthLineColor = widthLineColorDark;
					repaint();
				}
				
			}
			
			
				
		}
		
		@Override public void mouseDragged(MouseEvent e) {
			if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) dragTo(e);
		}
	}

	// Histogram guides use the opposite axis to the corresponding data guide.
	private void beginDrag(MouseEvent e, Rectangle2D line, Consumer<MouseEvent> action) {
		drag = action;
		horizontalLine = line.getWidth() > line.getHeight();
		lastPixel = horizontalLine ? e.getY() : e.getX();
		moved = false;
		graphic.setAutofit(false);
	}

	private void dragTo(MouseEvent e) {
		if (drag == null) return;
		int pixel = horizontalLine ? e.getY() : e.getX();
		if (pixel == lastPixel) return;
		lastPixel = pixel;
		moved = true;
		drag.accept(e);
	}

	public class LineMouseListener extends MouseAdapter {
		@Override public void mousePressed(MouseEvent e) {
			if (e.getButton() != MouseEvent.BUTTON1 || e.isPopupTrigger()) return;
			if (hasAmplitude && amplitudeBox != null && amplitudeBox.contains(e.getPoint())) {
				beginDrag(e, amplitudeBox, AnalyticInteractivePlot.this::dragAmplitude);
			} else if (hasCenter && centerBox != null && centerBox.contains(e.getPoint())) {
				beginDrag(e, centerBox, AnalyticInteractivePlot.this::dragCenter);
			} else if (hasWidth && widthBox != null && widthBox.contains(e.getPoint())) {
				beginDrag(e, widthBox, AnalyticInteractivePlot.this::dragWidth);
			}
		}

		@Override public void mouseReleased(MouseEvent e) {
			if (e.getButton() != MouseEvent.BUTTON1 || drag == null) return;
			try {
				// Swing can coalesce the last movement into the release event.
				dragTo(e);
			} finally {
				drag = null;
				graphic.setAutofit(true);
				if (moved) {
					graphic.setDirty();
					repaint();
				}
			}
		}

		/* (non-Javadoc)
		 * @see java.awt.event.MouseAdapter#mouseEntered(java.awt.event.MouseEvent)
		 */
		@Override
		public void mouseEntered(MouseEvent e) {
			super.mouseEntered(e);
			linesOn = true; 
			repaint(); 
		}

		/* (non-Javadoc)
		 * @see java.awt.event.MouseAdapter#mouseExited(java.awt.event.MouseEvent)
		 */
		@Override
		public void mouseExited(MouseEvent e) {
			super.mouseExited(e);
			linesOn = false;
			repaint();
		}
		 
	}

	public class AnalyticInteractivePlotGraphic extends FunctionTerm1DThumbnailGraphic {

		Dimension size;
		GeneralPath tickMarksX, tickMarksY;

		public AnalyticInteractivePlotGraphic(FunctionTerm1D currentFunction, double[] indices) {
			super(currentFunction, indices);
		}



		public PlottingMath getPlottingMath() {
			return largePlottingMath;
		}



		/* (non-Javadoc)
		 * @see signals.gui.FunctionTerm1DThumbnailGraphic#createShapeList(int, int, int)
		 */
		@Override
		public ArrayList<Shape> createShapeList(int width, int height, int offset, PlottingMath plottingMath ) {
			
			//TODO this is where to set the default plot style
			ArrayList<Shape> shapelist = super.createShapeList(width, height, offset, plottingMath);
			setLines();
			createTicksX();
			plottingMath.createTicksY( false );
			double[] origin = plottingMath.getOrigin();
			tickMarksX = PlottingGraphics.createTicksX( plottingMath.getTicksXLocations(), origin[1] );
			tickMarksY = PlottingGraphics.createTicksY( plottingMath.getTicksYLocations(), origin[0] );
			return shapelist;
		}
		
		public void createTicksX() {
			
			largePlottingMath.createTicksX( indexExtrema );
		}

		public void setLines() {

			int plotWidth = largePlottingMath.getWidth() + 2 * OFFSET;
			int plotHeight = largePlottingMath.getHeight() + 2 * OFFSET;
			
			if( hasAmplitude ) {
				double plotAmplitude = largePlottingMath.mathToPlotY(amplitude);
				amplitudeLine = PlottingGraphics.xAxis( plotWidth,
						plotAmplitude, OFFSET ); 
				amplitudeBox = new Rectangle2D.Double( 0, plotAmplitude-HALF_LINE_WIDTH, plotWidth, LINE_WIDTH );
			}

			double plotCenter = 0; 
			
			if( hasCenter ) {
			
				plotCenter = largePlottingMath.mathToPlotX(center);
				centerLine = PlottingGraphics.yAxis( plotHeight, plotCenter, OFFSET );
				centerBox = new Rectangle2D.Double( plotCenter-HALF_LINE_WIDTH, 0, LINE_WIDTH, plotHeight );
			} 

			if( hasWidth ) { 
				
				double plotWidthL = largePlottingMath.mathToPlotX(center+width);
				widthLine = PlottingGraphics.yAxis( plotHeight, plotWidthL, OFFSET ); 
				widthBox = new Rectangle2D.Double( plotWidthL-HALF_LINE_WIDTH, 0, LINE_WIDTH, plotHeight );

			}
		}


		/**
		 * displays the real and imaginary parts of the currentFunction on the graphics context
		 * @param g2 a Graphics2D context on which to paint
		 * @param shapelist list of shapes created with the createShapeList method
		 */
		public void paintGraphic(Graphics2D g2, ArrayList<Shape> shapelist ) {

			super.paintGraphic( g2, shapelist );
			
			//paint the tick marks
			g2.setColor( Color.black );
			g2.draw( tickMarksY );
			g2.draw( tickMarksX );
			ArrayList<String> ticksYLabels = largePlottingMath.getTicksYLabels();
			ArrayList<Integer> ticksYLocations = largePlottingMath.getTicksYLocations();
			ArrayList<String> ticksXLabels = largePlottingMath.getTicksXLabels();
			ArrayList<Integer> ticksXLocations = largePlottingMath.getTicksXLocations();
			double[] origin = largePlottingMath.getOrigin();
			
			// A displaced or strictly positive signal may put zero outside
			// the graph. Keep labels on the nearest edge, within the panel.
			var font = g2.getFontMetrics();
			int width = largePlottingMath.getWidth() + 2 * OFFSET;
			int height = largePlottingMath.getHeight() + 2 * OFFSET;
			int baseline = (int)Math.clamp(origin[1] - 7, font.getAscent(), height - font.getDescent());
			for (int i = 0; i < ticksYLabels.size(); i++) {
				String text = ticksYLabels.get(i);
				int y = ticksYLocations.get(i);
				if (y < 0 || y >= height || text.equals("0") && ticksXLabels.contains("0")) continue;
				int x = (int)Math.clamp(origin[0] + 10, 1, Math.max(1, width - font.stringWidth(text) - 1));
				g2.drawString(text, x, Math.clamp(y, font.getAscent(), height - font.getDescent()));
			}
			for (int i = 0; i < ticksXLabels.size(); i++) {
				String text = ticksXLabels.get(i);
				int x = ticksXLocations.get(i);
				if (x < OFFSET || x >= width - OFFSET) continue;
				int size = font.stringWidth(text);
				int anchor = text.equals("0") ? x + 4 : x - size / 2;
				int left = Math.clamp(anchor, 1, Math.max(1, width - size - 1));
				g2.drawString(text, left, baseline);
			}

			g2.setStroke( new BasicStroke( HALF_LINE_WIDTH ) );

			if( linesOn ) {
				//draw the lines
				if( hasAmplitude ) {
					g2.setColor( amplitudeLineColor );
					g2.draw( amplitudeLine ); 
				}
	
				if( hasWidth ) {
					g2.setColor( widthLineColor );
					g2.draw( widthLine ); 
				}
	
				if( hasCenter ) {
					g2.setColor( centerLineColor );
					g2.draw( centerLine ); 
				}
			}
		}

	}

}
