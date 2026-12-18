package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import javax.media.jai.Interpolation;
import javax.swing.SpinnerNumberModel;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.StringConversions;
import signals.core.UnaryOperation;
import signals.gui.operation.InterpolationOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.RotationOptionsPanel;

/*
 * Parameter block contains the rotation angle in degrees
 */
public class RotateOp2D extends UnaryOperation implements InterpolationUser, ParametricOperation {
	
	int interpolation; 
	public double angle;
	private boolean counterclockwise, samplePivot;
	
	public RotateOp2D() {
		super();
		// TODO Auto-generated constructor stub
	}

	public RotateOp2D(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}

	/* (non-Javadoc)
	 * @see signals.core.Operation#getOptionsInterface()
	 */
	@Override
	public OperationOptionsPanel getOptionsInterface() {
		
		OperationOptionsPanel compoundPanel = new OperationOptionsPanel( this ); 
		compoundPanel.add( new InterpolationOptionsPanel( this )); 
		compoundPanel.add(new RotationOptionsPanel(this));
		return compoundPanel;
	}

	public RotateOp2D(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
		interpolation = Interpolation.INTERP_BILINEAR;
		angle = 90; 
	}

	/**
	 * @return the interpolation
	 */
	public int getInterpolation() {
		return interpolation;
	}

	/**
	 * @param interpolation the interpolation to set
	 */
	public void setInterpolation(int interpolation) {
		this.interpolation = interpolation;
	}
	
	public boolean isCounterclockwise() { return counterclockwise; }
	public void setCounterclockwise(boolean enabled) { counterclockwise = enabled; }
	public boolean isSamplePivot() { return samplePivot; }
	public void setSamplePivot(boolean enabled) { samplePivot = enabled; }

	@Override
	public Function create(Function input) {
		Function2D image = (Function2D)input;
		int width = image.getDimensionX(), height = image.getDimensionY();
		// Twice the pivot in zero-based screen pixels, independent of axis labels.
		int px = samplePivot ? 2 * (width / 2) : width - 1;
		int py = samplePivot ? 2 * (height / 2) : height - 1;
		double degrees = counterclockwise ? -angle : angle;
		double turn = Math.IEEEremainder(degrees, 360);
		double[] real, imaginary;
		if (turn == 0 || Math.abs(turn) == 180 || (Math.abs(turn) == 90 && (px & 1) == (py & 1))) {
			real = exactTurn(input.getReal(), width, height, px, py, turn);
			imaginary = exactTurn(input.getImaginary(), width, height, px, py, turn);
		} else {
			real = new double[width * height];
			imaginary = new double[width * height];
			resample(input, width, height, px / 2., py / 2., turn, real, imaginary);
		}
		String label = "Rotate [" + StringConversions.parameter(angle) + "°, positive "
				+ (counterclockwise ? "counterclockwise" : "clockwise") + ", "
				+ (samplePivot ? "Center sample" : "Image midpoint") + ", "
				+ InterpolationUser.label(interpolation) + "](" + input.getCompactDescriptor() + ")";
		return FunctionFactory.createFunction2D(real, imaginary, input.isZeroCentered(), label, width, height);
	}

	private static double[] exactTurn(double[] source, int width, int height, int px, int py, double turn) {
		if (turn == 0) return source.clone();
		double[] result = new double[source.length];
		if (Math.abs(turn) == 180) {
			// An even axis drops its first sample when pivoting about the center sample.
			int left = px - width + 1, top = py - height + 1;
			for (int y = top; y < height; y++) {
				int from = (py - y) * width + px;
				for (int x = left; x < width; x++) result[y * width + x] = source[from - x];
			}
			return result;
		}

		// The turned rectangle has height columns and width rows. Intersect
		// its new position with the fixed canvas before walking each row.
		boolean clockwise = turn > 0;
		int difference = (px - py) / 2, sum = (px + py) / 2;
		int left = clockwise ? sum - height + 1 : difference;
		int top = clockwise ? -difference : sum - width + 1;
		int first = Math.max(0, left), last = Math.min(width, left + height);
		int step = clockwise ? -width : width;
		int firstRow = clockwise ? height - 1 - (first - left) : first - left;
		for (int y = Math.max(0, top); y < Math.min(height, top + width); y++) {
			int column = clockwise ? y - top : width - 1 - (y - top);
			int from = firstRow * width + column;
			for (int x = first; x < last; x++, from += step) result[y * width + x] = source[from];
		}
		return result;
	}

	/** Rotate the two channels at identical sample positions. On a fractional
	 * axis keep Java's full-footprint rule. On an exact axis the only tap
	 * required is the coincident sample, including either endpoint. */
	private void resample(Function input, int width, int height, double cx, double cy,
			double turn, double[] real, double[] imaginary) {
		double[] r = input.getReal(), i = input.getImaginary();
		double sin = sineDegrees(turn), cos = sineDegrees(90 - Math.abs(turn));
		double[] wx = new double[4], wy = new double[4];
		for (int row = 0; row < height; row++) {
			double dy = row - cy;
			for (int col = 0; col < width; col++) {
				// Trace this output center back to the original top-first raster.
				double dx = col - cx;
				double x = cx + (cos * dx + sin * dy);
				double y = cy + (cos * dy - sin * dx);
				if (interpolation == Interpolation.INTERP_NEAREST) {
					x = Math.round(x);
					y = Math.round(y);
				}
				if (x < 0 || x > width - 1 || y < 0 || y > height - 1) continue;

				int ix = (int)x, iy = (int)y, out = row * width + col;
				if (x == ix && y == iy) {
					real[out] = r[iy * width + ix];
					imaginary[out] = i[iy * width + ix];
					continue;
				}
				int nx = weights(x - ix, wx), ny = weights(y - iy, wy);
				int left = nx == 4 ? ix - 1 : ix;
				int top = ny == 4 ? iy - 1 : iy;
				if (left < 0 || left + nx > width || top < 0 || top + ny > height) continue;

				double re = 0, im = 0;
				for (int j = 0; j < ny; j++) {
					int start = (top + j) * width + left;
					for (int k = 0; k < nx; k++) {
						double weight = wx[k] * wy[j];
						re += weight * r[start + k];
						im += weight * i[start + k];
					}
				}
				real[out] = re;
				imaginary[out] = im;
			}
		}
	}

	// Use the same magnitude for sine and cosine at 45 degrees. Halfway
	// positions at 30, 60 and mixed-parity 90 degree turns are exact too.
	private static double sineDegrees(double degrees) {
		double acute = Math.abs(degrees);
		if (acute > 90) acute = 180 - acute;
		return Math.copySign(acute == 30 ? .5 : Math.sin(Math.toRadians(acute)), degrees);
	}

	private int weights(double t, double[] w) {
		if (t == 0) {
			w[0] = 1;
			return 1;
		}
		double u = 1 - t;
		if (interpolation == Interpolation.INTERP_BILINEAR) {
			w[0] = u;
			w[1] = t;
			return 2;
		}
		// Evaluate the two existing cubic convolution kernels at the actual
		// fractional coordinate, without rounding to a table entry.
		double a = interpolation == Interpolation.INTERP_BICUBIC ? -.5 : -1;
		w[0] = a * t * u * u;
		w[1] = u * (1 + t - (a + 2) * t * t);
		w[2] = t * (1 + u - (a + 2) * u * u);
		w[3] = a * u * t * t;
		return 4;
	}

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {
		
		super.initTypeModel(model);
//		model.setLargeIcon("/operationIcons/RotateLarge.png");
//		model.setSmallIcon("/operationIcons/RotateSmall.png");
		model.setName("Rotate");
		
		Class[] param_classes = { Double.class};
		model.setParamClasses( param_classes );
		
		//default paramNames
		String[] param_names = { "Angle (°)" };
		model.setParamNames( param_names );
		
		Object[] param_defaults = { new Double(90) }; 
		model.setParamDefaults( param_defaults );
		
		SpinnerNumberModel angleSpinnerModel = new SpinnerNumberModel( 90, -100000.0, 100000.0, 1);
		
		SpinnerNumberModel[] spinnerModels = { angleSpinnerModel };
		model.setSpinnerModels(spinnerModels);
		
		model.setDocPath("/operationdoc/rotate.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/RotateOp.png"; 
	}

	public int getNumParams() {
	
		return 1;
	}

	public String getParamDescriptor() {
		return (counterclockwise ? "Counterclockwise" : "Clockwise")
				+ (samplePivot ? " around the center sample" : " around the image midpoint");
	}

	public String getParamName(int index) {
	
		return "Angle (°)";
	}

	public double getValue(int index) {

		return angle;
	}

	public void setValue(int index, double value) {
		
		angle = value; 
	}

}
