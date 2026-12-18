package signals.gui.plot;

import java.awt.Dimension;

import signals.operation.ArrayMath;

/** The frequency demos show a fixed spectrum with a changing filter or band overlay. */
@SuppressWarnings("serial")
public class FrequencySpectrumPanel extends ImageDisplayPanel {
    private final SpectrumPreview spectrum;
    private final boolean empty;
    private final double[] brightness;
    private double[] filter;
    SpectrumPreview.Pixels peaks;

    public FrequencySpectrumPanel(Dimension size, double[] magnitude, double[] brightness) {
        super(size);
        spectrum = SpectrumPreview.forDemo(magnitude);
        this.brightness = brightness;
        empty = magnitude[0] == 0 && ArrayMath.max(magnitude) == 0;
    }

    /** Limit the two demo displays to 240 dB below the strongest amplitude.
     * Absolute log values still label the Frequency Locations scale. */
    public static double[] logBrightness(double[] magnitude) {
        double peak = ArrayMath.max(magnitude);
        double[] levels = new double[magnitude.length];
        if (peak == 0) return levels;
        double floor = Math.log10(peak) - 12;
        for (int i = 0; i < levels.length; i++) {
            levels[i] = magnitude[i] == 0 ? floor : Math.max(floor, Math.log10(magnitude[i]));
        }
        return levels;
    }

    public void displayFilter(double[] gain) {
        // Output channel changes reuse the existing mask and brightness range.
        if (filter == gain && image != null) return;
        filter = gain;
        display();
    }

    @Override public void display() {
        render(true);
        super.display();
    }

    private void render(boolean autoscale) {
        if (autoscale && empty && filter == null) {
            // A flat range normally maps to mid-gray. Zero input has no peaks.
            imageMath.setMinValue(0);
            imageMath.setMaxValue(1);
            autoscale = false;
        }
        peaks = spectrum.fit(sampleGrid);
        image = imageMath.getPeakImage(peaks, brightness, filter, autoscale);
    }

    @Override protected boolean renderedAtPreviewSize() { return true; }

    @Override protected void previewSizeChanged() {
        if (image == null) return;
        render(false);
        imagePanel.set(image);
        imageAxesPanel.repaint();
    }
}
