package signals.gui;

import java.awt.Dimension;
import javax.media.jai.InterpolationBilinear;
import javax.media.jai.PlanarImage;
import signals.core.Function2D;
import signals.gui.plot.ImageDisplayMath;

public class Function2DThumbnailGraphic extends ImageThumbnailGraphic {
    private final Function2D function;

    public Function2DThumbnailGraphic(Function2D function) {
        this.function = function;
    }

    @Override public PlanarImage getScaledImage(Dimension size) {
        return (PlanarImage)new ImageDisplayMath().getScaledImage(function.getReal(), function.getDimensionX(),
                function.getDimensionY(), size, function.isZeroCentered(), new InterpolationBilinear());
    }
}
