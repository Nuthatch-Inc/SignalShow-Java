package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.gui.Borders;
import signals.gui.Function2DThumbnailGraphic;
import signals.gui.plot.FunctionTerm2DThumbnailGraphic;
import signals.gui.plot.ImageDisplayPanel;

class ImageOrientationWorkflowTest extends MathAuditSupport {
    private Borders previous;
    @BeforeEach void prepare() { previous = Core.get().borders; Core.get().borders = new Borders(); }
    @AfterEach void restore() { Core.get().borders = previous; }

    private static BufferedImage paint(int size, Consumer<Graphics2D> draw) {
        var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setClip(0, 0, size, size);
        try { draw.accept(g); } finally { g.dispose(); }
        return image;
    }

    private static class View extends ImageDisplayPanel {
        View() { super(new Dimension(256, 256)); }
        Raster pixels() { return imageMath.getScaledImage().getData(); }
        int tiles() {
            var scaled = imageMath.getScaledImage();
            return scaled.getNumXTiles() * scaled.getNumYTiles();
        }
        BufferedImage painted() { return ImageOrientationWorkflowTest.paint(256, imagePanel::paintComponent); }
    }

    @Test void aTwoByTwoSignalIsPaintedInOneTileWithAllFourQuadrantsIntact() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] values = {-3, -1, 1, 3};
            var view = new View();
            try {
                view.setIndices(2, 2, true);
                view.display(values);
                assertEquals(1, view.tiles());
                var display = view.pixels();
                var source = image(values, new double[4], 2, 2, true);
                var thumbnail = new Function2DThumbnailGraphic(source).getScaledImage(new Dimension(128, 128));
                assertEquals(1, thumbnail.getNumXTiles() * thumbnail.getNumYTiles());
                var icon = thumbnail.getData();
                for (int i = 0; i < 4; i++) {
                    int x = i % 2, y = i / 2;
                    assertEquals(85 * i, display.getSample(127 + x, 127 + y, 0));
                    assertEquals(85 * i, icon.getSample(127 * x, 127 * y, 0));
                }
            } finally { view.deconstruct(); }
        });
    }

    // In each group, two pairs are flat black or white. The last pair
    // alternates at the Nyquist frequency and should average to mid-gray.
    private static final double[] LEVELS = {-4, -4, 0, 0, 4, 4, -4, 4};

    @ParameterizedTest @CsvSource({"true,false", "false,false", "true,true", "false,true"})
    void transposedImagesFitTheSameCanvasWithTheSameContrast(boolean centered, boolean rgb) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var view = new View();
            try {
                for (int n : new int[]{512, 256, 64}) {
                    var landscape = display(view, n, n / 4, centered, rgb);
                    var portrait = display(view, n / 4, n, centered, rgb);
                    for (int k = 0; k < 256; k++) {
                        int offset = centered ? 96 : 0;
                        int other = centered ? 96 : 192;
                        assertEquals(landscape.getRGB(k, other + 32), portrait.getRGB(offset + 32, k));
                    }
                }
            } finally { view.deconstruct(); }
        });
    }

    private static BufferedImage display(View view, int w, int h, boolean centered, boolean rgb) {
        boolean tall = h > w;
        int length = Math.max(w, h);
        double[] red = new double[w * h], green = red.clone(), blue = red.clone();
        for (int i = 0; i < red.length; i++) {
            double level = LEVELS[(tall ? i / w : i % w) % 8];
            red[i] = level;
            green[i] = -level;
            blue[i] = level / 2;
        }
        var original = red.clone();
        view.setIndices(w, h, centered);
        if (rgb) view.display(red, green, blue);
        else view.display(red);
        Raster raster = view.pixels();
        int x = centered && tall ? 96 : 0;
        int y = tall ? 0 : centered ? 96 : 192;
        assertEquals(new Rectangle(x, y, tall ? 64 : 256, tall ? 256 : 64), raster.getBounds());
        for (int k = 0; k < 256; k++) {
            int i = k * length / 256 % 8;
            double expected = length == 512 ? (LEVELS[i] + LEVELS[i + 1]) / 2 : LEVELS[i];
            int col = x + (tall ? 32 : k), row = y + (tall ? k : 32);
            assertEquals((int)(255 * (4 + expected) / 8), raster.getSample(col, row, 0));
            if (rgb) {
                assertEquals((int)(255 * (4 - expected) / 8), raster.getSample(col, row, 1));
                assertEquals((int)(255 * (4 + expected / 2) / 8), raster.getSample(col, row, 2));
            }
        }
        assertArrayEquals(original, red);
        return view.painted();
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void signalAndExpressionThumbnailsShowTheActualEdgeValues(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int w : new int[]{32, 47, 128}) for (boolean invert : new boolean[]{false, true}) {
                int h = w == 47 ? 95 : w / 2;
                // A negative-only field exposes the same error as a positive
                // one, with a white border in place of a black border.
                var source = new double[w * h];
                Arrays.fill(source, invert ? -4 : 4);
                for (int row = h / 4; row < 3 * h / 4; row++) {
                    Arrays.fill(source, row * w + w / 4, row * w + 3 * w / 4, invert ? -2 : 2);
                }
                var image = image(source, new double[source.length], w, h, centered);
                var signal = new Function2DThumbnailGraphic(image);
                var term = new FunctionTerm2DThumbnailGraphic(image.getPartA().getTermsList().getFirst(), w, h, centered);
                for (var graphic : List.of(signal, term)) {
                    var bounds = graphic.getScaledImage(new Dimension(128, 128)).getBounds();
                    var rendered = paint(128, graphic::paintSmallGraphic);
                    int edge = invert ? 0 : 255;
                    int cx = bounds.x + bounds.width / 2, cy = bounds.y + bounds.height / 2;
                    assertEquals(255 - edge, rendered.getRGB(cx, cy) & 255);
                    for (int i = 0; i < bounds.width; i++) {
                        assertEquals(edge, rendered.getRGB(bounds.x + i, bounds.y) & 255);
                        assertEquals(edge, rendered.getRGB(bounds.x + i, bounds.y + bounds.height - 1) & 255);
                    }
                    for (int i = 0; i < bounds.height; i++) {
                        assertEquals(edge, rendered.getRGB(bounds.x, bounds.y + i) & 255);
                        assertEquals(edge, rendered.getRGB(bounds.x + bounds.width - 1, bounds.y + i) & 255);
                    }
                }
                assertArrayEquals(source, image.getReal());
            }
        });
    }
}
