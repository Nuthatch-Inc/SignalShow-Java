package signals.io;

import java.io.IOException;
import javax.imageio.stream.ImageInputStream;

/** One PBM, PGM or PPM for the Data editor. Preserve source order and Java's sample scales. */
final class PortableImageImport {
    private final ImageInputStream stream;
    private final byte[] buffer = new byte[16384];
    private int offset, limit;

    private PortableImageImport(ImageInputStream stream) {
        this.stream = stream;
    }

    /** Detect by signature, leaving the stream at the start for other ImageIO readers. */
    static ImageImport.Samples tryRead(ImageInputStream stream) throws IOException {
        int first = stream.read(), kind = stream.read() - '0', separator = stream.read();
        stream.seek(0);
        if (first != 'P' || kind < 1 || kind > 6 || !(space(separator) || separator == '#')) return null;
        return new PortableImageImport(stream).decode(kind);
    }

    private static boolean space(int c) {
        return c == 32 || c >= 9 && c <= 13;
    }

    private int peek() throws IOException {
        if (offset == limit) {
            TextImport.checkCancelled();
            offset = 0;
            limit = stream.read(buffer);
            if (limit < 0) limit = 0;
        }
        return limit == 0 ? -1 : buffer[offset] & 255;
    }

    private int take() throws IOException {
        int value = peek();
        if (value < 0) throw new IOException("Incomplete portable image. Check the dimensions and sample count.");
        offset++;
        return value;
    }

    private void skipComment() throws IOException {
        while (peek() >= 0 && peek() != '\n' && peek() != '\r') offset++;
    }

    private int nextToken() throws IOException {
        for (;;) {
            int c = peek();
            if (c == '#') skipComment();
            else if (space(c)) offset++;
            else return c;
        }
    }

    private int number(int maximum) throws IOException {
        int c = nextToken();
        if (c < '0' || c > '9') throw new IOException("Expected a whole number in the portable image.");
        int value = 0;
        do {
            long next = 10L * value + take() - '0';
            if (next > maximum) throw new IOException("Portable image value exceeds " + maximum + ".");
            value = (int)next;
            c = peek();
        } while (c >= '0' && c <= '9');
        if (c >= 0 && !space(c) && c != '#') throw new IOException("Separate image values with spaces or line breaks.");
        return value;
    }

    private long remaining() throws IOException {
        long length = stream.length();
        return length < 0 ? -1 : length - stream.getStreamPosition() + limit - offset;
    }

    private int sample(boolean binary, int maximum) throws IOException {
        if (!binary) return number(maximum);
        int code = maximum < 256 ? take() : (take() << 8) | take();
        if (code > maximum) throw new IOException("A sample exceeds the image maximum of " + maximum + ".");
        return code;
    }

    private ImageImport.Samples decode(int kind) throws IOException {
        take();
        take();
        int width = number(Integer.MAX_VALUE), height = number(Integer.MAX_VALUE);
        int side = ImageImport.checkedSide(width, height);
        boolean mono = kind == 1 || kind == 4;
        boolean rgb = kind == 3 || kind == 6;
        boolean binary = kind >= 4;
        int maximum = mono ? 1 : number(65535);
        if (maximum == 0) throw new IOException("The portable image maximum must be positive.");
        long count = (long)width * height * (rgb ? 3 : 1);
        if (binary) {
            long size = mono ? (width + 7L) / 8 * height : count * (maximum < 256 ? 1 : 2);
            if (peek() == '#') skipComment();
            int separator = take();
            if (!space(separator)) throw new IOException("Missing separator before the image pixels.");
            // The first sample may itself be whitespace or '#'. Only consume
            // an extra LF if the raster length proves it is part of CRLF.
            if (separator == '\r' && peek() == '\n' && remaining() == size + 1) take();
            long bytes = remaining();
            if (bytes >= 0 && bytes != size) throw new IOException("Check the portable image size. Use one image per file.");
        } else {
            long bytes = remaining();
            if (bytes >= 0 && bytes < (mono ? count : 2 * count - 1)) {
                throw new IOException("Too few samples for the image dimensions.");
            }
        }

        int left = (side - width) / 2, top = (side - height) / 2;
        double[] values = new double[side * side];
        for (int y = 0; y < height; y++) {
            TextImport.checkCancelled();
            int start = (top + y) * side + left;
            int bits = 0;
            for (int x = 0; x < width; x++) {
                if (mono) {
                    int bit;
                    if (binary) {
                        if ((x & 7) == 0) bits = take();
                        bit = (bits >>> (7 - (x & 7))) & 1;
                    } else {
                        nextToken();
                        bit = take() - '0';
                        if (bit != 0 && bit != 1) throw new IOException("A bitmap sample must be 0 or 1.");
                    }
                    values[start + x] = 1 - bit;
                } else {
                    int code = sample(binary, maximum);
                    if (rgb) {
                        // Validate green and blue even though Data uses the red channel.
                        sample(binary, maximum);
                        sample(binary, maximum);
                        values[start + x] = 255.0 * code / maximum;
                    } else values[start + x] = code;
                }
            }
        }
        if ((binary ? peek() : nextToken()) != -1) throw new IOException("Use one portable image per file.");
        return new ImageImport.Samples(values, side);
    }
}
