package signals.io;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.Raster;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Generated classroom images. Rows are top first, with zero padding on the square grid. */
class PortableImageImportTest {
    @TempDir Path directory;

    private Path write(String text, int... tail) throws IOException {
        var path = directory.resolve("measurements.bin");
        try (var out = Files.newOutputStream(path)) {
            out.write(text.getBytes(StandardCharsets.US_ASCII));
            for (int value : tail) out.write(value);
        }
        return path;
    }

    private double[] read(String text, int... tail) throws IOException {
        return ImageImport.readSamples(write(text, tail).toFile()).values();
    }

    @ParameterizedTest @ValueSource(strings = {"png", "tif"})
    void adjacentRedLevelsInAnRgbFileRemainDistinct(String format) throws Exception {
        var colors = new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), false, false,
                Transparency.OPAQUE, DataBuffer.TYPE_USHORT);
        var raster = Raster.createInterleavedRaster(DataBuffer.TYPE_USHORT, 4, 4, 3, null);
        for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
            raster.setPixel(x, y, new int[]{2560 + (x % 2), 32123, 65535});
        }
        var file = directory.resolve("adjacent." + format).toFile();
        assertTrue(ImageIO.write(new BufferedImage(colors, raster, false, null), format, file));
        var original = ImageIO.read(file);
        assertEquals(2561, original.getRaster().getSample(1, 0, 0));
        var pixels = ImageImport.readSamples(file).values();
        for (int i = 0; i < pixels.length; i++) {
            // Keep the existing red channel range, including fractional levels.
            assertEquals((2560 + (i % 2)) / 257.0, pixels[i], 1e-12);
        }
    }

    @Test void compactAndPackedBitmapRowsUseTheirOwnPaddingBits() throws Exception {
        double[] expected = {0,1,1,0, 1,0,1,0, 0,0,1,0, 1,1,1,0};
        assertArrayEquals(expected, read("P1\n# student mask\n3 4\n100\n010\n110\n000\n"));
        assertArrayEquals(expected, read("P4\n3 4\n", 0x9f, 0x5f, 0xdf, 0x1f));
    }

    @Test void grayscaleCodesRemainNumbersWithNoDisplayConversion() throws Exception {
        double[] values = {0,0,0,0, 10,35,0,0, 255,256,65535,0, 0,0,0,0};
        assertArrayEquals(values, read("P2\n3 2\n65535# full depth\n10 35 0\n255 256 65535\n"));
        var file = write("P5\r\n3 2\r\n65535\r\n", 0,10, 0,35, 0,0, 0,255, 1,0, 255,255);
        var data = ImageImport.read(file.toFile());
        assertArrayEquals(values, data.getOriginalData());
        assertArrayEquals(values, data.create(4, 4, true));
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void allSixteenBitLevelsSurviveAcrossBufferBoundaries(boolean color) throws Exception {
        var file = directory.resolve("ramp.bin");
        try (var out = new java.io.DataOutputStream(Files.newOutputStream(file))) {
            out.writeBytes((color ? "P6" : "P5") + "\n#" + "x".repeat(16378) + "\n256 256\n65535\n");
            for (int n = 0; n < 65536; n++) {
                out.writeShort(n);
                if (color) {
                    out.writeShort(65535 - n);
                    out.writeShort(7);
                }
            }
        }
        var values = ImageImport.readSamples(file.toFile()).values();
        assertEquals(65536, values.length);
        for (int n = 0; n < values.length; n++) {
            assertEquals(color ? n / 257.0 : n, values[n], 1e-12);
        }
    }

    @Test void binarySamplesMayBeginWithWhitespaceOrHash() throws Exception {
        assertArrayEquals(new double[]{10,35,13,9}, read("P5\n2 2\n255\r", 10,35,13,9));
        assertArrayEquals(new double[]{35,0,1,255}, read("P5\n2 2\n255# boundary\n", 35,0,1,255));
    }

    @Test void redChannelUsesTheDeclaredMaximum() throws Exception {
        assertArrayEquals(new double[]{0,85,170,255}, read("P3\n2 2\n3\n0 3 1 1 3 3\n2 1 1 3 0 0\n"));
        assertArrayEquals(new double[]{2560 / 257.0,2561 / 257.0,255,0},
                read("P6\n2 2\n65535\n", 10,0, 4,1, 9,7, 10,1, 3,2, 1,9,
                        255,255, 10,0, 4,8, 0,0, 6,7, 8,9), 1e-12);
    }

    @ParameterizedTest @ValueSource(strings = {
        "P1 2 1 012", "P1 1 1 2", "P2 1 1 0 0", "P2 2 1 34 12", "P2 1 0 10 0",
        "P2 1 1 255 0r", "P2 2147483648 3 255 0", "P2 2147483647 1 1 0", "P2 999999 2 3 1",
        "P3 1 1 3 0 4 2", "P3 1 1 255 1 2 3 4", "P4 1 2 X", "P5 2 2 65535 abcd",
        "P5 1 1 255 xx", "P5 1 1 65536 xy", "P6 1 1 50 123", "P6 1 1 255 ab",
    })
    void malformedRastersHaveNoPartialResult(String bad) {
        assertThrows(IOException.class, () -> read(bad));
    }

    @Test void cancelledSourceDoesNotReplaceTheCurrentTerm() throws Exception {
        var file = write("P2 2 1 3 1 2").toFile();
        Thread.currentThread().interrupt();
        try { assertThrows(InterruptedIOException.class, () -> ImageImport.readSamples(file)); }
        finally { Thread.interrupted(); }
    }
}
