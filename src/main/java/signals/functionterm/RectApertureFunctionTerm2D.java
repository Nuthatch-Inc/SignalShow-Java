package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

import javax.swing.SpinnerNumberModel;

import signals.core.DataGeneratorTypeModel;

public class RectApertureFunctionTerm2D extends AnalyticFunctionTerm2D {

	private boolean weightedEdges;

	public boolean isWeightedEdges() { return weightedEdges; }
	public void setWeightedEdges(boolean weighted) { weightedEdges = weighted; }

	@Override
	public RectApertureFunctionTerm2D getInstance(ParameterBlock block) {
		var copy = new RectApertureFunctionTerm2D(block);
		copy.weightedEdges = weightedEdges;
		return copy;
	}

	public RectApertureFunctionTerm2D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public RectApertureFunctionTerm2D(ParameterBlock paramBlock) {
		super(paramBlock);
	}
	
	@SuppressWarnings("unchecked")
	public void initTypeModel(DataGeneratorTypeModel model) {

		super.initTypeModel(model);
		
		model.setName("Rectangular Aperture");
		
		Class[] param_classes = { Double.class, Double.class, Double.class, Double.class, Double.class };
		model.setParamClasses( param_classes );
		
		String[] param_names = { "Amplitude", "X-Center", "Y-Center", "Half-width", "Half-height" };
		model.setParamNames( param_names );
		
		Object[] param_defaults = { new Double( 1.0 ), new Double( 0.0 ), new Double( 0.0 ), 
				new Double( 64.0 ), new Double( 64.0 ) };
		model.setParamDefaults( param_defaults );
		
		SpinnerNumberModel amplitudeSpinnerModel = new SpinnerNumberModel( 1.0, -100000.0, 100000.0, 0.1);
		SpinnerNumberModel xCenterSpinnerModel = new SpinnerNumberModel( 0.0, -100000.0, 100000.0, 1.0);
		SpinnerNumberModel yCenterSpinnerModel = new SpinnerNumberModel( 0.0, -100000.0, 100000.0, 1.0);
		SpinnerNumberModel widthSpinnerModel = new SpinnerNumberModel( 64.0, 0, 100000.0, 1.0);
		SpinnerNumberModel heightSpinnerModel = new SpinnerNumberModel( 64.0, 0, 100000.0, 1.0);
		
		SpinnerNumberModel[] spinnerModels = { amplitudeSpinnerModel, xCenterSpinnerModel, yCenterSpinnerModel,
								widthSpinnerModel, heightSpinnerModel };
		model.setSpinnerModels(spinnerModels);
		model.setDocPath("/functiondoc/RectAperture.html");
	}
	
	@Override
	public double[] create(int columns, int rows, boolean centered) {
		int xOrigin = centered ? columns / 2 : 0, yOrigin = centered ? rows / 2 : 0;
		double x0 = getCenterX(), y0 = getCenterY();
		double width = getWidth(), height = getHeight(), amplitude = getAmplitude();
		double[] image = new double[columns * rows];
		double[] horizontal = new double[columns];
		// Compare positions on the physical grid. Adding a large array
		// offset to a fractional boundary could move it onto a sample.
		for (int x = 0; x < columns; x++) {
			double factor = weight(x - xOrigin, x0, width);
			if (factor != 0) horizontal[x] = amplitude * factor;
		}
		for (int row = 0; row < rows; row++) {
			double vertical = weight(rows - 1 - row - yOrigin, y0, height);
			if (vertical == 0) continue;
			if (vertical == 1) {
				System.arraycopy(horizontal, 0, image, row * columns, columns);
			} else {
				for (int x = 0; x < columns; x++) image[row * columns + x] = vertical * horizontal[x];
			}
		}
		return image;
	}

	private double weight(double coordinate, double center, double halfExtent) {
		double distance = coordinate - center;
		if (Math.abs(distance) < halfExtent) return 1;
		if (Math.abs(distance) > halfExtent) return 0;
		// A rounded subtraction can look exactly on the edge. Recover the
		// residual so only true edge samples receive half weight.
		double shift = distance - coordinate;
		double residual = (coordinate - (distance - shift)) + (-center - shift);
		if (residual == 0) return weightedEdges ? .5 : 1;
		return (distance < 0) == (residual < 0) ? 0 : 1;
	}

	@Override
	public String getEquation(String[] variables) {
		return amplitudeMultiplierString() + (weightedEdges ? "Rectangle (half edges)" : "Rectangle");
	}

	@Override
	public boolean hasHeight() {
		return true;
	}

	@Override
	public boolean hasWidth() {
		return true;
	}

}
