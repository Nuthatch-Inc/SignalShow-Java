package signals.core;

import java.text.DecimalFormat;
import java.text.NumberFormat;

public class StringConversions {
    /** A formula must not change a coefficient or turn a narrow period into zero. */
    public static String parameter(double value) {
        // Imports and standalone calculations can run before the desktop is ready.
        DisplayOptions options = Core.getDisplayOptions();
        return parameter(value, options == null ? NumberFormat.getNumberInstance() : options.getFormat());
    }

    /** Preserve the decimal digits in both the input and the equation. Plot ticks stay short. */
    public static String parameter(double value, NumberFormat format) {
        if (value != 0 && (Math.abs(value) < 1e-6 || Math.abs(value) >= 1e12)
                && format instanceof DecimalFormat decimal) {
            return new DecimalFormat("0.################E0", decimal.getDecimalFormatSymbols()).format(value);
        }
        if (value != Math.rint(value) && format.getMaximumFractionDigits() < 23) {
            // 17 significant digits plus leading zeros down to the scientific cutoff.
            format = (NumberFormat) format.clone();
            format.setMaximumFractionDigits(23);
        }
        return format.format(value);
    }

    /** Format a + bi consistently in Scale, Offset and Exponent results. */
    public static String complexParameter(double real, double imaginary) {
        String result = parameter(real);
        if (imaginary == 0) return result;
        return result + (imaginary < 0 ? " - " : " + ") + parameter(Math.abs(imaginary)) + "i";
    }

    /** Express whole degrees in reduced multiples of pi, retaining fractional degrees exactly. */
    public static String PhaseString(double degrees) {
        if (degrees == 0) return "";
        String sign = degrees > 0 ? " + " : " - ";
        double magnitude = Math.abs(degrees);
        if (magnitude != Math.rint(magnitude) || magnitude > Integer.MAX_VALUE)
            return sign + parameter(magnitude) + "π/180";
        int a = (int) magnitude, b = 180;
        while (b != 0) {
            int remainder = a % b;
            a = b;
            b = remainder;
        }
        int top = (int) magnitude / a, bottom = 180 / a;
        return sign + (top == 1 ? "" : top) + "π" + (bottom == 1 ? "" : "/" + bottom);
    }
}
