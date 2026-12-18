package signals.gui.plot;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.image.RenderedImage;
import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.ArrayList;

import javax.media.jai.Interpolation;
import javax.media.jai.InterpolationBilinear;
import javax.media.jai.InterpolationNearest;
import javax.swing.JPanel;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.SpinnerNumberModel;

import signals.core.Core;
import signals.core.Deconstructable;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;

import com.sun.media.jai.widget.DisplayJAI;

@SuppressWarnings("serial")
public class ImageDisplayPanel extends JPanel implements ParameterUser, Deconstructable {

	//Panel to display the image
	protected DisplayJAI imagePanel;

	protected int x_dimension, y_dimension; 
	protected boolean zeroCentered;

	protected PlottingMath plottingMath;
	protected ImageSampleGrid sampleGrid;
	protected ImageDisplayMath imageMath;

	protected Dimension displayDimension;

	protected GrayscaleKey key;

	protected NumberFormat formatter; 

	protected ParameterEditor maxEditor, minEditor; 

	protected Axis yAxis, xAxis;

	public static int AXIS_BAR_WIDTH = 60;
	public static int AXIS_BAR_HEIGHT = 30;
	public static int X_AXIS_LOCATION = 10;
	public static int Y_AXIS_LOCATION = 10;

	public static final int MAX_SPINNER_INDEX = 0; 
	public static final int MIN_SPINNER_INDEX = 1; 

	protected JPanel imageAxesPanel; 

	boolean hasAxes; 
	
	RenderedImage image; 

	public ImageDisplayPanel( Dimension displayDimension ) {

		imagePanel = new DisplayJAI(); 
		this.displayDimension = displayDimension;
		formatter = Core.getDisplayOptions().getFormat();
		imageMath = new ImageDisplayMath();
		plottingMath = new PlottingMath( displayDimension.width, displayDimension.height, 0 );
		hasAxes = displayDimension.height > 128;  
		key = new GrayscaleKey( displayDimension.height - 60 );

		createImageAxesPanel();

		yAxis = new Axis( true );
		xAxis = new Axis( false );

		maxEditor = scaleEditor(MAX_SPINNER_INDEX, 1, "Grayscale maximum");
		minEditor = scaleEditor(MIN_SPINNER_INDEX, 0, "Grayscale minimum");

		add( imageAxesPanel );
		
		if( hasAxes ) {
		
			imageAxesPanel.setPreferredSize( new Dimension( displayDimension.width+AXIS_BAR_WIDTH, 
					displayDimension.height+AXIS_BAR_HEIGHT));
			
			JPanel keyPanel = new JPanel(new BorderLayout() );
			keyPanel.add( key, BorderLayout.CENTER); 
			keyPanel.add( maxEditor, BorderLayout.NORTH ); 
			keyPanel.add( minEditor, BorderLayout.SOUTH ); 
			keyPanel.setBorder(Core.getBorders().getFrame());  
			add( keyPanel );
		
		} else {
			
			imageAxesPanel.setPreferredSize( new Dimension( displayDimension.width, displayDimension.height));
		}

		setOpaque( true );
	}
	
	// Use a short scale label until the field has keyboard focus. An unedited
	// label must never feed a rounded value back into the image calculation.
	private ParameterEditor scaleEditor(int index, double initial, String label) {
		var model = new SpinnerNumberModel(initial, null, null, 0.1);
		var spinner = new ParameterEditor(6, model, index, this);
		spinner.setAccessibleName(label);
		var field = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
		var exact = field.getFormatter();
		var shortDecimal = new DecimalFormat("0.####");
		var scientific = new DecimalFormat("0.##E0");
		var compact = new JFormattedTextField.AbstractFormatter() {
			@Override public String valueToString(Object value) throws ParseException {
				String text = exact.valueToString(value);
				if (!(value instanceof Number n) || text.length() <= 8) return text;
				double size = Math.abs(n.doubleValue());
				return (size >= 0.001 && size < 1000 ? shortDecimal : scientific).format(value);
			}

			@Override public Object stringToValue(String text) throws ParseException {
				var current = model.getNumber();
				return text.equals(valueToString(current)) ? current : exact.stringToValue(text);
			}
		};
		field.setFormatterFactory(new DefaultFormatterFactory(exact, compact, exact));
		return spinner;
	}

	private int minimumPreviewSide;

	/** Pin the natural size so shrinking the preview cannot collapse the next layout. */
	public void fitPreviewToEditor() {
		fitPreviewToEditor(144);
	}

	void fitPreviewToEditor(int side) {
		if (hasAxes && minimumPreviewSide == 0) {
			setPreferredSize(getPreferredSize());
			setMinimumSize(new Dimension(side + Math.max(186, getPreferredSize().width - displayDimension.width), side + 40));
			minimumPreviewSide = side;
		}
	}

	@Override public void doLayout() {
		if (minimumPreviewSide > 0) {
			int side = displayDimension.width;
			Dimension full = getPreferredSize();
			int reduction = Math.max(full.width - getWidth(), full.height - getHeight());
			side = Math.max(minimumPreviewSide, side - Math.max(0, reduction));
			if (side != plottingMath.getWidth()) {
				plottingMath.setWidth(side);
				plottingMath.setHeight(side);
				key.setBarHeight(side - 60);
				// FlowLayout asks the enclosing panel for its size in this same pass.
				key.getParent().invalidate();
				imageAxesPanel.setPreferredSize(new Dimension(side + AXIS_BAR_WIDTH, side + AXIS_BAR_HEIGHT));
				if (x_dimension > 0 && y_dimension > 0) setupAxes();
				previewSizeChanged();
			}
		}
		super.doLayout();
	}

	protected void previewSizeChanged() {}

	protected boolean renderedAtPreviewSize() { return false; }

	public void deconstruct() {
		image = null;
		imageMath.resizedImage = null;
		imagePanel.set(new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY));
	}
	
	public void setAdjustExtrema(boolean adjustExtrema) {
		
		imageMath.setAdjustExtrema(adjustExtrema); 
	}

	public void createImageAxesPanel() {

		imageAxesPanel = new ImageAxesPanel(); 
	}

	public void refreshView() {}; 

	/**
	 * display grayscale data
	 * @param data
	 */
	public void display( double[] data ) {

		//if shrinking, use bilinear interpolation. otherwise, use nearest neighbor 
		Interpolation interpolation  = (x_dimension > displayDimension.width ) ? 
				new InterpolationBilinear() : new InterpolationNearest(); 

		image = imageMath.getScaledImage(
						data, x_dimension, y_dimension, displayDimension, zeroCentered, interpolation);
		display(); 
	}

	public void display( double[] band1, double[] band2, double[] band3 ) {

		//if shrinking, use bilinear interpolation. otherwise, use nearest neighbor 
		Interpolation interpolation  = (x_dimension > displayDimension.width ) ? 
				new InterpolationBilinear() : new InterpolationNearest(); 
		image = imageMath.getScaledImage( band1, band2, band3,
						x_dimension, y_dimension, displayDimension, zeroCentered, interpolation, true);
		display(); 

	}
	
	public void display() {
		
		imagePanel.set(image); 
		imageAxesPanel.repaint();
		key.setScale(imageMath.getMinValue(), imageMath.getMaxValue());
		maxEditor.setValue(imageMath.getMaxValue()); 
		minEditor.setValue(imageMath.getMinValue()); 
	}

	public void setPiScaling( boolean piScaling ) {

		key.setPiScaling(piScaling);
	}

	public void parameterChanged(int index, String newValue) {

		double newExtremum = Double.parseDouble(newValue);
		if (index == MAX_SPINNER_INDEX && newExtremum == imageMath.getMaxValue()
				|| index == MIN_SPINNER_INDEX && newExtremum == imageMath.getMinValue()) return;
		boolean valid = false; 

		switch( index ) { 

		case MAX_SPINNER_INDEX:

			if( newExtremum > imageMath.getMinValue() )  {
				imageMath.setMaxValue(newExtremum); 
				valid = true; 
			}

			break; 

		case MIN_SPINNER_INDEX: 

			if( newExtremum < imageMath.getMaxValue() ) {
				imageMath.setMinValue(newExtremum);
				valid = true; 
			}

			break; 

		}

		if( valid ) { 
			imagePanel.set( imageMath.getScaledImage()); 
			imageAxesPanel.repaint();
			key.setScale(imageMath.getMinValue(), imageMath.getMaxValue());
		}

	}

	/**
	 * 
	 * @param x_dimension
	 * @param y_dimension
	 * @param zeroCentered
	 */
	public void setIndices( int x_dimension, int y_dimension, boolean zeroCentered ) {

		boolean refreshView = x_dimension != this.x_dimension || y_dimension != this.y_dimension || zeroCentered != this.zeroCentered; 

		this.x_dimension = x_dimension; 
		this.y_dimension = y_dimension; 
		this.zeroCentered = zeroCentered;

		if( refreshView ) {

			refreshView();
		}

		setupAxes(); 

		imageAxesPanel.repaint(); 
		key.repaint();
	}

	public void setupAxes() {
		if (x_dimension <= 0 || y_dimension <= 0) return;
		sampleGrid = renderedAtPreviewSize()
				? ImageSampleGrid.fitSpectrum(x_dimension, y_dimension, zeroCentered, plottingMath.getWidth())
				: ImageSampleGrid.fit(x_dimension, y_dimension, zeroCentered, displayDimension,
						plottingMath.getWidth(), plottingMath.getHeight());

		if( hasAxes ) {

			//both axes have the same scale: the scale of the larger of the dimensions
			int dimension = Math.max( x_dimension, y_dimension );

			// Count the displayed indices from the lower endpoint. A centered
			// odd-sized axis has the same number of samples on either side of zero.
			double x1 = zeroCentered ? -dimension / 2 : 0;
			double x2 = x1 + dimension - 1;
			if (dimension == 1) {
				x1 = -.5;
				x2 = .5;
			}

			double[] extrema = { x1, x2 }; 

			plottingMath.setWindow(extrema, extrema);

			plottingMath.createImageTicks(sampleGrid, extrema);

			ArrayList<Integer> ticksXLocations = plottingMath.getTicksXLocations(); 
			ArrayList<Integer> ticksYLocations = plottingMath.getTicksYLocations(); 

			xAxis.setTicksLocations(ticksXLocations);
			yAxis.setTicksLocations(ticksYLocations);

			xAxis.setTickMarks(PlottingGraphics.createTicksX( ticksXLocations, plottingMath.getHeight()+X_AXIS_LOCATION ) );
			yAxis.setTickMarks(PlottingGraphics.createTicksY( ticksYLocations, plottingMath.getWidth()+Y_AXIS_LOCATION ) );

			xAxis.setTicksLabels(plottingMath.getTicksXLabels()); 
			yAxis.setTicksLabels(plottingMath.getTicksYLabels()); 

			xAxis.setAxis( PlottingGraphics.xAxis(plottingMath.getWidth(), plottingMath.getHeight()+X_AXIS_LOCATION, 0));
			yAxis.setAxis( PlottingGraphics.yAxis(plottingMath.getHeight(), plottingMath.getWidth()+Y_AXIS_LOCATION, 0));

		}
	}


	public class ImageAxesPanel extends JPanel {

		public void paintComponent( Graphics g ) {

			super.paintComponent(g);

			//paint the image
			if (renderedAtPreviewSize()
					|| plottingMath.getWidth() == displayDimension.width && plottingMath.getHeight() == displayDimension.height) {
				imagePanel.paintComponent(g);
			} else {
				// The preview may shrink. Keep the source pixels and grayscale range intact.
				Graphics2D scaled = (Graphics2D)g.create();
				try {
					scaled.scale((double)plottingMath.getWidth() / displayDimension.width,
							(double)plottingMath.getHeight() / displayDimension.height);
					imagePanel.paintComponent(scaled);
				} finally {
					scaled.dispose();
				}
			}

			if( hasAxes ) {

				//paint the x axis
				xAxis.paint( g ); 

				//paint the y axis
				yAxis.paint( g );
			}

		}
	}

	public class Axis {

		Line2D.Double axis; 
		GeneralPath tickMarks;
		ArrayList<String> ticksLabels;
		ArrayList<Integer> ticksLocations;
		boolean vertical; 

		public Axis( boolean vertical ) {

			this.vertical = vertical;
		}

		public void paint( Graphics g ) {

			if( x_dimension == 0 ) return; //do nothing if dimensions have not yet been initialized

			Graphics2D g2 = (Graphics2D)g;

			g2.setFont( Core.getDisplayOptions().getAxisFont() );
			g2.setColor( Color.black );
			g2.draw( axis ); 
			g2.draw( tickMarks );

			if( vertical ) {

				int offset = plottingMath.getWidth() + Y_AXIS_LOCATION + 10;

				for( int i = 0; i < ticksLabels.size(); i++ ) { 

					int baseline = Math.max(g2.getFontMetrics().getAscent(), ticksLocations.get(i));
					g2.drawString(ticksLabels.get(i), offset, baseline);

				}

			} else {

				int baseline = plottingMath.getHeight() + X_AXIS_LOCATION + 18;
				// A compact image can fit all ticks, but not every four-digit label.
				var font = g2.getFontMetrics();
				int widest = 0;
				for (String label : ticksLabels) widest = Math.max(widest, font.stringWidth(label));
				int spacing = plottingMath.getWidth();
				for (int i = 1; i < ticksLocations.size(); i++) {
					spacing = Math.min(spacing, Math.abs(ticksLocations.get(i) - ticksLocations.get(0)));
				}
				int stride = Math.max(1, (int)Math.ceil((widest + 4.0) / Math.max(1, spacing)));
				for (int i = 0; i < ticksLabels.size(); i++) {
					// Keep zero and thin the labels equally on each side of it.
					int x = ticksLocations.get(i);
					int index = Math.round((float)(x - ticksLocations.get(0)) / Math.max(1, spacing));
					if (index % stride == 0) g2.drawString(ticksLabels.get(i), x, baseline);
				}
			}
		}

		/**
		 * @param axis the axis to set
		 */
		public void setAxis(Line2D.Double axis) {
			this.axis = axis;
		}

		/**
		 * @param tickMarks the tickMarks to set
		 */
		public void setTickMarks(GeneralPath tickMarks) {
			this.tickMarks = tickMarks;
		}

		/**
		 * @param ticksLabels the ticksLabels to set
		 */
		public void setTicksLabels(ArrayList<String> ticksLabels) {
			this.ticksLabels = ticksLabels;
		}

		/**
		 * @param ticksLocations the ticksLocations to set
		 */
		public void setTicksLocations(ArrayList<Integer> ticksLocations) {
			this.ticksLocations = ticksLocations;
		}

	}
}
