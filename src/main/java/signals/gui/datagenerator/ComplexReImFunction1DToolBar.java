package signals.gui.datagenerator;

import signals.core.Function;
import signals.core.Function1D;
import signals.core.FunctionPart1D;
import signals.functionterm.AnalyticFunctionTerm1D;
import signals.functionterm.ChirpFunctionTerm1D;
import signals.functionterm.CosineFunctionTerm1D;
import signals.functionterm.PoissonProcessFunctionTerm1D;
import signals.functionterm.SineChirpFunctionTerm1D;
import signals.functionterm.SineFunctionTerm1D;

/**
 * 
 * @author julietbernstein
 *
 * Used for complex functions where the real and imaginary parts are linked in width, center, and amplitude
 *
 */
@SuppressWarnings("serial")
public class ComplexReImFunction1DToolBar extends ReImFunction1DToolBar {

	public ComplexReImFunction1DToolBar(Function function) {
		super(function);
		// TODO Auto-generated constructor stub
	}
	
	@Override
	public void showEditor(boolean newState, FunctionPart1D part) {
		
		super.showEditor(newState, part);
		
		AnalyticFunctionTerm1D term = (AnalyticFunctionTerm1D) part.getTermsList().get(0);
		
		if( term instanceof CosineFunctionTerm1D || term instanceof SineFunctionTerm1D ) {
			
			editor.setDocPath("/functiondoc/complexsinusoid.html");
			
		} else if( term instanceof ChirpFunctionTerm1D || term instanceof SineChirpFunctionTerm1D) {
			
			editor.setDocPath("/functiondoc/complexchirp.html");
		} else if (term instanceof PoissonProcessFunctionTerm1D) {
			editor.setDocPath("/functiondoc/poissonprocess.html");
		}
	
	}

	@Override
	public boolean isEditable() {
	
		return false; 
	}

	@Override
	public void GUIEventOccurred(GUIEvent e) {
		if (e.getDescriptor() == GUIEvent.Descriptor.INDICES_MODIFIED_1D) {
			super.GUIEventOccurred(e);
			return;
		}
		boolean editReal = EDIT_A.equals(openTab);
		if (!editReal && !EDIT_B.equals(openTab)) return;

		var signal = (Function1D) function;
		var edited = editor.getFunctionPart1D();
		var other = editReal ? signal.getPartB() : signal.getPartA();
		var from = (AnalyticFunctionTerm1D) edited.getTermsList().getFirst();
		var to = (AnalyticFunctionTerm1D) other.getTermsList().getFirst();
		if (from.hasWidth()) to.setWidth(from.getWidth());
		if (from.hasAmplitude()) to.setAmplitude(from.getAmplitude());
		if (from.hasCenter()) to.setCenter(from.getCenter());
		if (from.hasInitialPhase()) to.setInitialPhase(from.getInitialPhase());
		if (from.hasOrder()) to.setOrder(from.getOrder());
		if (from instanceof PoissonProcessFunctionTerm1D source && to instanceof PoissonProcessFunctionTerm1D target) {
			target.setWidth(source.getWidth()); // The rate is not a geometric width.
			target.setSeed(source.getSeed());
		}
		signal.setPartA(editReal ? edited : other);
		signal.setPartB(editReal ? other : edited);
		refreshLibrary();
	}
}
