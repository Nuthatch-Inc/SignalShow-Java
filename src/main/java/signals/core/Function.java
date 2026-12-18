package signals.core;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.lang.ref.SoftReference;
import java.util.Objects;
import java.util.List;

import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.DataFunctionTerm2D;
import signals.functionterm.SeparableFunctionTerm2D;
import signals.gui.ThumbnailGraphic;
import signals.gui.ThumbnailProducer;
import signals.gui.datagenerator.FunctionToolBar;
import signals.operation.ArrayMath;

/**
 * Represents a 1D or 2D complex function in terms of real and imaginary parts or magnitude and phase. 
 * @author Juliet
 */
public abstract class Function implements ThumbnailProducer, Showable, FunctionProducer {
	
	//cached data
	protected SoftReference<double[]> real, imaginary, magnitude, phase;
	
	//descriptor for tool tips
	protected String descriptor;
	
	//thumbnail graphic 
	protected ThumbnailGraphic thumbnailGraphic;
	
	//whether or not this function is zero centered
	boolean zeroCentered;
	
	//thumbnail sizes
	Dimension largeThumbnailSize, smallThumbnailSize;
	
	//true if this function was created with an operation, so it has a custom equation
	boolean hasCustomEquation; 
	String customEquation; 
	
	long ID;  
	
	//if the function is defined as complex, real and imaginary parts are edited together
	Constants.FunctionType type; 
	
	String showState; 
	
	//true if this function has not yet been edited
	boolean newState; 
	
	/**
	 * Creates a new function with given descriptor
	 * @param descriptor
	 */
	public Function(String descriptor, boolean zeroCentered) {

		this.descriptor = descriptor;
		this.zeroCentered = zeroCentered;
		hasCustomEquation = false;
		ID = Core.getFunctionCreationOptions().getNextID(); 
		type = Constants.FunctionType.NOT_COMPLEX; 
		showState = FunctionToolBar.EDIT_A; 
		newState = true; 
	
	}

	public Constants.FunctionType getType() {
		return type;
	}

	public void setType(Constants.FunctionType type) {
		this.type = type;
	}

	public abstract Function clone(); 

	protected <T extends Function> T initializeCopy(T copy) {
		copy.type = type;
		copy.newState = false;
		return copy;
	}

	
	/** A channel can stay empty, or contain an expression under construction. */
	public interface Part {
		CombineTermsRule getCombineTermsRule();
		List<?> getTermsList();

		default String problem() {
			var terms = getTermsList();
			String syntax = getCombineTermsRule().problem(terms.size());
			if (syntax != null) return syntax;
			// A Data placeholder draws as zero while the student chooses a file.
			// It is distinct from an unused channel or a file containing zeros.
			for (int i = 0; i < terms.size(); i++) {
				Object term = terms.get(i);
				String axis = "";
				if (term instanceof SeparableFunctionTerm2D product) {
					if (unloaded(product.getFunctionTerm1DA())) axis = product.getPartAName();
					else if (unloaded(product.getFunctionTerm1DB())) axis = product.getPartBName();
					else continue;
				} else if (!unloaded(term)) continue;
				return "Load samples for Data term " + (i + 1)
						+ (axis.isEmpty() ? "" : " (" + axis + ")") + " or remove it.";
			}
			return null;
		}

		private static boolean unloaded(Object term) {
			return term instanceof DataFunctionTerm1D curve && !curve.hasData()
					|| term instanceof DataFunctionTerm2D image && !image.hasData();
		}
	}

	public abstract Part getPartA();
	public abstract Part getPartB();

	/** Identify the source and channel even when saving a downstream calculation. */
	public String editProblem() {
		String message = getPartA().problem();
		boolean first = message != null;
		if (!first) message = getPartB().problem();
		if (message == null) return null;
		boolean polar = this instanceof MagPhaseFunction1D || this instanceof MagPhaseFunction2D;
		String channel = polar ? (first ? "Magnitude" : "Phase") : (first ? "Real Part" : "Imaginary Part");
		String name = getDescriptor();
		return channel + " — " + message + (name == null || name.isBlank() ? "" : "\nSignal “" + name + "”");
	}

	/** Keep the editable definition in the library, withholding unfinished samples. */
	@Override public Function getFunction() {
		return getPartA().problem() == null && getPartB().problem() == null ? this : null;
	}

	public void freeMemory() {
		
		real = null; 
		imaginary = null; 
		magnitude = null; 
		phase = null; 
	
	}

	public long getID() {
		return ID;
	}
	
	public void modifyID() {
		
		ID = Core.getFunctionCreationOptions().getNextID(); 
	}

	/**
	 * @return the descriptor
	 */
	public String getDescriptor() {
	
		return descriptor; 
	}
	
	public String getShowState() {
		return showState;
	}

	public void setShowState(String showState) {
		this.showState = showState;
	}

	public void setDirty() {
		
		thumbnailGraphic.setDirty(); 
	}
	
	/**
	 * @param descriptor the descriptor to set
	 */
	public void setDescriptor(String descriptor) {
		if (Objects.equals(this.descriptor, descriptor)) return;
		this.descriptor = descriptor;
		// A sampled result can still carry its old imported name as an equation.
		if (hasCustomEquation && !Objects.equals(customEquation, descriptor)) {
			hasCustomEquation = false;
			customEquation = null;
		}
		// Linked calculations cache their displayed expressions with their samples.
		modifyID();
	}

	public double[] getPart( Constants.Part part ) {
		
		double[] toReturn = null; 
		
		switch( part ) {
		
		case REAL_PART:
			 toReturn = getReal(); 
			break; 
		case IMAGINARY_PART: 
			 toReturn = getImaginary();
			break; 
		case MAGNITUDE: 
			 toReturn = getMagnitude();
			break; 
		case PHASE: 
			 toReturn = getPhase();
			break;
		case LOG_MAGNITUDE: 
			toReturn = ArrayMath.log10( getMagnitude() ); 
			break; 
		case LOG_SQUARED_MAGNITUDE: 
			toReturn = ArrayMath.log10(getSquaredMagnitude());
			break; 
		case SQUARED_MAGNITUDE: 
			toReturn = getSquaredMagnitude(); 
			break; 
		case UNWRAPPED_PHASE: 
			toReturn = getUnwrappedPhase(); 
			break; 
		}
		
		return toReturn;
	}
	
	// Hold the result of a successful lookup even if the cache is cleared next.
	private static double[] cachedSamples(SoftReference<double[]> reference) {
		return reference == null ? null : reference.get();
	}

	/**
	 * 
	 * @return the real part of this function
	 */
	public double[] getReal() {
		double[] samples = cachedSamples(real);
		if (samples == null) {
			samples = createReal();
			real = new SoftReference<>(samples);
		}
		return samples;
	}
	
	
	/**
	 * 
	 * @return the imaginary part of this function
	 */
	public double[] getImaginary() {
		double[] samples = cachedSamples(imaginary);
		if (samples == null) {
			samples = createImaginary();
			imaginary = new SoftReference<>(samples);
		}
		return samples;
	}
	
	/**
	 * 
	 * @return the magnitude of this function
	 */
	public double[] getMagnitude() {
		double[] samples = cachedSamples(magnitude);
		if (samples == null) {
			samples = createMagnitude();
			magnitude = new SoftReference<>(samples);
		}
		return samples;
	}
	
	/**
	 * 
	 * @return the phase of this function
	 */
	public double[] getPhase() {
		double[] samples = cachedSamples(phase);
		if (samples == null) {
			samples = createPhase();
			phase = new SoftReference<>(samples);
		}
		return samples;
	}
	
	public abstract double[] getUnwrappedPhase(); 
	
	public double[] getSquaredMagnitude() {
		
		double[] magnitude = getMagnitude(); 
		double[] squaredMagnitude = new double[magnitude.length]; 
		for( int i = 0; i < magnitude.length; ++i ) {
			
			squaredMagnitude[i] = magnitude[i]*magnitude[i];
		}
		
		return squaredMagnitude; 
		
	}

	protected abstract double[] createReal(); 
	protected abstract double[] createImaginary(); 
	protected abstract double[] createMagnitude(); 
	protected abstract double[] createPhase(); 
	
	/**
	 * @return the zeroCentered
	 */
	public boolean isZeroCentered() {
		return zeroCentered;
	}

	/**
	 * @param zeroCentered the zeroCentered to set
	 */
	public void setZeroCentered(boolean zeroCentered) {
		this.zeroCentered = zeroCentered;
		thumbnailGraphic.setDirty();
		modifyID();
	}
	
	/**
	 * paints a small representation of this function to a graphics context
	 * @param g the graphics context on which to paint this function
	 */
	public void paintSmallGraphic( Graphics2D g ) {
		
		if (getFunction() != null) thumbnailGraphic.paintSmallGraphic(g);
	}
	
	/**
	 * paints a large representation of this function to a graphics context
	 * @param g the graphics context on which to paint this function
	 */
	public void paintLargeGraphic( Graphics2D g ) {
		
		if (getFunction() != null) thumbnailGraphic.paintLargeGraphic(g);
	}
	
	public void paintGraphic( Graphics2D g, int w, int h ) {
		
		if (getFunction() != null) thumbnailGraphic.paintGraphic(g, w, h);
	}	
	
	public Dimension getLargeThumbailSize() {
		
		return largeThumbnailSize; 
	}


	public Dimension getSmallThumbnailSize() {
	
		return smallThumbnailSize;
	}
	
	public String getCompactDescriptor() {
	
		if( hasCustomEquation ) return customEquation; 
		if( descriptor == null || descriptor.equals("") ) return getEquation();
		return descriptor; 
	}
	
	public String getLongDescriptor() {
		
		if( hasCustomEquation ) return customEquation; 
		return descriptor +'[' + getIndependentVariables() + "] = " + getEquation(); 
	}
	public abstract String getIndependentVariables();
	public abstract String getEquation();
	public void setEquation( String customEquation ) {
		
		hasCustomEquation = true; 
		this.customEquation = customEquation;
	}
}
