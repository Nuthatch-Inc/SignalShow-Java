package signals.gui.plot;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JScrollPane;

import signals.core.Constants;
import signals.core.Core;
import signals.core.Deconstructable;
import signals.core.Function;
import signals.core.Constants.Part;
import signals.gui.ResizablePane;

@SuppressWarnings("serial")
public abstract class FunctionOverviewPanel extends JPanel implements MouseListener, ResizablePane, Deconstructable {

	protected Part[] parts = { Part.REAL_PART, Part.IMAGINARY_PART, Part.MAGNITUDE, Part.PHASE };
	public static final int REAL = 0;
	public static final int IMAG = 1;
	public static final int MAG = 2;
	public static final int PHASE = 3;
	public static final String THUMBNAIL = "thumb";
	public static final String FULLSCREEN = "full";
	protected CardLayout cardlayout;
	protected int largeSelectedIndex;
	protected JTextArea equationArea;
	protected JPanel plotPanel;
	protected JPanel thumbnailPanel; 
	protected DisplayCursorPanel[] plots; 
	protected DisplayCursorPanel largePlotPanel; 
	
	//size of a single plot 
	protected Dimension thumbSize;
	
	Function function; 
	
	public FunctionOverviewPanel( Function function ) {
		
		this(); 
		setFunction( function ); 
	}

	public FunctionOverviewPanel() {
		super();
		
		thumbnailPanel = new JPanel(); 
		thumbnailPanel.setBorder(Core.getBorders().getBuffer());
		
		//panel containing all of the plots
		plotPanel = new JPanel(); 
		
		GridLayout glayout = new GridLayout( 2, 2 ); 
		glayout.setVgap(5); 
		glayout.setHgap(5);
		thumbnailPanel.setLayout( glayout );
		
		largeSelectedIndex = -1;
		
		thumbSize = getThumbSize(); 
		
		cardlayout = new CardLayout(); 
		plotPanel.setLayout( cardlayout );
		
		setupPlots(); 
		
		//add plots
		for( int i=0; i < parts.length; i++ ) {
			
			plots[i].setBorder( Core.getBorders().getUnselectedFrameTransparent() );
			plots[i].addMouseListener( this );
			configurePlotKeys(i);
			thumbnailPanel.add( plots[i] );
		}
		
		largePlotPanel.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
				.put(KeyStroke.getKeyStroke("ESCAPE"), "overview");
		largePlotPanel.getActionMap().put("overview", new AbstractAction() {
			@Override public void actionPerformed(ActionEvent event) { updatePlots(); }
		});

		plotPanel.add( thumbnailPanel, THUMBNAIL );
		plotPanel.add( largePlotPanel, FULLSCREEN );
		cardlayout.show( plotPanel, THUMBNAIL );
		
		setLayout( new BorderLayout() ); 
		add( createEquationArea(), BorderLayout.NORTH ); 
		add( plotPanel, BorderLayout.CENTER ); 
		
		
	}
	
	private void configurePlotKeys(int index) {
		var plot = plots[index];
		plot.setFocusable(true);
		plot.getAccessibleContext().setAccessibleName(Constants.partLabel(parts[index]) + " plot");
		plot.getAccessibleContext().setAccessibleDescription("Press Enter to expand the plot and Escape to return.");
		plot.addFocusListener(new FocusAdapter() {
			@Override public void focusGained(FocusEvent e) {
				plot.setBorder(Core.getBorders().getSelectedFrame());
			}
			@Override public void focusLost(FocusEvent e) {
				plot.setBorder(Core.getBorders().getUnselectedFrameTransparent());
			}
		});
		plot.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "expand");
		plot.getInputMap().put(KeyStroke.getKeyStroke("SPACE"), "expand");
		plot.getActionMap().put("expand", new AbstractAction() {
			@Override public void actionPerformed(ActionEvent e) { expand(index); }
		});
	}

	public void deconstruct() {
		// A Swing child can outlive the view that displayed it.
		// Release the source and display buffers before dropping the panels.
		if (plots != null) {
			for (var plot : plots) {
				plot.removeMouseListener(this);
				if (plot instanceof Deconstructable view) view.deconstruct();
			}
		}
		if (largePlotPanel instanceof Deconstructable view) view.deconstruct();
		function = null;
		largeSelectedIndex = -1;
		removeAll();
		cardlayout = null;
		equationArea = null;
		plotPanel = null;
		thumbnailPanel = null;
		plots = null;
		largePlotPanel = null;
	}
	
	public JComponent createEquationArea() {
		equationArea = new JTextArea();
		equationArea.setOpaque(false);
		equationArea.setEditable(false);
		equationArea.setLineWrap(true);
		equationArea.setWrapStyleWord(true);
		equationArea.setFont(Core.getDisplayOptions().getLabelFont());
		equationArea.getAccessibleContext().setAccessibleName("Equation");
		// Tab and Shift+Tab leave this read-only field. Arrow keys and
		// selection shortcuts still work for inspecting and copying terms.
		var focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
		for (int direction : new int[]{KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
				KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS}) {
			equationArea.setFocusTraversalKeys(direction, focus.getDefaultFocusTraversalKeys(direction));
		}

		// Constrain the viewport, leaving the full wrapped document reachable.
		var scroll = new JScrollPane(equationArea, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
			@Override public Dimension getPreferredSize() {
				var size = super.getPreferredSize();
				return new Dimension(size.width, Math.min(60, size.height));
			}
			@Override public Dimension getMaximumSize() {
				return new Dimension(Integer.MAX_VALUE, 60);
			}
		};
		scroll.setBorder(null);
		scroll.setOpaque(false);
		scroll.getViewport().setOpaque(false);
		// Wrapping becomes known after the viewport receives its first width.
		equationArea.addComponentListener(new ComponentAdapter() {
			@Override public void componentResized(ComponentEvent e) {
				if (scroll.getParent() != null) scroll.getParent().revalidate();
			}
		});
		return scroll;
	}

	private void showEquation(String text) {
		equationArea.setText(text);
		equationArea.setCaretPosition(0);
	}

	public abstract Dimension getThumbSize(); 
	
	public void refreshText( String newName ) {
		
		if ( function != null ) { 
			function.setDescriptor(newName);
			showEquation(function.getLongDescriptor());
			revalidate(); 
			repaint();
		}
	}
	
	public void setFunction( Function function ) {
		
		this.function = function;
		
		// Handle null function (e.g., when system hasn't generated output yet)
		if (function != null) {
			showEquation(function.getLongDescriptor());
			
			if( largeSelectedIndex != -1 ) {
				
				largePlotPanel.removeAll(); 
				setLargePlot(parts[largeSelectedIndex]); 
			}
			
			refreshSmallPlots();
			
			revalidate(); 
			repaint();
		} else {
			showEquation("No function available");
		}
	}
	
	
	public abstract void setupPlots(); 

	public FunctionOverviewPanel(LayoutManager layout) {
		super(layout);
	}

	public FunctionOverviewPanel(boolean isDoubleBuffered) {
		super(isDoubleBuffered);
	}

	public FunctionOverviewPanel(LayoutManager layout, boolean isDoubleBuffered) {
		super(layout, isDoubleBuffered);
	}

	public void sizeChanged() {
		if (plots == null) return;
		
		for( DisplayCursorPanel plot : plots ) {
			
			plot.sizeChanged();
		}
		
		if( largePlotPanel!= null ) largePlotPanel.sizeChanged(); 
	}

	public void mouseClicked(MouseEvent e) {}

	public void mouseEntered(MouseEvent e) {
		((JComponent) e.getSource()).setBorder( Core.getBorders().getSelectedFrame() );
	}

	public void mouseExited(MouseEvent e) {
		if (!e.getComponent().isFocusOwner())
			((JComponent)e.getSource()).setBorder(Core.getBorders().getUnselectedFrameTransparent());
	}

	public void showThumbnails() {
		
		cardlayout.show( plotPanel, THUMBNAIL );
		largeSelectedIndex = -1;
	}

	public void mouseReleased(MouseEvent e) {}
	
	public void mousePressed(MouseEvent e) {
		for (int i = 0; i < plots.length; i++) {
			if (e.getSource() == plots[i]) {
				expand(i);
				return;
			}
		}
	}

	private void expand(int index) {
		if (function == null || largeSelectedIndex != -1) return;
		largePlotPanel.removeAll();
		largeSelectedIndex = index;
		setLargePlot(parts[index]);
		largePlotPanel.setLogMagnitude(plots[index].isLogMagnitude());
		largePlotPanel.setPhaseUnwrapped(plots[index].isPhaseUnwrapped());
		largePlotPanel.setSquaredMagnitude(plots[index].isSquaredMagnitude());
		cardlayout.show(plotPanel, FULLSCREEN);
		largePlotPanel.focusCursorButton();
	}

	public abstract void setLargePlot( Part part ); 
	
	public abstract void refreshSmallPlots(); 

	public void updatePlots() {
		if (largeSelectedIndex == -1) return;
		var previous = plots[largeSelectedIndex];
		plots[largeSelectedIndex].setLogMagnitude(largePlotPanel.isLogMagnitude());
		plots[largeSelectedIndex].setSquaredMagnitude(largePlotPanel.isSquaredMagnitude());
		plots[largeSelectedIndex].setPhaseUnwrapped(largePlotPanel.isPhaseUnwrapped());
		showThumbnails();
		previous.requestFocusInWindow();
	}
}
