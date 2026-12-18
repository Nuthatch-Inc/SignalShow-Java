package signals.io;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import signals.functionterm.DataFunctionTerm2D;
import signals.operation.ArrayUtilities;

/** Grayscale or red-channel samples centered on the Data editor's square grid. */
public final class ImageImport {
    private ImageImport() {}

    public record Samples(double[] values, int side) {
        /** Preserve the student's edited parameters and attach only the new pixels. */
        public void attach(DataFunctionTerm2D term) {
            term.getParamBlock().addSource(values).addSource(side).addSource(side);
        }
    }

    public static DataFunctionTerm2D read(File file) throws IOException {
        Samples samples = readSamples(file);
        var term = (DataFunctionTerm2D)new DataFunctionTerm2D().getDefaultInstance();
        samples.attach(term);
        term.setWidth(samples.side());
        term.setHeight(samples.side());
        return term;
    }

    static int checkedSide(int width, int height) throws IOException {
        int side = ArrayUtilities.getSquareDimension(width, height);
        if (width < 1 || height < 1 || side < 1) throw new IOException("Unsupported image dimensions.");
        TextImport.requireCapacity((long)side * side);
        return side;
    }

    /** Read on a worker. Check the decoded and padded dimensions before allocating either image. */
    public static Samples readSamples(File file) throws IOException {
        TextImport.checkCancelled();
        try (var stream = ImageIO.createImageInputStream(file)) {
            if (stream == null) throw new IOException("Cannot open this image.");
            var portable = PortableImageImport.tryRead(stream);
            if (portable != null) return portable;
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IOException("Unsupported image format. Try PNG, TIFF, JPEG, PBM, PGM or PPM.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                int side = checkedSide(reader.getWidth(0), reader.getHeight(0));
                BufferedImage image = reader.read(0);
                TextImport.checkCancelled();
                int width = image.getWidth(), height = image.getHeight();
                int left = (side - width) / 2, top = (side - height) / 2;
                double[] values = new double[side * side];
                boolean gray = image.getColorModel().getColorSpace().getType() == ColorSpace.TYPE_GRAY;
                // getRGB quantizes even a 16-bit source to eight bits. Preserve
                // distinctions in an unassociated sRGB red channel while keeping
                // the 0–255 range used by existing color image calculations.
                boolean wideRed = image.getColorModel() instanceof ComponentColorModel model
                        && model.getColorSpace().isCS_sRGB() && !model.isAlphaPremultiplied()
                        && model.getTransferType() == DataBuffer.TYPE_USHORT && model.getComponentSize(0) == 16;
                double[] row = new double[width];
                int[] rgb = gray || wideRed ? null : new int[width];
                for (int y = 0; y < height; y++) {
                    TextImport.checkCancelled();
                    if (gray || wideRed) {
                        image.getRaster().getSamples(0, y, width, 1, 0, row);
                        if (wideRed) for (int x = 0; x < width; x++) row[x] /= 257.0;
                    } else {
                        image.getRGB(0, y, width, 1, rgb, 0, width);
                        for (int x = 0; x < width; x++) row[x] = (rgb[x] >>> 16) & 0xff;
                    }
                    System.arraycopy(row, 0, values, (top + y) * side + left, width);
                }
                return new Samples(values, side);
            } finally {
                reader.dispose();
            }
        }
    }
}
