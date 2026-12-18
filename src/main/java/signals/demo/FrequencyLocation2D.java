package signals.demo;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.SpinnerNumberModel;

import signals.core.Function;
import signals.core.Function2D;
import signals.core.Savable;
import signals.functionterm.Apertures;
import signals.gui.ParameterEditor;
import signals.gui.ParameterUser;
import signals.gui.plot.ImageDisplayPanel;
import signals.gui.plot.ImageRadiusDisplayPanel;
import signals.operation.ArrayMath;
import signals.operation.ArrayUtilities;
import signals.operation.Transforms;

@SuppressWarnings("serial")
public class FrequencyLocation2D extends JPanel implements ParameterUser, Savable {
    public static final int INNER = 0;
    public static final int OUTER = 1;

    final FrequencyLocationSettings settings;
    final ImageRadiusDisplayPanel frequencyDisplayPanel;
    final ImageDisplayPanel spatialDisplayPanel;
    final ParameterEditor innerRadiusEditor, outerRadiusEditor;
    final JCheckBox dcCheckBox, lfCheckBox, mfCheckBox, hfCheckBox, absvalCheckBox;
    final JRadioButton realButton, imagButton;
    final int dimensionX, dimensionY, dc;
    final double[] fdreal, fdimag, zero;
    double innerRadius, outerRadius;
    double[][] lpfiltered, bandfiltered, hpfiltered;

    public FrequencyLocation2D(Function function) {
        this(function, new FrequencyLocationSettings());
    }

    FrequencyLocation2D(Function function, FrequencyLocationSettings settings) {
        this.settings = settings;
        innerRadius = settings.innerRadius;
        outerRadius = settings.outerRadius;
        dimensionX = ((Function2D) function).getDimensionX();
        dimensionY = ((Function2D) function).getDimensionY();
        // The frequency image is centered for either spatial origin, with rows stored top first.
        dc = (dimensionY - 1 - dimensionY / 2) * dimensionX + dimensionX / 2;
        zero = new double[dimensionX * dimensionY];
        double[] real = function.getReal(), imag = function.getImaginary();
        double[][] fd = Transforms.computeFFT2D(real, imag, true, false,
                dimensionX, dimensionY, Transforms.NORMALIZE_NONE);
        fdreal = fd[0];
        fdimag = fd[1];

        frequencyDisplayPanel = new ImageRadiusDisplayPanel(new Dimension(256, 256));
        frequencyDisplayPanel.setBorder(BorderFactory.createTitledBorder("Frequency Domain Filtering"));
        frequencyDisplayPanel.setIndices(dimensionX, dimensionY, true);
        frequencyDisplayPanel.display(ArrayMath.log10(ArrayMath.magnitude(fdreal, fdimag)));
        frequencyDisplayPanel.setInnerRadius(innerRadius);
        frequencyDisplayPanel.setOuterRadius(outerRadius);

        spatialDisplayPanel = new ImageDisplayPanel(new Dimension(256, 256));
        spatialDisplayPanel.setBorder(BorderFactory.createTitledBorder("Spatial Domain Reconstruction"));
        spatialDisplayPanel.setIndices(dimensionX, dimensionY, function.isZeroCentered());

        var controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.PAGE_AXIS));
        var cutoffs = new JPanel(new GridLayout(2, 2, 4, 4));
        cutoffs.setBorder(BorderFactory.createTitledBorder("Cutoffs (bins)"));
        innerRadiusEditor = cutoff(cutoffs, "Low cutoff", INNER, innerRadius);
        outerRadiusEditor = cutoff(cutoffs, "Mid cutoff", OUTER, outerRadius);
        controls.add(cutoffs);

        var bands = new JPanel(new GridLayout(4, 1));
        bands.setBorder(BorderFactory.createTitledBorder("Reconstruction"));
        dcCheckBox = new JCheckBox("DC Component (blue)", settings.dc);
        lfCheckBox = new JCheckBox("Low except DC (blue)", settings.low);
        mfCheckBox = new JCheckBox("Mid (green)", settings.mid);
        hfCheckBox = new JCheckBox("High (red)", settings.high);
        bands.add(dcCheckBox);
        bands.add(lfCheckBox);
        bands.add(mfCheckBox);
        bands.add(hfCheckBox);
        controls.add(bands);

        realButton = new JRadioButton("Show Real", !settings.imaginary);
        imagButton = new JRadioButton("Show Imaginary", settings.imaginary);
        var group = new ButtonGroup();
        group.add(realButton);
        group.add(imagButton);
        var parts = new JPanel(new BorderLayout());
        parts.add(realButton, BorderLayout.WEST);
        parts.add(imagButton, BorderLayout.CENTER);
        absvalCheckBox = new JCheckBox("Absolute value", settings.absolute);
        var display = new JPanel(new GridLayout(2, 1));
        display.setBorder(BorderFactory.createTitledBorder("Output Display"));
        display.add(parts);
        display.add(absvalCheckBox);
        controls.add(display);

        var original = new JPanel(new GridLayout(1, 2, 4, 0));
        original.setBorder(BorderFactory.createTitledBorder("Original"));
        original.add(originalPart("Real", real, function.isZeroCentered()));
        original.add(originalPart("Imaginary", imag, function.isZeroCentered()));
        controls.add(original);
        FrequencyDemoPanels.install(this, frequencyDisplayPanel, spatialDisplayPanel, controls);

        ActionListener show = e -> displayReconstruction();
        realButton.addActionListener(show);
        imagButton.addActionListener(show);
        mfCheckBox.addActionListener(show);
        hfCheckBox.addActionListener(show);
        absvalCheckBox.addActionListener(show);
        ActionListener low = e -> calculateLow(lfCheckBox.isSelected() ? getlpfilter(false) : null);
        dcCheckBox.addActionListener(low);
        lfCheckBox.addActionListener(low);
        calculate();
    }

    private JPanel originalPart(String name, double[] data, boolean centered) {
        var part = new ImageDisplayPanel(new Dimension(102, 102));
        part.setIndices(dimensionX, dimensionY, centered);
        part.display(data);
        var panel = new JPanel(new BorderLayout());
        panel.add(part);
        panel.add(new JLabel(name, JLabel.CENTER), BorderLayout.SOUTH);
        return panel;
    }

    private ParameterEditor cutoff(JPanel panel, String name, int index, double value) {
        // Live edits and committed spinner values must use the same strict ordering.
        var model = new SpinnerNumberModel(value, 0, 10000, 1) {
            @Override public Double getMinimum() { return Math.nextUp(index == INNER ? 0.0 : innerRadius); }
            @Override public Double getMaximum() { return index == INNER ? Math.nextDown(outerRadius) : 10000.0; }
        };
        var label = new JLabel(name);
        var editor = new ParameterEditor(5, model, index, this);
        editor.setLabel(label);
        panel.add(label);
        panel.add(editor);
        return editor;
    }

    public void calculate() {
        double[] low = getlpfilter(false);
        double[] outer = getmidfilter();
        bandfiltered = filtered(ArrayMath.subtract(outer, low));
        for (int i = 0; i < outer.length; i++) outer[i] = 1 - outer[i];
        hpfiltered = filtered(outer);
        calculateLow(low);
    }

    // DC and the low band share one color. Toggling either leaves the other two transforms intact.
    private void calculateLow(double[] low) {
        if (lfCheckBox.isSelected()) {
            low[dc] = dcCheckBox.isSelected() ? 1 : 0;
            lpfiltered = filtered(low);
        } else if (dcCheckBox.isSelected()) {
            // DC alone is the mean of each channel at every pixel.
            lpfiltered = new double[][] {ArrayUtilities.constant(zero.length, fdreal[dc] / zero.length),
                    ArrayUtilities.constant(zero.length, fdimag[dc] / zero.length)};
        } else {
            lpfiltered = new double[][] {zero, zero};
        }
        displayReconstruction();
    }

    private double[][] filtered(double[] mask) {
        return Transforms.computeFFT2D(ArrayMath.modulate(mask, fdreal), ArrayMath.modulate(mask, fdimag),
                true, true, dimensionX, dimensionY, Transforms.NORMALIZE_N);
    }

    private double[] channel(boolean enabled, double[] data) {
        if (!enabled) return zero;
        return absvalCheckBox.isSelected() ? ArrayMath.abs(data) : data;
    }

    public void displayReconstruction() {
        int idx = realButton.isSelected() ? 0 : 1;
        spatialDisplayPanel.display(channel(hfCheckBox.isSelected(), hpfiltered[idx]),
                channel(mfCheckBox.isSelected(), bandfiltered[idx]),
                channel(lfCheckBox.isSelected() || dcCheckBox.isSelected(), lpfiltered[idx]));
        saveStateToModel();
    }

    private double[] disk(double radius) {
        double[][] array = new double[dimensionY][dimensionX];
        Apertures.setFilledAperture(array, dimensionX, dimensionY, true, 0, 0, radius, 1);
        return ArrayUtilities.flatten(array);
    }

    public double[] getlpfilter(boolean subtractDC) {
        double[] low = disk(innerRadius);
        if (subtractDC) low[dc] = 0;
        return low;
    }

    public double[] getmidfilter() {
        return disk(outerRadius);
    }

    @Override public void parameterChanged(int index, String newValue) {
        double radius = Double.parseDouble(newValue);
        if (index == INNER && radius > 0 && radius < outerRadius && radius != innerRadius) {
            innerRadius = radius;
            frequencyDisplayPanel.setInnerRadius(innerRadius);
        } else if (index == OUTER && radius > innerRadius && radius <= 10000 && radius != outerRadius) {
            outerRadius = radius;
            frequencyDisplayPanel.setOuterRadius(outerRadius);
        } else return;
        calculate();
    }

    @Override public void saveStateToModel() {
        settings.innerRadius = innerRadius;
        settings.outerRadius = outerRadius;
        settings.dc = dcCheckBox.isSelected();
        settings.low = lfCheckBox.isSelected();
        settings.mid = mfCheckBox.isSelected();
        settings.high = hfCheckBox.isSelected();
        settings.absolute = absvalCheckBox.isSelected();
        settings.imaginary = imagButton.isSelected();
    }
}
