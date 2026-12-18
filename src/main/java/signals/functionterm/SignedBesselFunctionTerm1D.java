package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

/** Keep the sign of the scaled displacement from the center for odd Bessel orders. */
public final class SignedBesselFunctionTerm1D extends BesselFunctionTerm1D {
    public SignedBesselFunctionTerm1D() {}

    public SignedBesselFunctionTerm1D(ParameterBlock paramBlock) {
        super(paramBlock);
    }

    @Override
    protected boolean signedArgument() {
        return true;
    }
}
