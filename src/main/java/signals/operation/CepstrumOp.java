package signals.operation;

import java.awt.image.renderable.ParameterBlock;
import java.util.Objects;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;
import signals.gui.operation.OperationOptionsPanel;

public class CepstrumOp extends UnaryOperation implements BooleanOperation {
	public enum Mode {
		MAGNITUDE("Magnitude"), COMPLEX("Complex"), LEGACY("Legacy magnitude");

		private final String label;

		Mode(String label) {
			this.label = label;
		}

		@Override
		public String toString() {
			return label;
		}
	}

	private boolean inverse;
	private Mode mode = Mode.MAGNITUDE;

	public CepstrumOp() {
		super();
	}

	public CepstrumOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
	}

	public CepstrumOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	@Override
	public OperationOptionsPanel getOptionsInterface() {
		var panel = new OperationOptionsPanel(this);
		var label = new JLabel("Spectrum");
		var spectrum = new JComboBox<>(Mode.values());
		label.setLabelFor(spectrum);
		spectrum.setSelectedItem(mode);
		spectrum.setEnabled(!inverse);
		spectrum.setMaximumSize(spectrum.getPreferredSize());
		spectrum.addActionListener(e -> {
			setMode((Mode) spectrum.getSelectedItem());
			panel.updateInterface();
		});
		var restore = new JCheckBox("Inverse", inverse);
		restore.addActionListener(e -> {
			setSelected(restore.isSelected());
			spectrum.setEnabled(!inverse);
			panel.updateInterface();
		});
		panel.add(label);
		panel.add(spectrum);
		panel.add(restore);
		return panel;
	}

	public Mode getMode() {
		return mode;
	}

	public void setMode(Mode mode) {
		this.mode = Objects.requireNonNull(mode);
	}

	@Override
	public boolean isSelected() {
		return inverse;
	}

	@Override
	public void setSelected(boolean value) {
		inverse = value;
	}

	@Override
	public Function create(Function input) {
		double[] r = input.getReal();
		int width = input instanceof Function2D f ? f.getDimensionX() : r.length;
		int height = input instanceof Function2D f ? f.getDimensionY() : 1;
		boolean centered = input.isZeroCentered();
		double[][] output = Cepstrum.compute(r, input.getImaginary(), centered, width, height, inverse, mode);
		String prefix = inverse ? "Inverse " : switch (mode) {
			case MAGNITUDE -> "";
			case COMPLEX -> "Complex ";
			case LEGACY -> "Legacy ";
		};
		String name = prefix + "Cepstrum{" + input.getCompactDescriptor() + "}";
		if (input instanceof Function2D) {
			return FunctionFactory.createFunction2D(output[0], output[1], centered, name, width, height);
		}
		return FunctionFactory.createFunction1D(output[0], output[1], centered, name);
	}

	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		super.initTypeModel(model);
		model.setName("Cepstrum");
		model.setDocPath("/operationdoc/cepstrum.html");
	}

	@Override
	public String getOpIconPath() {
		return "/operationIcons/CepstrumOp.png";
	}
}
