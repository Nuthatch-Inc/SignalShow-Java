package signals.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32C;

/**
 * The project format is a sequence of typed records. The same field list
 * drives reading and writing. No object deserialization or file-supplied paths.
 */
final class ProjectStream {
    static final long MAX_BYTES = 384L << 20;
    static final int MAX_SAMPLES = 4096 * 4096;
    private int version;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final CRC32C checksum;
    private long samplesLeft = 2L * MAX_SAMPLES;
    private long textLeft = 4L << 20;

    ProjectStream(DataInputStream in, DataOutputStream out, CRC32C checksum) {
        this.in = in;
        this.out = out;
        this.checksum = checksum;
    }

    boolean reading() { return in != null; }

    static void require(boolean valid, String problem) throws IOException {
        if (!valid) throw new IOException(problem);
    }

    int number(int value) throws IOException {
        if (reading()) return in.readInt();
        out.writeInt(value);
        return value;
    }

    int count(int value, int max) throws IOException {
        int n = number(value);
        require(n >= 0 && n <= max, "A project field is outside the supported range.");
        return n;
    }

    boolean flag(boolean value) throws IOException {
        return count(value ? 1 : 0, 1) == 1;
    }

    double scalar(double value) throws IOException {
        if (reading()) value = in.readDouble();
        else out.writeDouble(value);
        return value;
    }

    String text(String value) throws IOException {
        byte[] bytes = reading() ? null : value.getBytes(StandardCharsets.UTF_8);
        int size = count(reading() ? 0 : bytes.length, 65536);
        require((textLeft -= size) >= 0, "The project has too many text labels.");
        if (!reading()) {
            out.write(bytes);
            return value;
        }
        bytes = new byte[size];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    double[] samples(double[] data) throws IOException {
        int size = count(reading() ? 0 : data.length, MAX_SAMPLES);
        require(size > 0 && (samplesLeft -= size) >= 0, "Unsupported amount of embedded sample data.");
        if (reading()) {
            // Only regular local files reach this stream. Reject short payloads before allocation.
            require(in.available() >= (long) size * Double.BYTES, "The embedded sample data is incomplete.");
            // All decoded channels remain in the graph. Reject an impossible
            // allocation before it exhausts the heap, independent of file size.
            long sampleBytes = (2L * MAX_SAMPLES - samplesLeft) * Double.BYTES;
            require(sampleBytes < Runtime.getRuntime().maxMemory(),
                    "This project needs more memory than SignalShow can use here. Open a smaller project.");
            data = new double[size];
        }
        // Keep NaN payloads and signed zeros intact in imported data.
        if (reading()) {
            for (int i = 0; i < size; i++) data[i] = Double.longBitsToDouble(in.readLong());
        } else {
            for (double x : data) out.writeLong(Double.doubleToRawLongBits(x));
        }
        return data;
    }

    boolean hasExtendedOptions() { return version >= 2; }

    boolean hasGridOptions() { return version >= 3; }

    void header() throws IOException {
        require(number(0x5353504a) == 0x5353504a, "Choose a SignalShow project (.ssproj).");
        version = number(3);
        require(version >= 1 && version <= 3, "This project needs a different version of SignalShow.");
    }

    void finish() throws IOException {
        int expected = (int) checksum.getValue();
        require(number(expected) == expected && (!reading() || in.read() == -1),
                "The project is damaged or incomplete.");
    }
}
