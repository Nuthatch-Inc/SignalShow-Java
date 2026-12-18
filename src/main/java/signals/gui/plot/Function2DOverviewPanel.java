package signals.gui.plot;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.lang.ref.WeakReference;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;

import signals.core.Core;
import signals.core.Function;
import signals.core.SourceData2D;
import signals.core.Constants.Part;
import signals.gui.IconCache;

/**
 * This panel shows four plots - real, imaginary, magnitude, 
 * and phase. When a plot is clicked, A larger version is shown
 * with a full plot toolbar. 
 * @author Juliet
 *
 */
@SuppressWarnings("serial")
public class Function2DOverviewPanel extends FunctionOverviewPanel {

	public Function2DOverviewPanel() {
		super();
	}

	private WeakReference<Function> input;
	private long revision;
	private boolean spectrum;

	public Function2DOverviewPanel(Function function) {
		super(function);
	}

	public Function2DOverviewPanel(Function input, Function image, boolean spectrum) {
		this();
		// A linked calculation may release its intermediate image while the FFT stays open.
		this.input = new WeakReference<>(input);
		this.revision = input.getID();
		this.spectrum = spectrum;
		setFunction(image);
	}

	public boolean isCurrent(Function source, boolean spectrum) {
		return input != null && input.refersTo(source) && revision == source.getID()
				&& this.spectrum == spectrum && function != null;
	}

	@Override public void deconstruct() {
		input = null;
		super.deconstruct();
	}

	public class PopinImage extends ImageCursorPanel {

		public PopinImage(Dimension size) {
			super(size);
			showToolBar();
		}

		public void showToolBar() {

			super.showToolBar();
			addCursorButton(new AbstractAction("", IconCache.getIcon("/plotIcons/popin.png")) {
				@Override public void actionPerformed(ActionEvent e) { updatePlots(); }
			}, "Return to four plots");
		}

	} //end inner class popinImage

	@Override
	public void setupPlots() {

		plots = new ImageCursorPanel[4]; 

		//add plots
		for( int i=0; i < parts.length; i++ ) {

			var panel = new ImageCursorPanel(thumbSize);
			panel.graphic.setLayout(new FlowLayout(FlowLayout.CENTER, 2, 5));
			panel.graphic.fitPreviewToEditor(96);
			plots[i] = panel;

		}

		var enlarged = new PopinImage(new Dimension(400, 400));
		enlarged.graphic.fitPreviewToEditor();
		largePlotPanel = enlarged;

	}

	@Override
	public void setLargePlot(Part part) {

		showPart((ImageCursorPanel)largePlotPanel, part, preview());
		largePlotPanel.setBorder( BorderFactory.createCompoundBorder(Core.getBorders().getBuffer(), 
				Core.getBorders().getUnselectedFrameTransparent()));
	}

	@Override
	public void refreshSmallPlots() {

		var preview = preview();
		int titleHeight = 0;
		for (int i = 0; i < parts.length; i++) {
			var panel = (ImageCursorPanel)plots[i];
			panel.removeAll();
			showPart(panel, parts[i], preview);
			titleHeight = Math.max(titleHeight, panel.titleBar.getPreferredSize().height);
		}
		// The magnitude and phase controls need extra height. Leave the same grid for all four.
		for (var plot : plots) {
			var size = plot.titleBar.getPreferredSize();
			plot.titleBar.setPreferredSize(new Dimension(size.width, titleHeight));
		}
	}

	private SpectrumPreview preview() {
		return spectrum ? new SpectrumPreview(function.getMagnitude()) : null;
	}

	private void showPart(ImageCursorPanel panel, Part part, SpectrumPreview preview) {
		panel.graphic.setSpectrum(preview);
		panel.setImage(new SourceData2D(function, part));
	}

	@Override
	public Dimension getThumbSize() {

		return new Dimension( 175, 175 ); 
	}


}
