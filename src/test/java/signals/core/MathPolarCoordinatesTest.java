package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.renderable.ParameterBlock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.ConstantFunctionTerm1D;
import signals.functionterm.LineFunctionTerm1D;
import signals.functionterm.PolarFunctionTerm2D;
import signals.gui.plot.Indices;

class MathPolarCoordinatesTest extends MathAuditSupport {
    @ParameterizedTest
    @CsvSource({"95,63", "64,95", "95,64", "128,64", "64,128", "1024,32", "33,513",
            "1,7", "8,1", "2,2", "3,3", "1,1"})
    void lineProfilesShowRadiusAndAngleAtEveryPhysicalCoordinate(int width, int height) {
        var line = new LineFunctionTerm1D(new ParameterBlock().add(1.).add(0.).add(1.));
        var one = new ConstantFunctionTerm1D(new ParameterBlock().add(1.));
        var radius = new PolarFunctionTerm2D(new ParameterBlock().addSource(line).addSource(one));
        var angle = new PolarFunctionTerm2D(new ParameterBlock().addSource(one).addSource(line));
        for (boolean centered : new boolean[] {true, false}) {
            double[] r = radius.create(width, height, centered);
            double[] theta = angle.create(width, height, centered);
            assertTrue(Indices.sliceRadius(width, height, centered).length <= width * height,
                    "A narrow image should never allocate the surrounding square");
            for (int row = 0; row < height; row++) for (int col = 0; col < width; col++) {
                int i = row * width + col;
                int px = x(col, width, centered), py = y(row, height, centered);
                assertEquals(Math.hypot(px, py), r[i], 1e-12);
                double degrees = (px == 0 && py == 0) ? 90 : Math.toDegrees(Math.atan2(py, px));
                assertEquals(degrees, theta[i], 1e-12);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"95,63", "64,95"})
    void fullTriangularSliceAndCompactSliceGiveTheSameImage(int width, int height) {
        for (boolean centered : new boolean[] {true, false}) {
            int side = Math.max(width, height);
            double[] full = Indices.sliceRadius(side, side, centered);
            double[] compact = Indices.sliceRadius(width, height, centered);
            double[] expected = PolarFunctionMath.reflect(compact, width, height, centered);
            double[] restored = centered ? PolarFunctionMath.refelectZeroCentered(full, width, height)
                    : PolarFunctionMath.reflectZeroStart(full, width, height);
            assertArrayEquals(expected, restored);
        }
    }
}
