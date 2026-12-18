package signals.gui.plot;

import java.awt.Color;
import java.awt.Dimension;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.SpinnerNumberModel;

import signals.core.Constants;
import signals.core.StringConversions;
import signals.core.Function;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.gui.ResizablePane;
import signals.operation.ArrayMath;
import signals.operation.Histogram;

@SuppressWarnings("serial")
public class HistogramCursorPanel extends PlotCursorPanel implements ParameterUser, ResizablePane {

	int numBins;
	double increment; 
	ParameterEditor numBinsEditor; 
	double[] rawDataR, rawDataI;  
	double[] rawExtrema; 
	String descriptor; 

	//means and stdevs
	double meanR, meanI, stdevR, stdevI; 

	boolean hasImaginary; 

	public static final int NUM_BINS_INDEX = 0; 

	public HistogramCursorPanel(Dimension plotSize) {
		super(plotSize);
		numBins = 30; 
		graphic.setDefaultPlotStyle( Constants.PlotStyle.HISTOGRAM );
		graphic.indexedXAxis = false; // Bins contain sample values, not array indices.
	}

	@Override public void deconstruct() {
		rawDataR = rawDataI = null;
		super.deconstruct();
	}

	public void setPlot( Function function ) {

		rawDataR = function.getReal();
		rawDataI = function.getImaginary();
		descriptor = function.getCompactDescriptor();

		double[] rawExtremaI = PlottingMath.extrema(rawDataI); 
		hasImaginary = false;
		for (double value : rawDataI) {
			if (value != 0) {
				hasImaginary = true;
				break;
			}
		}
		if( hasImaginary ) rawExtrema = PlottingMath.extrema(rawDataR, rawExtremaI);
		else rawExtrema = PlottingMath.extrema(rawDataR);
		// A constant function still needs a visible bar and a nonzero bin width.
		if (rawExtrema[0] == rawExtrema[1]) {
			double value = rawExtrema[0];
			double pad = value == 0 ? .5 : Math.max(1e-290, Math.abs(value) / 2);
			rawExtrema[0] = Math.max(-Double.MAX_VALUE, value - pad);
			rawExtrema[1] = Math.min(Double.MAX_VALUE, value + pad);
		}

		refreshHistogram(); 

		if( hasToolBar ) { 
			
			Color realColor = graphic.getDataSequences().get(0).getColor(); 
			meanR = ArrayMath.mean(rawDataR);
			stdevR = ArrayMath.stdev(rawDataR);
			JLabel rmlabel = new JLabel( "    \u03BC\u1D63: " + reading(meanR) );
			rmlabel.setForeground(realColor); 
			toolBar.add( rmlabel ); 
			JLabel rsdlabel = new JLabel( "    \u03C3\u1D63: " + reading(stdevR) );
			rsdlabel.setForeground(realColor); 
			toolBar.add( rsdlabel ); 		
			toolBar.add( Box.createHorizontalGlue()); 

			if( hasImaginary ) {

				Color imagColor = graphic.getDataSequences().get(1).getColor(); 
				meanI = ArrayMath.mean(rawDataI);
				stdevI = ArrayMath.stdev(rawDataI); 
				JLabel imlabel = new JLabel( "    \u03BC\u1D62: " + reading(meanI) );
				imlabel.setForeground(imagColor);
				toolBar.add( imlabel ); 
				JLabel isdlabel = new JLabel( "    \u03C3\u1D62: " + reading(stdevI) );
				isdlabel.setForeground(imagColor);
				toolBar.add( isdlabel );
				toolBar.add( Box.createHorizontalGlue()); 

			} 
		}
		
		refreshTitleBar(); 
	}

	public void refreshHistogram() {
		double previous = graphic.getCursorLocation();
		graphic.removeAll();

		indices = Histogram.binIndices(numBins, rawExtrema[0], rawExtrema[1]);		
		increment = (rawExtrema[1]-rawExtrema[0])/(double)numBins;

		double[] histDataR = Histogram.histogram( rawDataR, numBins, rawExtrema[0], rawExtrema[1] ); 
		graphic.add( indices, histDataR, "Real Histogram{ " + descriptor + "}" );
		
		if( hasImaginary ) {

			double[] histDataI = Histogram.histogram( rawDataI, numBins, rawExtrema[0], rawExtrema[1] );
			graphic.add( indices, histDataI, "Imaginary Histogram{ " + descriptor + "}" );
		}

		if (cursorModeOn) {
			// Select the new bin containing the previous cursor, even when
			// the old index lies beyond the end of the shorter array.
			cursorIndex = binAt(previous);
			graphic.setCursorLocation(binCenter(cursorIndex));
			graphic.setCursorOn(true);
		}
		refreshTitleBar();
	}

	private int binAt(double value) {
		double position = numBins * (value - rawExtrema[0]) / (rawExtrema[1] - rawExtrema[0]);
		return Math.clamp((int)position, 0, numBins - 1);
	}

	private double binCenter(int index) {
		return indices[index] + increment / 2;
	}

	@Override public void setCursorLabels() {
		double low = indices[cursorIndex];
		boolean last = cursorIndex == numBins - 1;
		double high = last ? rawExtrema[1] : indices[cursorIndex + 1];
		String end = last ? "]" : ")";
		int i = 0;
		for (var sequence : graphic.getDataSequences()) {
			String start = sequence.getName() + ": (bin[";
			String rest = end + ", " + reading(sequence.yData[cursorIndex]) + ")";
			showReading(labels.get(i++), start + reading(low) + " : " + reading(high) + rest,
					start + StringConversions.parameter(low) + " : " + StringConversions.parameter(high) + rest);
		}
	}

	@Override public void setCursorLocation(double location) {
		cursorIndex = binAt(location);
		graphic.setCursorLocation(binCenter(cursorIndex));
		setCursorLabels();
	}

	@Override public void cursorActionCode() {
		if (indices == null || indices.length == 0) return;
		graphic.addMouseListeners();
		graphic.setCursorOn(true);
		cursorModeOn = true;
		leftAction.setEnabled(true);
		rightAction.setEnabled(true);
		setCursorLocation(rawExtrema[0] / 2 + rawExtrema[1] / 2);
	}

	@Override public void moveLeft() {
		if (cursorIndex > 0) setCursorLocation(binCenter(cursorIndex - 1));
	}

	@Override public void moveRight() {
		if (cursorIndex + 1 < numBins) setCursorLocation(binCenter(cursorIndex + 1));
	}

	public void showToolBar() {

		super.showToolBar(); 

		//create spinner for number of bins
		SpinnerNumberModel model = new SpinnerNumberModel( numBins, 2, 10000, 1); 
		numBinsEditor = new ParameterEditor(3, model, NUM_BINS_INDEX, this); 
		JLabel numBinsLabel = new JLabel( "Number of Bins: "); 
		numBinsEditor.setLabel(numBinsLabel);
		toolBar.add(numBinsLabel);
		toolBar.add(numBinsEditor);
		toolBar.add( Box.createHorizontalGlue() ); 

	}

	public void parameterChanged(int index, String newVal) {
		if (rawDataR == null) return;

		int newNumBins = Integer.parseInt(newVal); 

		if( newNumBins > 1 ) {

			numBins = newNumBins; 
			refreshHistogram();
		}

	}

}
