package signals.operation;

import javax.media.jai.Interpolation;

public interface InterpolationUser {

	public int getInterpolation(); 
	public void setInterpolation( int interpolation );

	static String label(int mode) {
		return switch (mode) {
			case Interpolation.INTERP_NEAREST -> "Nearest Neighbor";
			case Interpolation.INTERP_BILINEAR -> "Bilinear";
			case Interpolation.INTERP_BICUBIC -> "Bicubic";
			case Interpolation.INTERP_BICUBIC_2 -> "Bicubic (sharper)";
			default -> throw new IllegalArgumentException("Unknown interpolation mode " + mode);
		};
	}
}
