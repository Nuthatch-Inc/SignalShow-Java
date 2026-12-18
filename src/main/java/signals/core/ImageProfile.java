package signals.core;

/** Integer-coordinate cuts of a complex image, extended by zero outside its samples. */
public class ImageProfile {

	public static Function getYProfile(int rise, int y0, boolean zeroCentered, int width, int height,
			double[] real, double[] imaginary, String descriptor) {
		return sample(true, rise, y0, zeroCentered, width, height, real, imaginary, descriptor);
	}

	public static Function getXProfile(int run, int x0, boolean zeroCentered, int width, int height,
			double[] real, double[] imaginary, String descriptor) {
		return sample(false, run, x0, zeroCentered, width, height, real, imaginary, descriptor);
	}

	private static Function sample(boolean alongX, int slope, int intercept, boolean centered,
			int width, int height, double[] real, double[] imaginary, String descriptor) {
		int length = alongX ? width : height;
		int span = alongX ? height : width;
		int origin = centered ? length / 2 : 0;
		int offset = centered ? span / 2 : 0;
		double[] a = new double[length];
		double[] b = new double[length];

		for (int i = 0; i < length; i++) {
			// Keep large offsets outside the image even when the product exceeds an int.
			long position = (long)slope * (i - origin) + intercept + offset;
			if (position < 0 || position >= span) continue;
			int column = alongX ? i : (int)position;
			int row = height - 1 - (alongX ? (int)position : i);
			int index = row * width + column;
			a[i] = real[index];
			b[i] = imaginary[index];
		}

		String sign = intercept < 0 ? "" : "+";
		String title = alongX
				? descriptor + " [y = " + slope + "x" + sign + intercept + "]"
				: descriptor + " [x = " + slope + "y" + sign + intercept + "]";
		return FunctionFactory.createFunction1D(a, b, centered, title);
	}
}
