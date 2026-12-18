package signals.gui.datagenerator;

import java.awt.geom.Rectangle2D;
import java.awt.BorderLayout;

import javax.swing.JTabbedPane;

import signals.core.Constants;
import signals.core.FunctionTerm1D;
import signals.functionterm.AnalyticFunctionTerm;
import signals.gui.plot.PlottingGraphics;
import signals.gui.plot.PlottingMath;

@SuppressWarnings("serial")
public class Noise1DFunctionTermEditor extends AnalyticFunctionTerm1DEditor {
	
	HistogramInteractivePlot histogramPlot; 
	DataPlot dataPlot; 
	
	public Noise1DFunctionTermEditor( GUIEventBroadcaster broadcaster,
			GUIEvent.Descriptor modifiedDescriptor, EditAnalyticFunctionTermPanel editor ) {
		
		super( broadcaster, modifiedDescriptor ); 
		
		histogramPlot = new HistogramInteractivePlot( broadcaster, modifiedDescriptor, editor );
		dataPlot = new DataPlot( broadcaster, modifiedDescriptor, editor );
		
		//layout
		JTabbedPane tabbedPane = new JTabbedPane(); 
		tabbedPane.setTabPlacement(JTabbedPane.LEFT);
		tabbedPane.addTab("Data" ,dataPlot ); 
		tabbedPane.addTab("Histogram", histogramPlot );
		setLayout(new BorderLayout());
		add(tabbedPane, BorderLayout.CENTER);
	}
	
	@Override
	public void setFunctionTerm(AnalyticFunctionTerm term) {
		
		histogramPlot.setFunctionTerm( term ); 
		dataPlot.setFunctionTerm( term ); 
		
	}

	@Override
	public void setIndices(double[] indices) {
	
		histogramPlot.setRawDimension( indices.length ); 
		dataPlot.setIndices( indices );
	}
	
	public class DataPlot extends NoiseInteractivePlot {

		public DataPlot(GUIEventBroadcaster broadcaster,
				GUIEvent.Descriptor modifiedDescriptor, EditAnalyticFunctionTermPanel editor) {
			super(broadcaster, modifiedDescriptor, editor, false);
			graphic = new DataPlotGraphic( null, null );
		}
		
		public void setBorder() {};
		
		public class DataPlotGraphic extends AnalyticInteractivePlotGraphic {

			public DataPlotGraphic(FunctionTerm1D currentFunction, double[] indices) {
				super(currentFunction, indices);
				setPlotStyle( Constants.PlotStyle.SCATTER );
			}
			
			@Override public void setExtrema() {
				indexExtrema[0] = indices[0];
				indexExtrema[1] = indices[indices.length-1];
				double[] range = PlottingMath.extrema(data);
				extrema = includeGuides(range[0], range[1]);
			}

			public void setLines() {

				int plotWidth = largePlottingMath.getWidth() + 2 * OFFSET;
				
				if( hasAmplitude ) {
					double plotAmplitude = largePlottingMath.mathToPlotY(center+amplitude);
					amplitudeLine = PlottingGraphics.xAxis( plotWidth, plotAmplitude, OFFSET ); 
					amplitudeBox = new Rectangle2D.Double( 0, plotAmplitude-3, plotWidth, 6 );
				}

				double plotCenter = 0; 
				
				if( hasCenter ) {
				
					plotCenter = largePlottingMath.mathToPlotY(center);
					centerLine = PlottingGraphics.xAxis( plotWidth, plotCenter, OFFSET );
					centerBox = new Rectangle2D.Double( 0, plotCenter-3, plotWidth, 6 );
				} 

			} //setlines
			
		} //end data plot subclass
		
	} //end data subclass
	
}
