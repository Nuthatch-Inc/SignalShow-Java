package signals.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import signals.operation.ArrayMath;

class MathExtremaTest {
    @Test void upperLimitCanBeZeroOrNegative() {
        assertEquals(0, ArrayMath.max(new double[]{0, 0}));
        assertEquals(-2, ArrayMath.max(new double[]{-5, -2, -8}));
        assertEquals(-Double.MAX_VALUE, ArrayMath.max(new double[]{-Double.MAX_VALUE}));
        assertEquals(-0., ArrayMath.min(new double[]{0., -0.}));
        assertEquals(0., ArrayMath.max(new double[]{-0., 0.}));
    }

    @Test void endpointsDescribeActualValues() {
        assertEquals(Double.POSITIVE_INFINITY, ArrayMath.min(new double[]{Double.POSITIVE_INFINITY}));
        assertEquals(Double.NEGATIVE_INFINITY, ArrayMath.max(new double[]{Double.NEGATIVE_INFINITY}));
        assertTrue(Double.isNaN(ArrayMath.min(new double[0])));
        assertTrue(Double.isNaN(ArrayMath.max(new double[0])));
    }
}
