package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32C;
import java.util.zip.CheckedInputStream;
import java.util.zip.CheckedOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.DataFunctionTerm2D;

class ProjectSampleStreamTest extends MathAuditSupport {
    private static double[] samples(int n, int shift) {
        double[] data = new double[n];
        Arrays.setAll(data, i -> switch ((i + shift) % 17) {
            case 0 -> -0.0;
            case 1 -> Double.MIN_VALUE;
            case 2 -> Double.longBitsToDouble(0xfff8000000001234L);
            case 3 -> Double.POSITIVE_INFINITY;
            case 4 -> -Double.MAX_VALUE;
            default -> (i - shift) * 0.123;
        });
        return data;
    }

    private static void assertRaw(double[] expected, double[] actual) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(Double.doubleToRawLongBits(expected[i]), Double.doubleToRawLongBits(actual[i]));
        }
    }

    @Test void mixedBlockLengthsMatchTheOriginalBigEndianFormatAndChecksum() throws IOException {
        var reference = new ByteArrayOutputStream();
        var scalar = new DataOutputStream(reference);
        var actual = new ByteArrayOutputStream();
        var crc = new CRC32C();
        var stream = new ProjectStream(null, new DataOutputStream(new CheckedOutputStream(actual, crc)), crc);
        int[] lengths = {1, 8191, 8192, 8193, 2, 16385};
        for (int n : lengths) {
            double[] data = samples(n, 0);
            scalar.writeInt(n);
            for (double value : data) scalar.writeLong(Double.doubleToRawLongBits(value));
            stream.samples(data);
        }
        var expected = new CRC32C();
        expected.update(reference.toByteArray());
        scalar.writeInt((int) expected.getValue());
        stream.finish();
        assertArrayEquals(reference.toByteArray(), actual.toByteArray());

        var source = new ByteArrayInputStream(reference.toByteArray());
        var check = new CRC32C();
        var reader = new ProjectStream(new DataInputStream(new CheckedInputStream(source, check)), null, check);
        for (int n : lengths) assertRaw(samples(n, 0), reader.samples(null));
        reader.finish();
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void reopenBothImportedChannelsAcrossBlockBoundaries(boolean image, @TempDir Path folder) throws IOException {
        int n = image ? 257 * 65 : 16385;
        double[] real = samples(n, 0), imaginary = samples(n, 7);
        Function signal = image
                ? FunctionFactory.createFunction2D(real, imaginary, false, "Grid", 257, 65)
                : FunctionFactory.createFunction1D(real, imaginary, true, "Trace");
        File file = folder.resolve("study.ssproj").toFile();
        ProjectIO.output(file, signal).save();
        var reopened = (Function) ProjectIO.open(file).getFirst();
        assertEquals(signal.isZeroCentered(), reopened.isZeroCentered());
        assertRaw(real, original(reopened.getPartA().getTermsList().getFirst()));
        assertRaw(imaginary, original(reopened.getPartB().getTermsList().getFirst()));
    }

    private static double[] original(Object term) {
        return term instanceof DataFunctionTerm1D trace
                ? trace.getOriginalData() : ((DataFunctionTerm2D) term).getOriginalData();
    }
}
