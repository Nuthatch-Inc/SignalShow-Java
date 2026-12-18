package signals.operation;

import java.util.concurrent.ConcurrentHashMap;

/** Shared radix-2 tables. Only power-of-two lengths enter the cache. */
public class FFTCoefficients {

    private static final FFTCoefficients INSTANCE = new FFTCoefficients();
    private final ConcurrentHashMap<Integer, Roots> roots = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, int[]> bitReverseIndices = new ConcurrentHashMap<>();

    protected FFTCoefficients() {}

    public static FFTCoefficients getInstance() {
        return INSTANCE;
    }

    // Every radix-2 stage uses a subset of the N/2 roots. Storing one copy
    // per root keeps the cache linear and avoids evaluating large angles.
    private static final class Roots {
        final double[] real, forwardImaginary, inverseImaginary;

        Roots(int length) {
            checkLength(length);
            real = new double[length / 2];
            forwardImaginary = new double[length / 2];
            inverseImaginary = new double[length / 2];
            for (int k = 0; k < real.length; k++) {
                double phase = 2 * Math.PI * k / length;
                real[k] = 4L * k == length ? 0 : Math.cos(phase);
                inverseImaginary[k] = Math.sin(phase);
                forwardImaginary[k] = -inverseImaginary[k];
            }
        }
    }

    private static void checkLength(int length) {
        if (length <= 0 || Integer.bitCount(length) != 1) {
            throw new IllegalArgumentException("Radix-2 coefficients require a positive power of two.");
        }
    }

    public static double[] getReal(int dimension, boolean inverse) {
        return INSTANCE.getRealCoefficients(dimension, inverse);
    }

    public static double[] getImaginary(int dimension, boolean inverse) {
        return INSTANCE.getImaginaryCoefficients(dimension, inverse);
    }

    public static int[] getBitReverseIndices(int dimension) {
        return INSTANCE.calculateBitReverseIndices(dimension);
    }

    public int[] calculateBitReverseIndices(int length) {
        return bitReverseIndices.computeIfAbsent(length, FFTCoefficients::reversedIndices);
    }

    public double[] getRealCoefficients(int dimension, boolean inverse) {
        return roots.computeIfAbsent(dimension, Roots::new).real;
    }

    public double[] getImaginaryCoefficients(int dimension, boolean inverse) {
        Roots table = roots.computeIfAbsent(dimension, Roots::new);
        return inverse ? table.inverseImaginary : table.forwardImaginary;
    }

    private static int[] reversedIndices(int length) {
        checkLength(length);
        int bits = Integer.numberOfTrailingZeros(length);
        int[] indices = new int[length];
        for (int k = 0; k < length; k++) indices[k] = reverseBits(k, bits);
        return indices;
    }

    public static int reverseBits(int value, int bits) {
        return bits == 0 ? 0 : Integer.reverse(value) >>> (32 - bits);
    }

    public void createBitReverseIndices(int dimension) {
        bitReverseIndices.put(dimension, reversedIndices(dimension));
    }

    public void createCoefficients(int dimension, boolean inverse) {
        roots.put(dimension, new Roots(dimension));
    }
}
