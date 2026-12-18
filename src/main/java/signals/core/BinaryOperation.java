package signals.core;

import java.awt.image.renderable.ParameterBlock;
import java.util.regex.Pattern;
import javax.swing.JCheckBox;
import signals.gui.operation.OperationOptionsPanel;

public abstract class BinaryOperation extends Operation {
    private boolean alignCoordinates;

    public BinaryOperation() {
        super();
    }

    public BinaryOperation(ParameterBlock paramBlock, int priority) {
        super(paramBlock, priority);
    }

    public boolean isAlignCoordinates() {
        return alignCoordinates;
    }

    public void setAlignCoordinates(boolean value) {
        alignCoordinates = value;
    }

    @Override
    public OperationOptionsPanel getOptionsInterface() {
        var panel = new OperationOptionsPanel(this);
        var align = new JCheckBox("Align coordinates", alignCoordinates);
        align.setToolTipText("Use the first grid. Crop the second input to matching coordinates and fill gaps with zeros.");
        align.addActionListener(event -> {
            setAlignCoordinates(align.isSelected());
            panel.updateInterface();
        });
        panel.add(align);
        return panel;
    }

    /** By default the two arrays are paired by storage position. */
    public boolean acceptsDimensions(Function inputA, Function inputB) {
        if (inputA instanceof Function1D a && inputB instanceof Function1D b) {
            return alignCoordinates || a.getDimension() == b.getDimension();
        }
        if (inputA instanceof Function2D a && inputB instanceof Function2D b) {
            return alignCoordinates || a.getDimensionX() == b.getDimensionX() && a.getDimensionY() == b.getDimensionY();
        }
        return false;
    }

    /** Source arrays are read-only. Only onGridOf's new, temporary arrays can
     * be used for workspace. Increasing physical Y runs up the raster. */
    protected record Samples(double[] real, double[] imag, int width, int height, boolean centered, boolean temporary) {
        private static Samples of(Function source) {
            int w = source instanceof Function2D f ? f.getDimensionX() : ((Function1D)source).getDimension();
            int h = source instanceof Function2D f ? f.getDimensionY() : 1;
            return new Samples(source.getReal(), source.getImaginary(), w, h, source.isZeroCentered(), false);
        }

        private int zeroColumn() { return centered ? width / 2 : 0; }
        private int zeroRow() { return height - 1 - (centered ? height / 2 : 0); }

        private Samples onGridOf(Samples target) {
            if (width == target.width && height == target.height && centered == target.centered) return this;
            int dx = target.zeroColumn() - zeroColumn(), dy = target.zeroRow() - zeroRow();
            int x0 = Math.max(0, -dx), y0 = Math.max(0, -dy);
            int count = Math.min(width, target.width - dx) - x0;
            int end = Math.min(height, target.height - dy);
            double[] r = new double[target.real.length], j = new double[target.real.length];
            for (int y = y0; y < end; y++) {
                int src = y * width + x0;
                int dst = (y + dy) * target.width + x0 + dx;
                System.arraycopy(real, src, r, dst, count);
                System.arraycopy(imag, src, j, dst, count);
            }
            return new Samples(r, j, target.width, target.height, target.centered, true);
        }
    }

    public Function create(Function inputA, Function inputB) {
        if (!acceptsDimensions(inputA, inputB)) return null;
        Samples left = Samples.of(inputA), right = Samples.of(inputB);
        if (alignCoordinates) right = right.onGridOf(left);
        double[][] output = combine(left, right);
        String name = describe(operand(inputA), operand(inputB));
        if (alignCoordinates) name = "Aligned{" + name + "}";
        if (inputA instanceof Function2D) {
            return FunctionFactory.createFunction2D(output[0], output[1], left.centered, name, left.width, left.height);
        }
        return FunctionFactory.createFunction1D(output[0], output[1], left.centered, name);
    }

    // A nested calculation or a sampled copy can supply an entire expression as
    // its label. Keep it together when it becomes either side of a new operation.
    private static final Pattern ARITHMETIC = Pattern.compile(" x |[+*/×÷−-]");

    private static String operand(Function input) {
        String label = input.getCompactDescriptor();
        if (label == null || label.isBlank()) return "Untitled signal";
        return ARITHMETIC.matcher(label).find() ? "(" + label + ")" : label;
    }

    protected abstract String describe(String left, String right);
    protected abstract double[][] combine(Samples left, Samples right);
}
