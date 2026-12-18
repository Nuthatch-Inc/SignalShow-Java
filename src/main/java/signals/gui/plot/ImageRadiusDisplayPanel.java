package signals.gui.plot;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** Color the sampled spectrum by distance in bins from its DC sample. */
@SuppressWarnings("serial")
public class ImageRadiusDisplayPanel extends InteractiveImageGraphic {
    private static final Color HIGH = new Color(255, 0, 0, 50);
    private static final Color MID = new Color(0, 255, 0, 50);
    private static final Color LOW = new Color(0, 0, 255, 50);

    private Shape innerRadiusShape, outerRadiusShape;
    private Area lowFrequencyRegion, midFrequencyRegion, highFrequencyRegion;
    private Rectangle2D footprint;
    private double innerRadius, outerRadius;
    private boolean dirty = true;

    public ImageRadiusDisplayPanel(Dimension displayDimension) {
        super(displayDimension);
    }

    public double getOuterRadius() { return outerRadius; }
    public double getInnerRadius() { return innerRadius; }

    public void setOuterRadius(double outerRadius) {
        this.outerRadius = outerRadius;
        setDirty();
        repaint();
    }

    public void setInnerRadius(double innerRadius) {
        this.innerRadius = innerRadius;
        setDirty();
        repaint();
    }

    @Override public void setDirty() { dirty = true; }
    @Override protected void previewSizeChanged() { setDirty(); }

    @Override public void createImageAxesPanel() {
        imageAxesPanel = new RadiusImageAxesPanel();
    }

    private Shape ring(double radius) {
        // The grid reports pixel indices. Filled Java2D shapes use pixel edges.
        return new Ellipse2D.Double(sampleGrid.pixelX(-radius) + .5, sampleGrid.pixelY(radius) + .5,
                2 * radius * sampleGrid.xScale(), 2 * radius * sampleGrid.yScale());
    }

    public class RadiusImageAxesPanel extends ImageAxesPanel {
        @Override public void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (sampleGrid == null) return;
            var overlay = (Graphics2D) g.create();
            try {
                drawRadii(overlay);
            } finally {
                overlay.dispose();
            }
        }

        public void drawRadii(Graphics2D g) {
            if (dirty) createRadii();
            g.clip(footprint);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(HIGH);
            g.fill(highFrequencyRegion);
            g.setColor(MID);
            g.fill(midFrequencyRegion);
            g.setColor(LOW);
            g.fill(lowFrequencyRegion);
            g.setColor(Color.darkGray);
            g.draw(innerRadiusShape);
            g.draw(outerRadiusShape);
        }

        public void createRadii() {
            innerRadiusShape = ring(innerRadius);
            outerRadiusShape = ring(outerRadius);
            double width = sampleGrid.columns() * sampleGrid.xScale();
            double height = sampleGrid.rows() * sampleGrid.yScale();
            footprint = new Rectangle2D.Double(sampleGrid.left(), sampleGrid.bottom() - height, width, height);
            lowFrequencyRegion = new Area(innerRadiusShape);
            midFrequencyRegion = new Area(outerRadiusShape);
            highFrequencyRegion = new Area(footprint);
            highFrequencyRegion.subtract(midFrequencyRegion);
            midFrequencyRegion.subtract(lowFrequencyRegion);
            dirty = false;
        }
    }
}
