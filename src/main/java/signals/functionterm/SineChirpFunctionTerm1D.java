package signals.functionterm;

import java.awt.image.renderable.ParameterBlock;

/** Imaginary channel of a linked chirp, with the same phase and controls as the real channel. */
public class SineChirpFunctionTerm1D extends ChirpFunctionTerm1D {
    public SineChirpFunctionTerm1D() { super(); }
    public SineChirpFunctionTerm1D(ParameterBlock block) { super(block); }

    @Override boolean sine() { return true; }
}
