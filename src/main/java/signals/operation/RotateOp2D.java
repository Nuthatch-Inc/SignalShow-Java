package signals.operation;

import java.awt.Rectangle;
import java.awt.image.Raster;
import java.awt.image.renderable.ParameterBlock;

import javax.media.jai.Interpolation;
import javax.media.jai.InterpolationTable;
import javax.media.jai.JAI;
import javax.media.jai.PlanarImage;
import javax.swing.SpinnerNumberModel;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;
import signals.gui.operation.InterpolationOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;
import signals.gui.operation.RotationOptionsPanel;
import signals.gui.plot.ImageDisplayMath;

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
			// JAI measures positions from the outer edges of pixels.
			ParameterBlock pb = new ParameterBlock();
			pb.add((px + 1) / 2f);
			pb.add((py + 1) / 2f);
			pb.add((float)Math.toRadians(degrees));
			pb.add(rotationInterpolation(interpolation));
			pb.addSource(ImageDisplayMath.data2Image(input.getReal(), width, height));
			real = copyToCanvas(JAI.create("rotate", pb), width, height);
			pb.setSource(ImageDisplayMath.data2Image(input.getImaginary(), width, height), 0);
			imaginary = copyToCanvas(JAI.create("rotate", pb), width, height);
		}
		return FunctionFactory.createFunction2D(real, imaginary, input.isZeroCentered(),
				"Rot{" + input.getCompactDescriptor() + "}", width, height);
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

    private static Interpolation rotationInterpolation(int type) {
        Interpolation kernel = InterpolationFactory.create(type);
        if (type != Interpolation.INTERP_BICUBIC) return kernel;
        // JAI's specialized AffineBicubic double path misweights individual pixels.
        // Supplying the identical cubic coefficients as a table uses its general affine path.
        InterpolationTable t = (InterpolationTable)kernel;
        return new InterpolationTable(t.getLeftPadding(), t.getTopPadding(), t.getWidth(), t.getHeight(),
                t.getSubsampleBitsH(), t.getSubsampleBitsV(), t.getPrecisionBits(),
                t.getHorizontalTableDataDouble(), t.getVerticalTableDataDouble());
    }

	/** Keep the input canvas, leaving uncovered pixels zero after rotation. */
	private static double[] copyToCanvas(PlanarImage image, int width, int height) {
		double[] result = new double[width * height];
		// A quarter turn makes a rectangular image narrower in one direction.
		// JAI Crop rejects a canvas extending beyond the rotated image bounds.
		Rectangle overlap = new Rectangle(0, 0, width, height).intersection(image.getBounds());
		if (!overlap.isEmpty()) {
			Raster raster = image.getData(overlap);
			double[] row = new double[overlap.width];
			for (int y = overlap.y; y < overlap.y + overlap.height; y++) {
				raster.getSamples(overlap.x, y, overlap.width, 1, 0, row);
				System.arraycopy(row, 0, result, y * width + overlap.x, overlap.width);
			}
		}
		return result;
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
