package signals.action;

import java.awt.event.ActionEvent;
import signals.functionterm.PoissonProcessFunctionTerm1D;
import signals.functionterm.PoissonProcessFunctionTerm1D.Sampling;

/** A matched complex pair. Both parts use the same occupied bins and phase angles. */
@SuppressWarnings("serial")
public class NewComplexPoissonProcess1DAction extends NewComplexFunctionAction {
    public NewComplexPoissonProcess1DAction() {
        super("New 1D Complex Poisson Process");
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        var prototype = new PoissonProcessFunctionTerm1D();
        var real = (PoissonProcessFunctionTerm1D) prototype.getDefaultInstance();
        var imaginary = (PoissonProcessFunctionTerm1D) prototype.getDefaultInstance();
        real.setSampling(Sampling.REAL);
        imaginary.setSampling(Sampling.IMAGINARY);
        addReImFunction1D(real, imaginary, "complex Poisson process");
    }
}
