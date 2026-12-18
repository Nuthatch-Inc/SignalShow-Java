package signals.gui.datagenerator;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager2;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;

import signals.core.Core;
import signals.core.Deconstructable;
import signals.core.Function;
import signals.gui.plot.Function2DOverviewPanel;
import signals.gui.plot.HistogramCursorPanel;
import signals.operation.Transforms;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public abstract class DataGeneratorToolBar extends JToolBar implements Deconstructable {

	protected ButtonGroup buttonGroup;
	JToggleButton plotButton;
	JToggleButton fftButton;
	JToggleButton histogramButton;
	protected ArrayList<JToggleButton> buttons;
	public static final String PLOT = "PLOT";
	public static final String FFT = "FFT";
	public static final String HISTOGRAM = "HISTOGRAM";
	protected String openTab;
	protected Component content;

	public DataGeneratorToolBar() {
		super();
		buttons = new ArrayList<JToggleButton>(); 
		setFloatable( false ); 
		buttonGroup = new ButtonGroup(); 
		addButtons(); 
		finalizeButtons(); 
		setBorder( BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8),
				BorderFactory.createMatteBorder(0, 0, 1, 0, Color.DARK_GRAY)));
	}

	@Override
	public void deconstruct() {
		// Native accessibility may outlive this toolbar. Release its view and actions.
		content = null;
		for (JToggleButton button : buttons) button.setAction(null);
	}

	public void setContent( Component c, String tab ) {
		
		Core.getGUI().setContent(c); 
		openTab = tab; 
		content = c; 
		setShowableState( openTab ); 
	
	}
	
	public void addButtons() {
		
	
		plotButton = new JToggleButton( new PlotAction() ); 
		fftButton = new JToggleButton( new PlotFFTAction() ); 
		histogramButton = new JToggleButton( new PlotHistogramAction() ); 
	
		buttons.add( plotButton); 
		buttons.add( fftButton); 
		buttons.add( histogramButton ); 
	
	}
	
	public abstract void setShowableState(String state); 
	public abstract String getPlotTitle(); 
	public abstract String getFFTTitle(); 
	public abstract String getHistogramTitle(); 

	public void finalizeButtons() {
		
		Font font = Core.getDisplayOptions().getLabelFont(); 
		
		for( JToggleButton button: buttons ) {
			
			buttonGroup.add(button); 
			button.setFont(font); 
			add( button ); 
		}
		
	}

	// If the last action would be clipped, give the text priority over
	// its decorative icon. Keep button order, shortcuts and actions intact.
	private int widthWithIcons;

	@Override public void doLayout() {
		boolean hadIcons = widthWithIcons == 0;
		if (getWidth() > 0 && buttons != null) {
			if (widthWithIcons == 0 && getPreferredSize().width > getWidth()) {
				widthWithIcons = getPreferredSize().width;
				for (var button : buttons) {
					if (button.getText() != null && !button.getText().isBlank()) button.setIcon(null);
				}
			} else if (widthWithIcons > 0 && getWidth() >= widthWithIcons) {
				widthWithIcons = 0;
				for (var button : buttons) {
					if (button.getAction() != null) button.setIcon((Icon)button.getAction().getValue(Action.SMALL_ICON));
				}
			}
		}
		// BoxLayout caches child dimensions until the next validation.
		if (hadIcons != (widthWithIcons == 0) && getLayout() instanceof LayoutManager2 layout) {
			layout.invalidateLayout(this);
		}
		super.doLayout();
	}

	public void selectButton(String buttonCode) {
        if (buttonCode.equals(PLOT)) {
            plotButton.setSelected(true);
            plot();
        } else if (buttonCode.equals(FFT)) {
            fftButton.setSelected(true);
            plotFFT();
        } else if (buttonCode.equals(HISTOGRAM)) {
            histogramButton.setSelected(true);
            plotHistogram();
        }
	}

	public abstract void plot();

	public abstract void plotFFT();

	/** Keep the current inspection, including its cursor and scale, on a repeated click. */
	protected void showImage(Function input, String tab) {
		showImage(input, tab, false);
	}

	protected void showImage(Function input, String tab, boolean inputIsSpectrum) {
		if (input == null) return;
		boolean transform = FFT.equals(tab);
		boolean spectrum = transform || inputIsSpectrum;
		if (tab.equals(openTab) && content instanceof Function2DOverviewPanel current
				&& current.isCurrent(input, spectrum)) return;
		Function image = transform ? Transforms.fft2D(input, false, Transforms.NORMALIZE_ROOT_N) : input;
		setContent(new Function2DOverviewPanel(input, image, spectrum), tab);
	}
	
	public abstract Function getFunction(); 

	public void plotHistogram() {
		
		HistogramCursorPanel plot = new HistogramCursorPanel(new Dimension( 500, 500 ));
		plot.showToolBar(); 
		plot.setPlot( getFunction() );
		setContent(plot, HISTOGRAM);
	
	}
	
	public class PlotAction extends AbstractAction {

		public PlotAction() {

			super(getPlotTitle(), ResourceLoader.createImageIcon("/guiIcons/plotFunction.png"));
			putValue( ACCELERATOR_KEY, 
					KeyStroke.getKeyStroke( KeyEvent.VK_P, ActionEvent.CTRL_MASK ) );
		}

		public void actionPerformed(ActionEvent e) {

			plot(); 

		}

	}
	
	public class PlotFFTAction extends AbstractAction {

		public PlotFFTAction() {

			super(getFFTTitle(), ResourceLoader.createImageIcon("/guiIcons/plotFFT.png"));
			putValue( ACCELERATOR_KEY, 
					KeyStroke.getKeyStroke( KeyEvent.VK_T, ActionEvent.CTRL_MASK ) );
		}

		public void actionPerformed(ActionEvent e) {

			plotFFT(); 

		}

	}
	
	public class PlotHistogramAction extends AbstractAction {

		public PlotHistogramAction() {

			super(getHistogramTitle(), ResourceLoader.createImageIcon("/guiIcons/plotHistogram.png"));
			putValue( ACCELERATOR_KEY, 
					KeyStroke.getKeyStroke( KeyEvent.VK_H, ActionEvent.CTRL_MASK ) );
		}

		public void actionPerformed(ActionEvent e) {

			plotHistogram(); 

		}

	}

}
