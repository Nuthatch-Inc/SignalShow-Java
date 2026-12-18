package signals.gui.plot;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import signals.core.Core;
import signals.core.StringConversions;
import signals.core.Deconstructable;
import signals.core.SourceData2D;
import signals.core.Constants.Part;
import signals.gui.IconCache;
import signals.operation.ArrayMath;
import signals.operation.PhaseUnwrapper2D;

@SuppressWarnings("serial")
public class ImageCursorPanel extends DisplayCursorPanel implements Deconstructable {

	//actions
	AbstractAction cursorAction, leftAction, rightAction, upAction, downAction;

	ImageCursorGraphic graphic;

	double[] indices;
	int xDimension, yDimension; 
	int cursorIndexX, cursorIndexY;

	SourceData2D sourceData; 

	int xOffset, yOffset;
	
	JLabel label;

	public ImageCursorPanel( Dimension size ) {

		displayDimension = size;
		setLayout( new BorderLayout() ); 

		graphic = new ImageCursorGraphic( size );
		add( graphic, BorderLayout.CENTER );

		titlebarComponents = new ArrayList<Component>();

		titleBar = new JPanel(); 
		refreshTitleBar();
		add( titleBar, BorderLayout.NORTH );

		graphic.setImageCursorPanel(this);

		hasToolBar = false; 
		cursorModeOn = false;
	}
	
	@Override public void deconstruct() {
		shutOffCursorMode();
		sourceData = null;
		indices = null;
		graphic.setImageCursorPanel(null);
		graphic.deconstruct();
	}

	public void setGraphic(ImageCursorGraphic graphic) {
		if (this.graphic == graphic) return;
		remove(this.graphic);
		this.graphic.setImageCursorPanel(null);
		this.graphic.deconstruct();
		this.graphic = graphic;
		add( graphic, BorderLayout.CENTER );
		graphic.setImageCursorPanel(this);
	}
	
	public void refreshTitleBar() {
		
		titleBar.setBackground(Core.getColors().getBackgroundColor());
		titleBar.removeAll();
		label = new JLabel();
		label.setFont( Core.getDisplayOptions().getLabelFont() );
		titleBar.setOpaque( false );
		label.setOpaque( false );
		titleBar.add( label );
	
		//add the text to the labels
		if( cursorModeOn ) setCursorLabels(); else setTitleLabels();
	
		for( Component c : titlebarComponents ) {
	
			c.setBackground( Core.getColors().getBackgroundColor() );
			titleBar.add( c );
		}
	
		revalidate();
		repaint();
	}

	public void setImage( SourceData2D data ) {

		shutOffCursorMode();
		
		sourceData = data; 
		xDimension = data.getDimensionX();
		yDimension =  data.getDimensionY();
		graphic.setImage( data.getData(), xDimension, yDimension, data.isZeroCentered() ); 
		
		// The display is square. The source occupies only its actual rows
		// and columns, measured from the lower left in both indexing modes.
		int dimension = Math.max(xDimension, yDimension);
		xOffset = data.isZeroCentered() ? dimension / 2 - xDimension / 2 : 0;
		yOffset = data.isZeroCentered() ? dimension / 2 - yDimension / 2 : 0;
		cursorIndexX = xOffset + xDimension / 2;
		cursorIndexY = yOffset + yDimension / 2;
		indices = Indices.indices1D(dimension, data.isZeroCentered() );

		if( hasToolBar ) { 
			leftAction.setEnabled( false );
			rightAction.setEnabled( false );
		}

		
		boolean isPhase = data.getPart().equals( Part.PHASE ); 
		graphic.setPiScaling(isPhase);
		
		//add phase unwrapping option
		if(isPhase) {

			if( unwrapPhaseCheckBox == null ) { 

				unwrapPhaseCheckBox = new JCheckBox("Unwrap");
				unwrapPhaseCheckBox.setOpaque( false );
				unwrapPhaseCheckBox.setFont(Core.getDisplayOptions().getLabelFont());
				unwrapPhaseCheckBox.addItemListener( new ItemListener() {

					public void itemStateChanged(ItemEvent e) {

						if( e.getStateChange() == ItemEvent.SELECTED ) {

							PhaseUnwrapper2D unwrapper = new PhaseUnwrapper2D( sourceData.getData(), sourceData.getDimensionX(), sourceData.getDimensionY() );
							graphic.setData( unwrapper.unwrap() );

						} else {

							graphic.setData( sourceData.getData() );
						}
						
						

						if( cursorModeOn ) setCursorLabels();
						repaint();

					}

				});

				titlebarComponents.add( unwrapPhaseCheckBox );

			} 

		} else if( data.getPart().equals( Part.MAGNITUDE )) {

			if( logMagnitudeCheckBox == null ) { 

				logMagnitudeCheckBox = new JCheckBox("Logarithm");
				logMagnitudeCheckBox.setOpaque( false );
				logMagnitudeCheckBox.setFont(Core.getDisplayOptions().getLabelFont());
				logMagnitudeCheckBox.addItemListener( new ItemListener() {

					public void itemStateChanged(ItemEvent e) {

						graphic.setData( ArrayMath.logSquare(sourceData.getData(), isLogMagnitude(), 
								isSquaredMagnitude()) ); 

						if( cursorModeOn ) setCursorLabels();
						repaint();
					}

				});

				titlebarComponents.add( logMagnitudeCheckBox );
				
				squaredMagnitudeCheckBox = new JCheckBox("Squared");
				squaredMagnitudeCheckBox.setOpaque( false );
				squaredMagnitudeCheckBox.setFont(Core.getDisplayOptions().getLabelFont());
				squaredMagnitudeCheckBox.addItemListener( new ItemListener() {

					public void itemStateChanged(ItemEvent e) {

						graphic.setData( ArrayMath.logSquare(sourceData.getData(), isLogMagnitude(), 
								isSquaredMagnitude()) );

						if( cursorModeOn ) setCursorLabels();
						repaint();
					}

				});

				titlebarComponents.add( squaredMagnitudeCheckBox );
			}
		}

		refreshTitleBar();
	}

	public void setCursorLocationX(double location) {
		cursorIndexX = Math.clamp((int)location, xOffset, xOffset + xDimension - 1);
		graphic.setCursorLocationX(cursorIndexX);
		setCursorLabels();
	}

	public void setCursorLocationY(double location) {
		cursorIndexY = Math.clamp((int)location, yOffset, yOffset + yDimension - 1);
		graphic.setCursorLocationY(cursorIndexY);
		setCursorLabels();
	}

	public class CursorAction extends AbstractAction {

		public CursorAction() {

			super( "", IconCache.getIcon("/plotIcons/cursor.png") );
		}

		public void actionPerformed(ActionEvent e) {

			graphic.addMouseListeners();
			cursorIndexX = xOffset + xDimension / 2;
			cursorIndexY = yOffset + yDimension / 2;
			graphic.setCursorLocationX( cursorIndexX );
			graphic.setCursorLocationY( cursorIndexY );
			graphic.setCursorOn( true );
			cursorModeOn = true;

			leftAction.setEnabled( true ); 
			rightAction.setEnabled( true ); 
			upAction.setEnabled( true );
			downAction.setEnabled( true );

			setCursorLabels();
		} 

	}

	public class LeftAction extends AbstractAction {


		public LeftAction() {

			super( "", IconCache.getIcon("/plotIcons/leftArrow.png") );
		}

		public void actionPerformed(ActionEvent e) {

			setCursorLocationX(cursorIndexX - 1);

		} 

	}

	public class RightAction extends AbstractAction {


		public RightAction() {

			super( "", IconCache.getIcon("/plotIcons/rightArrow.png") );
		}

		public void actionPerformed(ActionEvent e) {

			setCursorLocationX(cursorIndexX + 1);
		} 

	}

	public class UpAction extends AbstractAction {

		public UpAction() {

			super( "", IconCache.getIcon("/plotIcons/upArrow.png") );
		}

		public void actionPerformed(ActionEvent e) {

			setCursorLocationY(cursorIndexY + 1);

		} 

	}

	public class DownAction extends AbstractAction {


		public DownAction() {

			super( "", IconCache.getIcon("/plotIcons/downArrow.png") );
		}

		public void actionPerformed(ActionEvent e) {

			setCursorLocationY(cursorIndexY - 1);
		} 

	}
	
	public void setTitleLabels() {
		
		if( sourceData != null ) label.setText( sourceData.getCompactLabel() );
	}

	public void setCursorLabels() {
		if (sourceData == null) return;
		int column = cursorIndexX - xOffset;
		int row = yDimension - 1 - (cursorIndexY - yOffset);
		boolean phase = sourceData.getPart() == Part.PHASE;
		double sample = graphic.data[row * xDimension + column];
		double value = phase ? sample / Math.PI : sample;
		String unit = phase ? "π" : "";
		String prefix = sourceData.getCompactLabel() + ": (" + indices[cursorIndexX]
				+ ", " + indices[cursorIndexY] + " ): ";
		showReading(label, prefix + reading(value) + unit, prefix + StringConversions.parameter(value) + unit);
	}

	public void removeAll() {
	
		shutOffCursorMode();
		sourceData = null;
		titlebarComponents = new ArrayList<Component>();
		unwrapPhaseCheckBox = null;
		logMagnitudeCheckBox = null;
		squaredMagnitudeCheckBox = null;
		refreshTitleBar();
	}

	/**
	 * Creates the toolbar and adds it
	 *
	 */
	public void showToolBar() {
	
		toolBar = new JPanel(); 
		add( toolBar, BorderLayout.SOUTH );
		hasToolBar = true;
	
		cursorAction = new CursorAction();
		leftAction = new LeftAction(); 
		rightAction = new RightAction(); 
		upAction = new UpAction();
		downAction = new DownAction();
	
		leftAction.setEnabled( false ); 
		rightAction.setEnabled( false );
		upAction.setEnabled( false );
		downAction.setEnabled( false );
	
		cursorButton = addCursorButton(cursorAction, "Show cursor");
		addCursorButton(leftAction, "Move cursor left");
		addCursorButton(rightAction, "Move cursor right");
		addCursorButton(upAction, "Move cursor up");
		addCursorButton(downAction, "Move cursor down");
		toolBar.add( Box.createHorizontalGlue() );
	
		toolBar.getInputMap( JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT ).put(KeyStroke.getKeyStroke("LEFT"), "left_ar");
		toolBar.getActionMap().put("left_ar", leftAction );
	
		toolBar.getInputMap( JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT ).put(KeyStroke.getKeyStroke("RIGHT"), "right_ar");
		toolBar.getActionMap().put("right_ar", rightAction );
	
		toolBar.getInputMap( JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT ).put(KeyStroke.getKeyStroke("UP"), "up_ar");
		toolBar.getActionMap().put("up_ar", upAction );
	
		toolBar.getInputMap( JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT ).put(KeyStroke.getKeyStroke("DOWN"), "down_ar");
		toolBar.getActionMap().put("down_ar", downAction );
	}

	public void shutOffCursorMode() {
	
		if( cursorModeOn ) {
			cursorModeOn = false;
			leftAction.setEnabled( false ); 
			rightAction.setEnabled( false ); 
			upAction.setEnabled( false );
			downAction.setEnabled( false );
			graphic.setCursorOn(false);
		}
	
	}

	@Override
	public void sizeChanged() {
		// TODO Auto-generated method stub
		
	}

}
