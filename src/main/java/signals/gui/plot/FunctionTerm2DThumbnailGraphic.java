package signals.gui.plot;

import java.awt.Dimension;
import javax.media.jai.InterpolationBilinear;
import javax.media.jai.PlanarImage;
import signals.core.FunctionTerm2D;
import signals.gui.ImageThumbnailGraphic;

public class FunctionTerm2DThumbnailGraphic extends ImageThumbnailGraphic {
    private FunctionTerm2D function;
    private int xDimension, yDimension;
    private boolean zeroCentered;

    public FunctionTerm2DThumbnailGraphic(FunctionTerm2D function, int width, int height, boolean centered) {
        setFunction(function, width, height, centered);
    }

    public void setIndices(int width, int height, boolean centered) {
        xDimension = width;
        yDimension = height;
        zeroCentered = centered;
        setDirty();
    }

    public void setFunction(FunctionTerm2D function, int width, int height, boolean centered) {
        this.function = function;
        setIndices(width, height, centered);
    }

    @Override public PlanarImage getScaledImage(Dimension size) {
        var data = function.create(xDimension, yDimension, zeroCentered);
        return (PlanarImage)new ImageDisplayMath().getScaledImage(data, xDimension, yDimension, size,
                zeroCentered, new InterpolationBilinear());
    }
}
