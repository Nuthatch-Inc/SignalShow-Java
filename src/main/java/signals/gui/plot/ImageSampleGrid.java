package signals.gui.plot;

import java.awt.Dimension;

/** The actual sample footprint, including the fitted margins in a rectangular image. */
public record ImageSampleGrid(int columns, int rows, int firstX, int firstY, int origin,
                              double xScale, double yScale, double left, double bottom) {
    static ImageSampleGrid fit(int w, int h, boolean centered, Dimension image, int width, int height) {
        var thumb = ImageDisplayMath.getThumbDimension(w, h, image);
        double spanX = (double)thumb.width * width / image.width;
        double spanY = (double)thumb.height * height / image.height;
        return new ImageSampleGrid(w, h, centered ? -w / 2 : 0, centered ? -h / 2 : 0,
                centered ? Math.max(w, h) / 2 : 0, spanX / w, spanY / h,
                centered ? (width - spanX) / 2 : 0,
                centered ? (height + spanY) / 2 : height);
    }

    public double pixelX(double x) { return left + (x - firstX + .5) * xScale - .5; }
    public double pixelY(double y) { return bottom - (y - firstY + .5) * yScale - .5; }

    // Cursor indices are counted from the lower left of the square display.
    int columnAt(int pixel) {
        int column = (int)Math.floor((pixel + .5 - left) / xScale);
        return origin + firstX + Math.clamp(column, 0, columns - 1);
    }

    int rowAt(int pixel) {
        int row = (int)Math.floor((bottom - pixel - .5) / yScale);
        return origin + firstY + Math.clamp(row, 0, rows - 1);
    }
}
