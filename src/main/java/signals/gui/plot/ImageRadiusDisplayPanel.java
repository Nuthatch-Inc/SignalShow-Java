package signals.gui.plot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** Color the spectrum by the cutoff band of each visible frequency bin. */
@SuppressWarnings("serial")
public class ImageRadiusDisplayPanel extends FrequencySpectrumPanel {
    private static final int HIGH = new Color(255, 0, 0, 50).getRGB();
    private static final int MID = new Color(0, 255, 0, 50).getRGB();
    private static final int LOW = new Color(0, 0, 255, 50).getRGB();

    private double innerRadius, outerRadius;
    private BufferedImage bands;

    public ImageRadiusDisplayPanel(Dimension displayDimension, double[] magnitude) {
        super(displayDimension, magnitude, logBrightness(magnitude));
    }

    public double getOuterRadius() { return outerRadius; }
    public double getInnerRadius() { return innerRadius; }

    public void setOuterRadius(double outerRadius) {
        this.outerRadius = outerRadius;
        bands = null;
        repaint();
    }

    public void setInnerRadius(double innerRadius) {
        this.innerRadius = innerRadius;
        bands = null;
        repaint();
    }

    @Override protected void previewSizeChanged() {
        bands = null;
        super.previewSizeChanged();
    }

    @Override public void createImageAxesPanel() {
        imageAxesPanel = new RadiusImageAxesPanel();
    }

    public class RadiusImageAxesPanel extends ImageAxesPanel {
        @Override public void paintComponent(Graphics g) {
            super.paintComponent(g);
            drawRadii((Graphics2D) g);
        }

        public void drawRadii(Graphics2D g) {
            if (peaks == null) return;
            if (bands == null) bands = colorBands();
            g.drawImage(bands, peaks.left(), peaks.top(), null);
        }

        private BufferedImage colorBands() {
            // Match the inclusive sampled disks used in the reconstruction. A
            // geometric outline through a peak can hide its color at a cutoff.
            var overlay = new BufferedImage(peaks.width(), peaks.height(), BufferedImage.TYPE_INT_ARGB);
            int[] pixels = ((DataBufferInt) overlay.getRaster().getDataBuffer()).getData();
            for (int i = 0; i < pixels.length; i++) {
                int bin = peaks.bins()[i];
                double x = bin % x_dimension - x_dimension / 2;
                double y = y_dimension - 1 - bin / x_dimension - y_dimension / 2;
                double radius = Math.sqrt(x*x + y*y);
                pixels[i] = radius <= innerRadius ? LOW : radius <= outerRadius ? MID : HIGH;
            }
            return overlay;
        }
    }
}
