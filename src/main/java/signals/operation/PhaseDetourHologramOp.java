package signals.operation;

import java.awt.image.renderable.ParameterBlock;

import signals.core.CombineOpsRule;
import signals.core.DataGeneratorTypeModel;
import signals.core.Function;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.UnaryOperation;
import signals.functionterm.RandomPhaseFunctionTerm2D;
import signals.gui.operation.CGHOptionsPanel;
import signals.gui.operation.OperationOptionsPanel;

public class PhaseDetourHologramOp extends UnaryOperation {

	public PhaseDetourHologramOp() {
		super();
		// TODO Auto-generated constructor stub
	}

	public PhaseDetourHologramOp(ParameterBlock paramBlock, int priority) {
		super(paramBlock, priority);
		// TODO Auto-generated constructor stub
	}

	public static final int MAX_PHASE_SEED = 100000;
	private int phaseSeed = 1;
	boolean randomPhase;
	boolean errorDiffusion; 
	boolean widerApertures; 

	public boolean isWiderApertures() {
		return widerApertures;
	}

	public void setWiderApertures(boolean widerApertures) {
		this.widerApertures = widerApertures;
	}

	public PhaseDetourHologramOp(ParameterBlock paramBlock) {
		super(paramBlock, CombineOpsRule.UNARY_OP_TIER_2);
	}

	public int getPhaseSeed() {
		return phaseSeed;
	}

	public void setPhaseSeed(int seed) {
		if (seed < 0 || seed > MAX_PHASE_SEED) throw new IllegalArgumentException("Invalid phase seed.");
		phaseSeed = seed;
	}

	public boolean isRandomPhase() {
		return randomPhase;
	}

	public OperationOptionsPanel getOptionsInterface() {
		
		return new CGHOptionsPanel(this); 
	}

	public void setRandomPhase(boolean randomPhase) {
		this.randomPhase = randomPhase;
	}


	public boolean isErrorDiffusion() {
		return errorDiffusion;
	}


	public void setErrorDiffusion(boolean errorDiffusion) {
		this.errorDiffusion = errorDiffusion;
	}

	@Override
	public Function create(Function input) { //Input is a 2D function

		double[] magnitude = input.getReal();
		Function2D f2D = (Function2D) input;
		int xDimension = f2D.getDimensionX();
		int yDimension = f2D.getDimensionY();
		double[] phase;
		if (randomPhase) {
			var generator = (RandomPhaseFunctionTerm2D) new RandomPhaseFunctionTerm2D(null).getDefaultInstance();
			generator.getFunctionTerm1D().setSeed(phaseSeed);
			phase = generator.create(xDimension, yDimension, input.isZeroCentered());
		} else {
			phase = new double[magnitude.length];
		}

        // The hologram is centered. Reorder a corner-origin object's samples before
        // assigning that origin, so physical coordinates survive the preparation.
        if (!input.isZeroCentered()) {
            magnitude = ArrayUtilities.translate2D(magnitude, xDimension, yDimension, xDimension / 2, yDimension / 2);
            if (randomPhase) phase = ArrayUtilities.translate2D(phase, xDimension, yDimension, xDimension / 2, yDimension / 2);
        }

		Function inputFunction = FunctionFactory.createMagPhaseFunction2D(
				magnitude, phase, true, "", xDimension, yDimension);

		Function transform = Transforms.fft2D(inputFunction, true, Transforms.NORMALIZE_NONE); 

        double[] hologram = HologramEncoding.encode(transform.getReal(), transform.getImaginary(),
                xDimension, yDimension, errorDiffusion, widerApertures);
        return FunctionFactory.createFunction2D(hologram, new double[hologram.length], true,
                randomPhase ? "Phase Detour Hologram (seed " + phaseSeed + ")" : "Phase Detour Hologram",
                xDimension * 8, yDimension * 8);
    }

	/* (non-Javadoc)
	 * @see signals.core.AnalyticFunctionTerm1D#initTypeModel(signals.core.DataGeneratorTypeModel)
	 */
	@Override
	public void initTypeModel(DataGeneratorTypeModel model) {

		super.initTypeModel(model);
//		model.setLargeIcon("/operationIcons/HologramLarge.png");
//		model.setSmallIcon("/operationIcons/HologramSmall.png");
		model.setName("Phase Detour Hologram");
		
		model.setDocPath("/operationdoc/phase-detour-hologram.html");
	}

	@Override
	public String getOpIconPath() {

		return "/operationIcons/HologramOp.png"; 
	}

}
