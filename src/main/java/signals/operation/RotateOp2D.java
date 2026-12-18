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
import signals.gui.operation.ParameterOptionsPanel;
import signals.gui.plot.ImageDisplayMath;

/*
 * Parameter block contains the rotation angle in degrees
 */
public class RotateOp2D extends UnaryOperation implements InterpolationUser, ParametricOperation {
	
	int interpolation; 
	public double angle; 
	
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
		compoundPanel.add( new ParameterOptionsPanel(this)); 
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
	
	@Override
	public Function create(Function input) {
		
		Function2D f2D = (Function2D)input; 
		
 	    float centerX = f2D.getDimensionX()/2f; 
 	    float centerY = f2D.getDimensionY()/2f;  
 	    
 	   double[] inputReal = input.getReal(); 
 	   double[] inputImag = input.getImaginary(); 
 	    
		// JAI approximates rotations about half-integer image coordinates.
		// Copy samples directly when the rotated lattice hits pixel centers.
		int width = f2D.getDimensionX(), height = f2D.getDimensionY();
		double turn = Math.IEEEremainder(angle, 360);
		if (turn == 0 || Math.abs(turn) == 180 || (Math.abs(turn) == 90 && (width & 1) == (height & 1))) {
			return FunctionFactory.createFunction2D(
					exactTurn(inputReal, width, height, turn), exactTurn(inputImag, width, height, turn),
					input.isZeroCentered(), "Rot{" + input.getCompactDescriptor() + "}", width, height);
		}

 	    //rotate the real part
 	    ParameterBlock pb = new ParameterBlock();
		pb.addSource( ImageDisplayMath.data2Image(inputReal, f2D.getDimensionX(), f2D.getDimensionY()));  
		pb.add(centerX);  
		pb.add(centerY);  
		pb.add((float)Math.toRadians(angle));  
		pb.add(rotationInterpolation(interpolation));
		PlanarImage rotatedImageReal = JAI.create("rotate", pb);
		
		//rotate the imaginary part
		pb.setSource(ImageDisplayMath.data2Image(inputImag, 
				f2D.getDimensionX(), f2D.getDimensionY()), 0); 
		PlanarImage rotatedImageImag = JAI.create("rotate", pb);
		
		double[] realData = copyToCanvas(rotatedImageReal, f2D.getDimensionX(), f2D.getDimensionY());
		double[] imagData = copyToCanvas(rotatedImageImag, f2D.getDimensionX(), f2D.getDimensionY());
		
		return FunctionFactory.createFunction2D(realData, imagData, input.isZeroCentered(), 
				"Rot{"+input.getCompactDescriptor()+"}", f2D.getDimensionX(), f2D.getDimensionY()); 
		
	}

	private static double[] exactTurn(double[] source, int width, int height, double turn) {
		if (turn == 0) return source.clone();
		double[] result = new double[source.length];
		if (Math.abs(turn) == 180) {
			for (int i = 0; i < source.length; i++) result[i] = source[source.length - 1 - i];
			return result;
		}
		// The overlap of the rotated image and its original canvas is a
		// centered square. Positive angles are clockwise in screen order.
		int side = Math.min(width, height);
		int left = (width - side) / 2, top = (height - side) / 2;
		for (int y = 0; y < side; y++) {
			for (int x = 0; x < side; x++) {
				int fromX = turn > 0 ? y : side - 1 - y;
				int fromY = turn > 0 ? side - 1 - x : x;
				result[(top + y) * width + left + x] = source[(top + fromY) * width + left + fromX];
			}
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
		String[] param_names = { "Clockwise (°)" };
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
		return "Rotate around the image center";
	}

	public String getParamName(int index) {
	
		return "Clockwise (°)";
	}

	public double getValue(int index) {

		return angle;
	}

	public void setValue(int index, double value) {
		
		angle = value; 
	}

}
