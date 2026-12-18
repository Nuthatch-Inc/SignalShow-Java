package signals.io;

import java.io.IOException;

/** Numeric tokens shared by the single-channel and complex text formats. */
public final class SampleText {
    private SampleText() {}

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

    /** Only finite readings that fit in a double can be used in a signal.
     * Underflow is indistinguishable from an actual zero after parsing.
     * Check the original digits only when the result is zero, ignoring the exponent. */
    static boolean inRange(String word, double value) {
        if (value != 0) return Double.isFinite(value);
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c == 'e' || c == 'E') break;
            if (Character.digit(c, 10) > 0) return false;
        }
        return true;
    }

    /** Screen out Java literals. A token such as 1D can be a file header. */
    static double decimal(String word) {
        if ("dDfF".indexOf(word.charAt(word.length() - 1)) >= 0
                || word.indexOf('x') >= 0 || word.indexOf('X') >= 0) return Double.NaN;
        return Double.parseDouble(word);
    }

    static String format(double value, String part, int position) throws IOException {
        if (!Double.isFinite(value)) {
            throw new IOException("Cannot export " + part + " sample " + position
                    + ". Check the calculation for an infinite or undefined value.");
        }
        return Double.toString(value);
    }

    /** Disambiguate decimals such as 1.234 for Data editors that also accept
     * local grouping. CSV and complex exports always use a decimal point. */
    public static String forData(double value, String part, int position) throws IOException {
        String token = format(value, part, position);
        return couldBeGroupedInteger(token) ? token + '0' : token;
    }
}
