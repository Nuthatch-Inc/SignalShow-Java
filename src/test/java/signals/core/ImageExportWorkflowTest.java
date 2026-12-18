package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import signals.core.Constants.Part;
import signals.gui.Colors;
import signals.io.ImageWriter;
import signals.io.ImageWriter.ImageType;
import signals.io.Utils;

/** Actual channel exports, including names and decoded pixels, at ordinary values. */
class ImageExportWorkflowTest {
    @TempDir Path directory;
    private FunctionCreationOptions oldCreation;
    private DisplayOptions oldDisplay;
    private Colors oldColors;

    @BeforeEach void setUp() {
        Core core = Core.get();
        oldCreation = core.functionCreationOptions;
        oldDisplay = core.displayOptions;
        oldColors = core.colors;
        core.functionCreationOptions = new FunctionCreationOptions();
        core.displayOptions = new DisplayOptions();
        core.colors = new Colors();
    }

    @AfterEach void tearDown() {
        Core core = Core.get();
        core.functionCreationOptions = oldCreation;
        core.displayOptions = oldDisplay;
        core.colors = oldColors;
    }

    @ParameterizedTest @CsvSource({"PNG,-4", "TIFF,-4", "PNG,1", "TIFF,1"})
    void realAndImaginaryImageExportsUseTheActualSharedRange(ImageType type, double min) throws Exception {
        double[] real = new double[32], imaginary = new double[32];
        for (int i = 0; i < real.length; i++) {
            real[i] = min + i % 2;
            imaginary[i] = min + 2 + i % 2;
        }
        Function2D function = function(real, imaginary);
        Part[] parts = {Part.REAL_PART, Part.IMAGINARY_PART};
        double[] range = ImageWriter.calculateSharedMinMax(function, parts);
        assertArrayEquals(new double[] {min, min + 3}, range);
        for (Part part : parts) {
            Path output = directory.resolve("signed image_" + part + ImageWriter.typeToExtension(type));
            assertTrue(ImageWriter.writeImage(output.toFile(), function, part, type, range[0], range[1]));
            var image = ImageIO.read(output.toFile());
            assertNotNull(image);
            assertEquals(8, image.getWidth());
            assertEquals(4, image.getHeight());
            for (int i = 0; i < real.length; i++) {
                int expected = 85 * (i % 2 + (part == Part.REAL_PART ? 0 : 2));
                assertEquals(expected, image.getRaster().getSample(i % 8, i / 8, 0));
            }
        }
        assertArrayEquals(real, function.getReal());
        assertArrayEquals(imaginary, function.getImaginary());
    }

    @ParameterizedTest @EnumSource(value = ImageType.class, names = {"TEXT", "CSV"})
    void numericExportsKeepTheDialogFilenameAndExactSamples(ImageType type) throws Exception {
        double[] real = new double[32], imaginary = new double[32];
        for (int i = 0; i < real.length; i++) {
            real[i] = (i - 17) / 4.0;
            imaginary[i] = (11 - i) / 8.0;
        }
        Function2D function = function(real, imaginary);
        for (Part part : new Part[] {Part.REAL_PART, Part.IMAGINARY_PART}) {
            Path output = directory.resolve("complex export_" + part + ImageWriter.typeToExtension(type));
            boolean saved = type == ImageType.TEXT
                ? ImageWriter.writeText(output.toFile(), function, part)
                : ImageWriter.writeCSV(output.toFile(), function, part);
            assertTrue(saved);
            assertTrue(Files.exists(output), "The dialog already supplies the extension");
            assertFalse(Files.exists(Path.of(output + ImageWriter.typeToExtension(type))));
            List<String> lines = Files.readAllLines(output);
            assertEquals(type == ImageType.TEXT ? "8 4" : "# Dimensions: 8 x 4",
                lines.get(type == ImageType.TEXT ? 0 : 1));
            if (type == ImageType.CSV) assertEquals("# Function: ordinary complex export", lines.get(3));
            double[] actual = lines.stream().skip(type == ImageType.TEXT ? 1 : 5)
                .flatMap(line -> Arrays.stream(line.trim().split(type == ImageType.TEXT ? "\\s+" : ",")))
                .mapToDouble(Double::parseDouble).toArray();
            assertArrayEquals(part == Part.REAL_PART ? real : imaginary, actual);
        }
    }

    @ParameterizedTest @EnumSource(value = ImageType.class, names = {"BMP", "TIFF"})
    void exportedImagesCanBeRenamedAndDeletedImmediately(ImageType type) throws Exception {
        var original = new java.awt.image.BufferedImage(8, 4,
            java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < 4; y++) for (int x = 0; x < 8; x++)
            original.getRaster().setSample(x, y, 0, (y * 8 + x) * 7);
        Path output = directory.resolve("export" + ImageWriter.typeToExtension(type));
        Path renamed = directory.resolve("renamed" + ImageWriter.typeToExtension(type));
        for (int save = 0; save < 3; save++) {
            assertTrue(ImageWriter.writeImage(output.toFile(), original, type));
            Files.move(output, renamed); // Windows refuses this while an export handle remains open.
            var reopened = ImageIO.read(renamed.toFile());
            assertNotNull(reopened);
            for (int y = 0; y < 4; y++) for (int x = 0; x < 8; x++)
                assertEquals(original.getRaster().getSample(x, y, 0),
                    reopened.getRaster().getSample(x, y, 0));
            Files.delete(renamed);
        }
    }

    @Test void chooserAndFilenameExtensionsResolveToTheSameFormat() {
        for (ImageType type : ImageType.values()) {
            String extension = ImageWriter.typeToExtension(type);
            String path = "ordinary image" + extension;
            assertEquals(type, ImageWriter.extensionToType(extension));
            assertEquals(type, ImageWriter.extensionToType(Utils.getExtension(path)));
            assertEquals(path, ImageWriter.replaceExtension(path, type));
        }
        assertEquals(ImageType.TIFF, ImageWriter.extensionToType("TIF"));
        assertEquals(ImageType.JPG, ImageWriter.extensionToType(".JPEG"));
    }


    @ParameterizedTest @EnumSource(value = ImageType.class, names = {"BMP", "TIFF", "PNG", "JPG"})
    void screenShotExportsProduceDecodableColorImages(ImageType type) throws Exception {
        var rgb = new BufferedImage(8, 4, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 4; y++) for (int x = 0; x < 8; x++)
            rgb.setRGB(x, y, 0xff2255cc);
        var path = directory.resolve("screenshot" + ImageWriter.typeToExtension(type));
        assertTrue(ImageWriter.writeImage(path.toFile(), rgb, type));
        var image = ImageIO.read(path.toFile());
        assertEquals(8, image.getWidth());
        assertEquals(4, image.getHeight());
        for (int shift : new int[] {16, 8, 0}) {
            assertEquals((rgb.getRGB(0, 0) >> shift) & 255, (image.getRGB(0, 0) >> shift) & 255,
                         type == ImageType.JPG ? 3 : 0);
        }
    }

    @Test void failedImageEncodingLeavesTheOriginalInPlace() throws Exception {
        var path = Files.writeString(directory.resolve("old.jpg"), "previous file");
        var alpha = new BufferedImage(8, 4, BufferedImage.TYPE_INT_ARGB);
        assertFalse(ImageWriter.writeImage(path.toFile(), alpha, ImageType.JPG));
        assertEquals("previous file", Files.readString(path));
        assertFalse(ImageWriter.writeImage(path.toFile(), alpha, ImageType.TEXT));
        assertFalse(ImageWriter.writeImage(path.toFile(), alpha, ImageType.CSV));
        assertEquals("previous file", Files.readString(path));
    }

    @Test void noDialogOrUnexpectedOutputsOnMissingFolder() {
        var path = directory.resolve("missing").resolve("new.png");
        var rgb = new BufferedImage(8, 4, BufferedImage.TYPE_INT_RGB);
        var function = function(new double[32], new double[32]);
        assertFalse(ImageWriter.writeImage(path.toFile(), rgb, ImageType.PNG));
        assertFalse(ImageWriter.writeCSV(path.toFile(), function, Part.REAL_PART));
        assertFalse(ImageWriter.writeText(path.toFile(), function, Part.REAL_PART));
        assertFalse(Files.exists(path.getParent()));
    }


    @Test void selectingBothIdenticalConstantPartsKeepsTheSinglePartBrightness() throws Exception {
        double[] values = new double[32];
        Arrays.fill(values, 3.0);
        Function2D function = function(values, values);
        double[] range = ImageWriter.calculateSharedMinMax(function, new Part[] { Part.REAL_PART, Part.IMAGINARY_PART });
        var single = directory.resolve("single.png").toFile();
        var paired = directory.resolve("paired.png").toFile();
        assertTrue(ImageWriter.writeImage(single, function, Part.REAL_PART, ImageType.PNG));
        assertTrue(ImageWriter.writeImage(paired, function, Part.REAL_PART, ImageType.PNG, range[0], range[1]));
        int expected = ImageIO.read(single).getRaster().getSample(0, 0, 0);
        assertEquals(128, expected, 1);
        assertEquals(expected, ImageIO.read(paired).getRaster().getSample(0, 0, 0));
    }

    private static Function2D function(double[] real, double[] imaginary) {
        return (Function2D) FunctionFactory.createFunction2D(real.clone(), imaginary.clone(),
            true, "ordinary complex export", 8, 4);
    }
}
