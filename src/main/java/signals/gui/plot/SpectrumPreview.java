package signals.gui.plot;

import java.util.Arrays;

/** One choice of frequency bin per display pixel, shared by all four FFT components. */
final class SpectrumPreview {
    private final double[] magnitude;
    private final boolean preferDcOnTie;
    private ImageSampleGrid previousGrid;
    private Pixels previous;

    SpectrumPreview(double[] magnitude) {
        this(magnitude, false);
    }

    static SpectrumPreview forDemo(double[] magnitude) {
        return new SpectrumPreview(magnitude, true);
    }

    private SpectrumPreview(double[] magnitude, boolean preferDcOnTie) {
        this.magnitude = magnitude;
        this.preferDcOnTie = preferDcOnTie;
    }

    Pixels fit(ImageSampleGrid grid) {
        if (grid.equals(previousGrid)) return previous;
        int width = (int)Math.round(grid.columns() * grid.xScale());
        int height = (int)Math.round(grid.rows() * grid.yScale());
        int left = (int)grid.left(), top = (int)grid.bottom() - height;
        int[] bins = new int[width * height];
        if (width >= grid.columns() && height >= grid.rows()) {
            // Paint the very same cells the cursor can select, including edge ties.
            int[] columns = new int[width];
            for (int x = 0; x < width; x++) columns[x] = grid.columnAt(left + x) - grid.origin() - grid.firstX();
            for (int y = 0; y < height; y++) {
                int row = grid.rows() - 1 - (grid.rowAt(top + y) - grid.origin() - grid.firstY());
                for (int x = 0; x < width; x++) bins[y * width + x] = row * grid.columns() + columns[x];
            }
        } else {
            // Project each bin's center once. Exact ties retain the first bin in
            // top-to-bottom, left-to-right order, even for real versus imaginary peaks.
            Arrays.fill(bins, -1);
            int[] columns = new int[grid.columns()];
            for (int x = 0; x < columns.length; x++) columns[x] = pixel(x, width, grid.columns());
            if (preferDcOnTie) {
                // A demo can isolate DC with a sub-bin cutoff. Seed just its
                // pixel, so any stronger frequency will still replace it.
                int dcX = -grid.firstX(), dcRow = grid.rows() - 1 + grid.firstY();
                bins[pixel(dcRow, height, grid.rows()) * width + columns[dcX]] = dcRow * grid.columns() + dcX;
            }
            for (int row = 0; row < grid.rows(); row++) {
                int start = pixel(row, height, grid.rows()) * width;
                for (int x = 0; x < columns.length; x++) {
                    int source = row * columns.length + x;
                    int pixel = start + columns[x];
                    if (bins[pixel] < 0 || magnitude[source] > magnitude[bins[pixel]]) bins[pixel] = source;
                }
            }
        }
        previous = new Pixels(left, top, width, height, bins);
        previousGrid = grid;
        return previous;
    }

    private static int pixel(int bin, int pixels, int count) {
        return (int)((2L * bin + 1) * pixels / (2L * count));
    }

    record Pixels(int left, int top, int width, int height, int[] bins) {
        double[] sample(double[] channel) {
            double[] values = new double[bins.length];
            for (int i = 0; i < bins.length; i++) values[i] = channel[bins[i]];
            return values;
        }

        int binAt(int x, int y) {
            if (x < left || x >= left + width || y < top || y >= top + height) return -1;
            return bins[(y - top) * width + x - left];
        }
    }
}
