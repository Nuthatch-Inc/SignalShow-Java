package signals.io;

import static org.junit.jupiter.api.Assertions.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TextImportTest {
    @TempDir Path directory;
    private File file(String text) throws IOException {
        return Files.writeString(directory.resolve("samples.txt"), text).toFile();
    }

    @ParameterizedTest @ValueSource(ints = {1, 2, 3, 5, 6, 7, 8, 95, 1024, 1025, 131071})
    void singleLineCurvesKeepEveryReadingAndTheHistoricalCenter(int count) throws IOException {
        StringBuilder line = new StringBuilder();
        int padded = 1;
        while (padded < count) padded *= 2;
        double[] expected = new double[padded];
        for (int i = 0; i < count; i++) {
            expected[(padded - count) / 2 + i] = ((i % 13) - 6) / 8.;
            if (i > 0) line.append(' ');
            line.append(expected[(padded - count) / 2 + i]);
        }
        assertArrayEquals(expected, TextImport.read1D(file(line.toString())));
    }

    @Test void chunkBoundariesAndWhitespaceDoNotSplitNumbers() throws IOException {
        var input = file("\ufeff" + " ".repeat(8188) + "-2.25e-2\t+4\u2003.5\r\n 2.3");
        assertArrayEquals(new double[]{-.0225, 4, .5, 2.3}, TextImport.read1D(input));
    }

    @Test void localizedDataAndPortableDecimalsAreReadable() throws IOException {
        var format = Locale.Category.FORMAT;
        Locale before = Locale.getDefault(format);
        try {
            Locale.setDefault(format, Locale.US);
            assertArrayEquals(new double[]{1234, -2345.5}, TextImport.read1D(file("1,234 -2,345.5")));
            Locale.setDefault(format, Locale.GERMANY);
            assertArrayEquals(new double[]{1.5, -.002, 2.75, 4}, TextImport.read1D(file("1,5 -2,0e-3 2.75 +4")));
            assertArrayEquals(new double[]{1234, 1250, -.125, 1234.5},
                    TextImport.read1D(file("1.234 +1,25e+3 -0.125 1.234,5")));
            assertArrayEquals(new double[]{1.0e7, -1.2e3, 1.234e3, -1.2e-3, 1234567, -123450, 0.125, 12.3456},
                    TextImport.read1D(file("1.0E7 -1.2e+3 +1.234e3 -1.2E-3 1.234.567 -1.234,5e+2 0.125 12.3456")));
            var invalid = file("+-1,25");
            assertThrows(IOException.class, () -> TextImport.read1D(invalid));
        } finally {
            Locale.setDefault(format, before);
        }
    }

    @ParameterizedTest @ValueSource(strings = {"", "  \t\n", "1 2 mistake 3", "1 2 NaN", "1 Infinity",
            "1 -Infinity", "1 1e999", "1D 5 true\nname\n1 2 3", "1 2 7.3b", "1 2 0x1p2", "1 2 1f"})
    void blankAndMalformedCurvesGiveAnActionableExplanation(String text) throws IOException {
        var input = file(text);
        IOException problem = assertThrows(IOException.class, () -> TextImport.read1D(input));
        assertTrue(problem.getMessage().contains("sample"));
        if (text.startsWith("1 2 ")) assertTrue(problem.getMessage().contains("sample 3"));
    }

    @Test void overlongTokenDoesNotRequireReadingAnEntireLine() throws IOException {
        var input = file("1 " + "3".repeat(50000));
        assertThrows(IOException.class, () -> TextImport.read1D(input));
    }

    @Test void rectangularImagesUseTopFirstRowsAndCenterPadding() throws IOException {
        var pixels = TextImport.read2D(file("3 2\n1 2 3\n4 5 6"));
        assertEquals(4, pixels.side());
        assertArrayEquals(new double[]{0,0,0,0, 1,2,3,0, 4,5,6,0, 0,0,0,0}, pixels.values());
    }

    @ParameterizedTest @ValueSource(strings = {"", "2", "2, 1", "2e0 1 2 3", "2.5 1 2 3", "2 0", "-2 -2", "2 2 1 2 3",
            "2 2 1 2 3 4 5", "1 1 NaN", "1 1 bad", "2147483647 2 1", "1 65536 1", "2D 2 1 false"})
    void invalidOrOversizedImagesNeverPublishPartialData(String text) throws IOException {
        var input = file(text);
        IOException problem = assertThrows(IOException.class, () -> TextImport.read2D(input));
        assertFalse(problem.getMessage().isBlank());
    }

    @ParameterizedTest @ValueSource(strings = {"1e-399", "-1e-400", "1e-324", "0.001e-323"})
    void nonzeroTextCannotSilentlyBecomeAZero(String token) throws IOException {
        var curve = file("1 " + token);
        var error = assertThrows(IOException.class, () -> TextImport.read1D(curve));
        assertTrue(error.getMessage().contains("sample 2"));
        var image = file("2 2\n1 2\n3 " + token);
        assertTrue(assertThrows(IOException.class, () -> TextImport.read2D(image)).getMessage().contains("sample 4"));
    }

    @Test void keepRepresentableLimitsAndLocalizedZeros() throws IOException {
        double[] limits = {0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE};
        assertArrayEquals(limits, TextImport.read1D(file("0e-399 -0.0e-420 5e-324 -3e-324")));
        var format = Locale.Category.FORMAT;
        Locale before = Locale.getDefault(format);
        try {
            Locale.setDefault(format, Locale.GERMANY);
            assertArrayEquals(limits, TextImport.read1D(file("0,0e-399 -0,0e-420 5,0e-324 -3,0e-324")));
            var bad = file("1,2e-461");
            assertThrows(IOException.class, () -> TextImport.read1D(bad));
        } finally {
            Locale.setDefault(format, before);
        }
    }
}
