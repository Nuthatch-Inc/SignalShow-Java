package signals.io;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.Reader;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Arrays;
import signals.operation.ArrayUtilities;

/** Whitespace-delimited samples loaded from the Data editors. No Swing or model access. */
public final class TextImport {
    private TextImport() {}

    public static double[] read1D(File file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file.toPath())) {
            Tokens tokens = new Tokens(reader);
            double[] data = new double[1024];
            int count = 0;
            for (String word; (word = tokens.next()) != null; ) {
                if (count == data.length) {
                    requireCapacity(2L * count);
                    data = Arrays.copyOf(data, 2 * count);
                }
                data[count] = tokens.sample(word, count + 1);
                count++;
            }
            if (count == 0) throw new IOException("No samples. Enter numbers separated by spaces or line breaks.");
            // The historical editor centers readings on the next power-of-two grid.
            int size = ArrayUtilities.getSquareDimension(count, 1);
            if (size != data.length) data = Arrays.copyOf(data, size);
            int left = (size - count) / 2;
            if (left > 0) {
                System.arraycopy(data, 0, data, left, count);
                Arrays.fill(data, 0, left, 0);
            }
            return data;
        }
    }

    public static ImageImport.Samples read2D(File file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file.toPath())) {
            Tokens tokens = new Tokens(reader);
            int width = tokens.dimension(), height = tokens.dimension();
            int side = ImageImport.checkedSide(width, height);
            int count = width * height;
            // Even single-digit samples need separators. Reject short payloads before allocation.
            if (Files.size(file.toPath()) < 2L * count) {
                throw new IOException("Expected " + count + " pixels after the width and height.");
            }
            double[] data = new double[side * side];
            int left = (side - width) / 2, top = (side - height) / 2;
            for (int y = 0; y < height; y++) {
                int start = (top + y) * side + left;
                for (int x = 0; x < width; x++) {
                    int index = y * width + x;
                    String word = tokens.next();
                    if (word == null) throw new IOException("Read " + index + " of " + count + " pixels.");
                    data[start + x] = tokens.sample(word, index + 1);
                }
            }
            if (tokens.next() != null) throw new IOException("Extra data after " + count + " pixels.");
            return new ImageImport.Samples(data, side);
        }
    }

    static void requireCapacity(long padded) throws IOException {
        // Allow room for input, padding and sampled working copies, as in ComplexIO.
        if (padded <= 0 || padded > Integer.MAX_VALUE || padded > Runtime.getRuntime().maxMemory() / (4 * Double.BYTES)) {
            throw new IOException("Too many samples after padding. Choose a smaller file.");
        }
    }

    static void checkCancelled() throws InterruptedIOException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Import cancelled.");
    }

    // Ambiguous in dot-grouping locales. "1.234" can denote 1234, but neither
    // "0.125" nor "1.2E7" is a grouped integer. Strict DecimalFormat can mistake
    // the exponent marker for a digit when checking the group length.
    static boolean couldBeGroupedInteger(String word) {
        int point = word.length() - 4;
        if (point < 1 || point > 4 || word.charAt(point) != '.') return false;
        int first = word.startsWith("-") || word.startsWith("+") ? 1 : 0;
        if (point <= first || point > first + 3 || word.charAt(first) == '0') return false;
        for (int i = first; i < word.length(); i++) {
            if (i != point && !Character.isDigit(word.charAt(i))) return false;
        }
        return true;
    }

    /** Consume bounded chunks even when a complete signal occupies a single line. */
    private static final class Tokens {
        private final Reader input;
        private final char[] block = new char[8192];
        private int start, end;
        private boolean first = true;
        private final NumberFormat local = NumberFormat.getNumberInstance();
        private final boolean groupedDots = local instanceof DecimalFormat fmt
                && fmt.getDecimalFormatSymbols().getGroupingSeparator() == '.';

        Tokens(Reader input) {
            this.input = input;
            local.setStrict(true);
        }

        String next() throws IOException {
            StringBuilder split = null;
            while (true) {
                if (start >= end) {
                    checkCancelled();
                    end = input.read(block);
                    start = 0;
                    if (end < 0) return split == null ? null : split.toString();
                    if (first && block[0] == '\ufeff') start++;
                    first = false;
                }
                if (split == null) {
                    while (start < end && Character.isWhitespace(block[start])) start++;
                    if (start == end) continue;
                }
                int offset = start;
                while (start < end && !Character.isWhitespace(block[start])) start++;
                int length = start - offset;
                if (length + (split == null ? 0 : split.length()) > 4096) {
                    throw new IOException("A number is too long. Separate samples with spaces or line breaks.");
                }
                if (split == null && start < end) return new String(block, offset, length);
                if (split == null) split = new StringBuilder();
                split.append(block, offset, length);
                if (start < end) return split.toString();
            }
        }

        int dimension() throws IOException {
            String word = next();
            if (word != null) {
                try {
                    int n = Integer.parseInt(word);
                    if (n > 0) return n;
                } catch (NumberFormatException ignored) {
                    NumberFormat integers = NumberFormat.getIntegerInstance();
                    integers.setStrict(true);
                    Number n = word.indexOf('e') >= 0 || word.indexOf('E') >= 0 ? null : localized(word, integers);
                    if (n != null && n.intValue() > 0 && n.doubleValue() == n.intValue()) return n.intValue();
                }
            }
            throw new IOException("Start with the width and height as positive whole numbers.");
        }

        double sample(String word, int number) throws IOException {
            // Prefer local grouping only for an ambiguous plain decimal. Numbers
            // with multiple separators take the localized fallback below.
            if (groupedDots && couldBeGroupedInteger(word)) {
                Number sample = localized(word, local);
                if (sample != null && Double.isFinite(sample.doubleValue())) return sample.doubleValue();
            }
            try {
                // A Java suffix such as 1D may be the header of a complex file.
                if ("dDfF".indexOf(word.charAt(word.length() - 1)) < 0) {
                    double sample = Double.parseDouble(word);
                    if (Double.isFinite(sample)) return sample;
                }
            } catch (NumberFormatException ignored) {
                Number sample = localized(word, local);
                if (sample != null && Double.isFinite(sample.doubleValue())) return sample.doubleValue();
            }
            throw new IOException("Invalid sample " + number + ". Use finite numbers separated by whitespace.");
        }

        private static Number localized(String word, NumberFormat format) {
            ParsePosition at = new ParsePosition(0);
            if (word.startsWith("+")) {
                if (word.startsWith("+-")) return null;
                word = word.substring(1);
            }
            word = word.replace('e', 'E').replace("E+", "E");
            Number result = format.parse(word, at);
            return at.getIndex() == word.length() ? result : null;
        }
    }
}
