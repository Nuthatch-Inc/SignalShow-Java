package signals.gui.plot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpinnerNumberModel;

import signals.core.Constants;
import signals.core.StringConversions;
import signals.core.Function;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.gui.ResizablePane;
import signals.operation.Histogram;

@SuppressWarnings("serial")
public class HistogramCursorPanel extends PlotCursorPanel implements ParameterUser, ResizablePane {

	int numBins;
	private Histogram.Axis axis;
	private final JPanel statistics = new JPanel(new GridLayout(0, 2, 8, 2));
	ParameterEditor numBinsEditor;
	double[] rawDataR, rawDataI;
	double[] rawExtrema;
	String descriptor;

	//means and stdevs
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

		if (hasToolBar) {
			statistics.removeAll();
			var real = Histogram.statistics(rawDataR);
			addStatistics("Real", "ᵣ", real, graphic.getDataSequences().get(0).getColor());
			if (hasImaginary) {
				var imaginary = Histogram.statistics(rawDataI);
				addStatistics("Imaginary", "ᵢ", imaginary, graphic.getDataSequences().get(1).getColor());
			}
			statistics.revalidate();
		}
		refreshTitleBar();
	}

	private void addStatistics(String channel, String part, Histogram.Statistics values, Color color) {
		addStatistic("μ" + part, channel + " mean", values.mean(), color);
		addStatistic("σ" + part, channel + " population standard deviation", values.deviation(), color);
	}

	private void addStatistic(String symbol, String name, double value, Color color) {
		var label = new JLabel();
		String full = name + " " + StringConversions.parameter(value);
		showReading(label, symbol + " " + reading(value), full);
		label.setForeground(color);
		label.getAccessibleContext().setAccessibleName(full);
		statistics.add(label);
	}

	public void refreshHistogram() {
		double previous = graphic.getCursorLocation();
		graphic.removeAll();

		axis = new Histogram.Axis(numBins, rawExtrema[0], rawExtrema[1]);
		indices = axis.lowerEdges();
		double[] histDataR = axis.counts(rawDataR);
		graphic.add( indices, histDataR, "Real Histogram{ " + descriptor + "}" );

		if( hasImaginary ) {

			double[] histDataI = axis.counts(rawDataI);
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
		return axis.index(value);
	}

	private double binCenter(int index) {
		return axis.center(index);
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
		selectBin(binAt(location));
	}

	private void selectBin(int index) {
		cursorIndex = index;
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
		if (cursorIndex > 0) selectBin(cursorIndex - 1);
	}

	@Override public void moveRight() {
		if (cursorIndex + 1 < numBins) selectBin(cursorIndex + 1);
	}

	public void showToolBar() {

		super.showToolBar();

		//create spinner for number of bins
		SpinnerNumberModel model = new SpinnerNumberModel( numBins, 2, 10000, 1);
		numBinsEditor = new ParameterEditor(3, model, NUM_BINS_INDEX, this);
		JLabel numBinsLabel = new JLabel( "Number of Bins: ");
		numBinsEditor.setLabel(numBinsLabel);
		numBinsEditor.restoreInvalidOnEnter();
		toolBar.add(numBinsLabel);
		toolBar.add(numBinsEditor);
		toolBar.add(Box.createHorizontalGlue());
		toolBar.add(statistics);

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
