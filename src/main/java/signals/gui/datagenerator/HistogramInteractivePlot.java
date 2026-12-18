package signals.gui.datagenerator;

import java.awt.geom.Rectangle2D;

import signals.core.Constants;
import signals.core.FunctionTerm1D;
import signals.functionterm.NoiseFunctionTerm1D;
import signals.gui.datagenerator.EditAnalyticFunctionTermPanel;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.datagenerator.GUIEvent.Descriptor;
import signals.gui.plot.PlottingGraphics;
import signals.gui.plot.PlottingMath;
import signals.operation.Histogram;

@SuppressWarnings("serial")
public class HistogramInteractivePlot extends NoiseInteractivePlot {

	@Override
	public void GUIEventOccurred(GUIEvent e) {
		//ignore GUI events
	}

	public HistogramInteractivePlot(GUIEventBroadcaster broadcaster,
			Descriptor modifiedDescriptor, EditAnalyticFunctionTermPanel editor) {
		super(broadcaster, modifiedDescriptor, editor, true);
		graphic = new HistogramPlotGraphic( null, null );
	}

	public void setRawDimension(int rawDimension) {
		
		((HistogramPlotGraphic)graphic).setRawDimension( rawDimension );
	}
	
	public void setBorder() {};
	
	public class HistogramPlotGraphic extends AnalyticInteractivePlotGraphic {
		
		public static final int NUM_BINS = 32;
		
		int rawDimension;  

		public HistogramPlotGraphic(FunctionTerm1D currentFunction, double[] indices) {
			super(currentFunction, indices);
			setPlotStyle( Constants.PlotStyle.HISTOGRAM );
		}

		public void createTicksX() {
			
			largePlottingMath.createTicksX();
		}
		
		/**
		 * @param rawIndices the rawIndices to set
		 */
		public void setRawDimension(int rawDimension) {
			this.rawDimension = rawDimension;
			setDirty(); 
			repaint();
		}

		private double lastEdge;

		@Override public void createData() {
			var noise = (NoiseFunctionTerm1D)function;
			double[] samples = noise.create(rawDimension);
			double[] range = PlottingMath.extrema(samples);
			if (noise.isIntegerDefined()) {
				int low = (int)range[0], high = (int)range[1];
				data = Histogram.integerHistogram(samples, low, high);
				indices = Histogram.integerBinIndices(low, high);
				// Center the bar on the count, including a single bar at zero.
				for (int k = 0; k < indices.length; k++) indices[k] -= .5;
				lastEdge = high + .5;
			} else {
				if (range[0] == range[1]) {
					range[0] -= .5;
					range[1] += .5;
				}
				data = Histogram.histogram(samples, NUM_BINS, range[0], range[1]);
				indices = Histogram.binIndices(NUM_BINS, range[0], range[1]);
				lastEdge = range[1];
			}
		}

		@Override public void setExtrema() {
			indexExtrema = includeGuides(indices[0], lastEdge);
			double tallest = Math.max(1, PlottingMath.extrema(data)[1]);
			extrema = new double[]{-.05 * tallest, 1.05 * tallest};
		}

		public void setLines() {

			int plotHeight = largePlottingMath.getHeight() + 2 * OFFSET;
			
			if( hasAmplitude ) {
				double plotAmplitude = largePlottingMath.mathToPlotX(center+amplitude);
				amplitudeLine = PlottingGraphics.yAxis( plotHeight, plotAmplitude, OFFSET ); 
				amplitudeBox = new Rectangle2D.Double( plotAmplitude-3, 0, 6, plotHeight );
			}

			double plotCenter = 0; 
			
			if( hasCenter ) {
			
				plotCenter = largePlottingMath.mathToPlotX(center);
				centerLine = PlottingGraphics.yAxis( plotHeight, plotCenter, OFFSET );
				centerBox = new Rectangle2D.Double( plotCenter-3, 0, 6, plotHeight );
			} 

		} //setLines
		
	}//end histogram plot graphic subclass

}
