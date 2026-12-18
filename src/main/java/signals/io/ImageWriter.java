package signals.io;

import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.media.jai.PlanarImage;

import signals.core.Constants.Part;
import signals.core.Function2D;
import signals.gui.plot.ImageDisplayMath;

public class ImageWriter {

	public static enum ImageType {
		TIFF, PNG, JPG, BMP, TEXT, CSV
	};

	public static boolean writeImage(File file, Function2D function, Part part, String extension) {

		return writeImage(file, function, part, extensionToType(extension));
	}

	public static boolean writeImage(File file, Function2D function, Part part, ImageType type) {
		return writeImage(file, function, part, type, null, null);
	}

	/**
	 * Write image with explicit min/max values for normalization.
	 * This allows multiple parts (real, imaginary) to be normalized to the same
	 * scale.
	 * 
	 * @param file     Output file
	 * @param function Function to export
	 * @param part     Which part to export (real, imaginary, magnitude, phase)
	 * @param type     Image type
	 * @param minValue Minimum value for normalization (null for auto)
	 * @param maxValue Maximum value for normalization (null for auto)
	 * @return true if successful
	 */
	public static boolean writeImage(File file, Function2D function, Part part, ImageType type,
			Double minValue, Double maxValue) {

		if (type == null || type == ImageType.TEXT || type == ImageType.CSV) return false;
		return save(channelOutput(file, function, part, type, minValue, maxValue));
	}

	/** Export one part in the selected format, sharing a range for paired channel images. */
	public static OutputFile channelOutput(File file, Function2D function, Part part, ImageType type,
			Double minValue, Double maxValue) {
		if (type == ImageType.TEXT || type == ImageType.CSV) {
			String extension = Utils.getExtension(file.getName());
			File target = extension != null && type == extensionToType(extension)
					? file : new File(file.getPath() + typeToExtension(type));
			return new OutputFile(target, temp -> writeSamples(temp, function, part, type));
		}
		return new OutputFile(file, temp -> encode(temp, scaledImage(function, part, minValue, maxValue), type));
	}

	/** One range for both channels. OutputFile runs these writes serially after confirmation. */
	public static final class PairedImages {
		private final Function2D image;
		private double[] range;

		public PairedImages(Function2D image) {
			this.image = image;
		}

		public OutputFile output(File file, Part part, ImageType type) {
			return new OutputFile(file, temp -> {
				if (range == null) {
					range = calculateSharedMinMax(image, new Part[] { Part.REAL_PART, Part.IMAGINARY_PART });
				}
				encode(temp, scaledImage(image, part, range[0], range[1]), type);
			});
		}
	}

	private static BufferedImage scaledImage(Function2D function, Part part, Double minValue, Double maxValue) {
		double[] data = function.getPart(part);
		RenderedImage tiledImage = ImageDisplayMath.data2Image(data, function.getDimensionX(), function.getDimensionY());

		ImageDisplayMath disp = new ImageDisplayMath();
		RenderedImage scaled;

		// Fixed BUG-005: Use shared min/max for normalization if provided
		// Equal endpoints need the same contrast adjustment as a single constant channel.
		if (minValue != null && maxValue != null && maxValue > minValue) {
			disp.setMinValue(minValue);
			disp.setMaxValue(maxValue);
			scaled = disp.scale(tiledImage);
		} else {
			scaled = disp.autoScale(tiledImage);
		}

		PlanarImage output = (PlanarImage) ImageDisplayMath.convertToDisplayType(scaled);
		return output.getAsBufferedImage();
	}

	/**
	 * Calculate shared min/max values across multiple parts of a function.
	 * This ensures real and imaginary parts can be normalized to the same scale.
	 * 
	 * @param function The function to analyze
	 * @param parts    Array of parts to include in min/max calculation
	 * @return double array [minValue, maxValue]
	 */
	public static double[] calculateSharedMinMax(Function2D function, Part[] parts) {
		double min = Double.POSITIVE_INFINITY;
		double max = Double.NEGATIVE_INFINITY;

		for (Part part : parts) {
			double[] data = function.getPart(part);
			for (double value : data) {
				if (value < min)
					min = value;
				if (value > max)
					max = value;
			}
		}

		return new double[] { min, max };
	}

	public static String typeToExtension(ImageType type) {

		switch (type) {

			case BMP:

				return ".bmp";
			case JPG:

				return ".jpg";

			case PNG:

				return ".png";

			case TIFF:

				return ".tiff";

			case TEXT:

				return ".txt";

			case CSV:

				return ".csv";

		}

		return null;
	}

	public static String replaceExtension(String filename, ImageType type) {

		String extension = Utils.getExtension(filename);

		if (extension == null || extension.trim().length() == 0) {

			filename = filename + typeToExtension(type);

		} else if (type != extensionToType(extension)) {

			String strippedName = Utils.getNameNoExtension(filename);
			filename = strippedName + typeToExtension(type);
		}

		return filename;
	}

	public static ImageType extensionToType(String extension) {

		// Choosers include the dot; Utils.getExtension returns the bare suffix.
		String ext = extension.toLowerCase(Locale.ROOT);
		if (!ext.startsWith(".")) ext = "." + ext;

		if (ext.equals(".tiff") || ext.equals(".tif")) {

			return ImageType.TIFF;

		} else if (ext.equals(".png")) {

			return ImageType.PNG;

		} else if (ext.equals(".jpg") || ext.equals(".jpeg")) {

			return ImageType.JPG;

		} else if (ext.equals(".txt")) {

			return ImageType.TEXT;

		} else if (ext.equals(".csv")) {

			return ImageType.CSV;

		} else if (ext.equals(".bmp")) {

			return ImageType.BMP;
		}

		return null;
	}

	public static boolean writeImage(File file, BufferedImage image, ImageType type) {

		return save(imageOutput(file, image, type));
	}

	public static OutputFile imageOutput(File file, BufferedImage image, ImageType type) {
		return new OutputFile(file, temp -> encode(temp, image, type));
	}

	private static void encode(File file, BufferedImage image, ImageType type) throws IOException {
		if (type == null || type == ImageType.TEXT || type == ImageType.CSV
				|| !ImageIO.write(image, type.name(), file)) {
			throw new IOException("This image cannot be saved in that format. Try PNG.");
		}
	}

	public static boolean writeText(File file, Function2D function, Part part) {
		return save(channelOutput(file, function, part, ImageType.TEXT, null, null));
	}

	public static boolean writeCSV(File file, Function2D function, Part part) {
		return save(channelOutput(file, function, part, ImageType.CSV, null, null));
	}

	private static boolean save(OutputFile output) {
		try {
			output.save();
			return true;
		} catch (IOException error) {
			// The boolean API has no UI. Export dialogs use OutputFile directly for details.
			return false;
		}
	}

	/** A decimal like 1.234 also denotes a grouped integer in some locales.
	 * Keep TXT portable without changing how the Data editors read local files. */
	public static String textSample(double value) {
		String token = Double.toString(value);
		return TextImport.couldBeGroupedInteger(token) ? token + '0' : token;
	}

	private static void writeSamples(File file, Function2D function, Part part, ImageType type) throws IOException {
		int width = function.getDimensionX();
		int height = function.getDimensionY();
		boolean csv = type == ImageType.CSV;
		try (BufferedWriter writer = Files.newBufferedWriter(file.toPath())) {
			if (csv) {
				writer.write("# SignalShow 2D Function Export\n");
				writer.write("# Dimensions: " + width + " x " + height + "\n");
				writer.write("# Part: " + part + "\n");
				String name = function.getCompactDescriptor().replace('\n', ' ').replace('\r', ' ');
				writer.write("# Function: " + name + "\n");
				for (int x = 0; x < width; x++) {
					if (x > 0) writer.write(',');
					writer.write(Integer.toString(x));
				}
			} else {
				writer.write(width + " " + height);
			}

			double[] data = function.getPart(part);
			int i = 0;
			for (int y = 0; y < height; y++) {
				writer.write('\n');
				for (int x = 0; x < width; x++) {
					if (csv && x > 0) writer.write(',');
					double value = data[i++];
					writer.write(csv ? Double.toString(value) : textSample(value));
					if (!csv) writer.write(' ');
				}
			}
			if (csv) writer.write('\n');
		}
	}
}
