package signals.gui.plot;

import static org.junit.jupiter.api.Assertions.*;
import java.util.BitSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SpectrumPreviewTest {
    @ParameterizedTest @CsvSource({"true,8,56,2,1", "false,64,112,0,3"})
    void onlyDemosPreferDcAndOnlyOnExactTies(boolean centered, int first, int dc, int x, int y) {
        var grid = ImageSampleGrid.fitSpectrum(16, 8, centered, 4);
        double[] magnitude = new double[16 * 8];
        java.util.Arrays.fill(magnitude, 1);
        assertEquals(first, new SpectrumPreview(magnitude).fit(grid).binAt(x, y));
        assertEquals(dc, SpectrumPreview.forDemo(magnitude).fit(grid).binAt(x, y));
        magnitude[first + 1] = Math.nextUp(1.);
        assertEquals(first + 1, SpectrumPreview.forDemo(magnitude).fit(grid).binAt(x, y));
    }

    @ParameterizedTest
    @CsvSource({"338,291,338", "146,159,159", "278,184,279", "95,1,102", "1,95,124", "8,17,175"})
    void eachBinGetsAPixelWhenAllBinsFit(int width, int height, int side) {
        for (boolean centered : new boolean[]{true, false}) {
            var grid = ImageSampleGrid.fitSpectrum(width, height, centered, side);
            var map = new SpectrumPreview(new double[width * height]).fit(grid);
            var seen = new BitSet(width * height);
            for (int y = map.top(); y < map.top() + map.height(); y++) {
                for (int x = map.left(); x < map.left() + map.width(); x++) {
                    int bin = map.binAt(x, y);
                    seen.set(bin);
                    int column = grid.columnAt(x) - grid.origin() - grid.firstX();
                    int row = grid.rowAt(y) - grid.origin() - grid.firstY();
                    assertEquals((height - 1 - row) * width + column, bin);
                }
            }
            assertEquals(width * height, seen.cardinality());
            assertEquals(-1, map.binAt(map.left() - 1, map.top()));
            assertEquals(-1, map.binAt(map.left(), map.top() + map.height()));
        }
    }

    @ParameterizedTest
    @CsvSource({"512,256,175", "255,511,400", "1024,512,124", "513,1,96", "1,513,102"})
    void theStrongestBinIsChosenByOriginalMagnitude(int width, int height, int side) {
        double[] magnitude = new double[width * height];
        for (int i = 0; i < magnitude.length; i++) magnitude[i] = Math.abs(Math.sin(i * .7));
        for (boolean centered : new boolean[]{true, false}) {
            var grid = ImageSampleGrid.fitSpectrum(width, height, centered, side);
            var view = new SpectrumPreview(magnitude);
            var map = view.fit(grid);
            assertSame(map, view.fit(grid));
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    int x = map.left() + (int)((col + .5) * map.width() / width);
                    int y = map.top() + (int)((row + .5) * map.height() / height);
                    int winner = map.binAt(x, y);
                    assertTrue(magnitude[winner] >= magnitude[row * width + col]);
                }
            }
        }
    }
}
