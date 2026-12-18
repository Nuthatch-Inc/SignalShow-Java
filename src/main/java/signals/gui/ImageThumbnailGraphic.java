package signals.gui;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import javax.media.jai.PlanarImage;
import javax.swing.UIManager;

/** Keep only the displayed pixels. A live JAI operation also retains its full-size source. */
public abstract class ImageThumbnailGraphic extends ThumbnailGraphic {
    private BufferedImage small, large;

    public static Dimension getSmallDimension() { return GUIDimensions.smallImageThumbnailDimension; }
    public static Dimension getLargeDimension() { return GUIDimensions.largeImageThumbnailDimension; }

    public abstract PlanarImage getScaledImage(Dimension size);

    private BufferedImage render(int width, int height) {
        var image = getScaledImage(new Dimension(width, height));
        var pixels = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = pixels.createGraphics();
        try {
            // Match DisplayJAI's background and preserve the scaled raster's own origin.
            g.setColor(UIManager.getColor("Panel.background"));
            g.fillRect(0, 0, width, height);
            g.drawRenderedImage(image, new AffineTransform());
        } finally {
            g.dispose();
        }
        return pixels;
    }

    @Override public void paintLargeGraphic(Graphics2D g) {
        if (dirtyLargeGraphic) {
            var size = getLargeDimension();
            large = render(size.width, size.height);
            dirtyLargeGraphic = false;
        }
        g.drawImage(large, 0, 0, null);
    }

    @Override public void paintSmallGraphic(Graphics2D g) {
        var size = getSmallDimension();
        paintGraphic(g, size.width, size.height);
    }

    @Override public void paintGraphic(Graphics2D g, int width, int height) {
        if (width <= 0 || height <= 0) return;
        if (dirtySmallGraphic || small.getWidth() != width || small.getHeight() != height) {
            small = render(width, height);
            dirtySmallGraphic = false;
        }
        g.drawImage(small, 0, 0, null);
    }
}
