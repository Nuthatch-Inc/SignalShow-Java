package signals.gui.datagenerator;

import java.awt.event.MouseEvent;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.functionterm.PoissonNoiseFunctionTerm1D;
import signals.functionterm.RayleighNoiseFunctionTerm1D;
import signals.gui.plot.PlottingMath;

/** Data and Histogram edit the same noise parameters on perpendicular axes. */
@SuppressWarnings("serial")
abstract class NoiseInteractivePlot extends AnalyticInteractivePlot {
    private final boolean histogram;

    NoiseInteractivePlot(GUIEventBroadcaster broadcaster, GUIEvent.Descriptor modifiedDescriptor,
                         EditAnalyticFunctionTermPanel editor, boolean histogram) {
        super(broadcaster, modifiedDescriptor, editor);
        this.histogram = histogram;
    }

    /** A finite sample need not reach its distribution's center or upper guide. */
    double[] includeGuides(double min, double max) {
        if (hasCenter) {
            min = Math.min(min, center);
            max = Math.max(max, center);
        }
        if (hasAmplitude) {
            min = Math.min(min, center + amplitude);
            max = Math.max(max, center + amplitude);
        }
        double margin = min == max ? .5 : Math.max(1e-290, (max - min) * .05);
        return new double[]{min - margin, max + margin};
    }

    private double pointerValue(MouseEvent e) {
        var math = graphic.getPlottingMath();
        double min = histogram ? math.getXWindowMin() : math.getYWindowMin();
        double max = histogram ? math.getXWindowMax() : math.getYWindowMax();
        double value = histogram ? math.plotToMathX(e.getX()) : math.plotToMathY(e.getY());
        // A drag beyond the axis also works when the original value was zero.
        double step = (max - min) * PlottingMath.windowNudgeScalar;
        if (value > max) {
            value = max + step;
            if (histogram) math.setXWindowMax(value);
            else math.setYWindowMax(value);
        } else if (value < min) {
            value = min - step;
            if (histogram) math.setXWindowMin(value);
            else math.setYWindowMin(value);
        }
        return value;
    }

    @Override public void dragCenter(MouseEvent e) {
        double value = pointerValue(e);
        if (currentFunction instanceof PoissonNoiseFunctionTerm1D)
            value = Math.clamp(value, 0, PoissonNoiseFunctionTerm1D.MAX_MEAN);
        if (currentFunction instanceof BinomialNoiseFunctionTerm1D binomial)
            value = Math.clamp(value, 0, binomial.getN());
        if (currentFunction instanceof RayleighNoiseFunctionTerm1D)
            value = Math.clamp(value, 0, RayleighNoiseFunctionTerm1D.MAX_MEAN);
        editor.setCenter(value);
    }

    @Override public void dragAmplitude(MouseEvent e) {
        double value = pointerValue(e) - currentFunction.getCenter();
        if (value >= 0) editor.setAmplitude(value);
    }

    @Override public void updateWidth() { hasWidth = false; }
}
