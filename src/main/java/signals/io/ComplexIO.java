package signals.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.StringTokenizer;
import java.util.function.Supplier;

import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionFactory;

/** SignalShow's text exchange format stores a name, geometry, origin and both sample arrays. */
public class ComplexIO {

	public static Function read(File file) {
		try {
			return readSamples(file).get();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Read on a worker thread. The caller builds the model on the EDT, where Core allocates IDs. */
	public static Supplier<Function> readSamples(File file) throws IOException {
		try (BufferedReader reader = Files.newBufferedReader(file.toPath())) {
			Tokens tokens = new Tokens(reader);
			String marker = tokens.next();
			boolean image = "2D".equals(marker);
			if (!image && !"1D".equals(marker)) {
				throw new IOException("Choose a complex sample file beginning with 1D or 2D.");
			}
			int width = dimension(tokens.next());
			int height = image ? dimension(tokens.next()) : 1;
			String origin = tokens.next();
			boolean centered = "true".equalsIgnoreCase(origin);
			if ((!centered && !"false".equalsIgnoreCase(origin)) || tokens.line.hasMoreTokens()) {
				throw new IOException("The origin must be true or false, followed by a name on its own line.");
			}
			String name = reader.readLine();
			if (name == null) throw new IOException("The sample name line is missing.");

			// Even single-digit samples need two tokens and separators per point.
			long count = (long) width * height;
			if (count > Files.size(file.toPath()) / 4) {
				throw new IOException("The file is too short for the specified dimensions.");
			}
			// The two source arrays and their sampled copies must fit the Java heap.
			if (count > Integer.MAX_VALUE || count > Runtime.getRuntime().maxMemory() / (4 * Double.BYTES)) {
				throw new IOException("These sample dimensions are too large to open.");
			}
			double[] real = tokens.readPart((int) count, "real");
			double[] imaginary = tokens.readPart((int) count, "imaginary");
			if (tokens.next() != null) throw new IOException("Unexpected data after the imaginary samples.");

			return () -> {
				Function function = image
						? FunctionFactory.createFunction2D(real, imaginary, centered, name, width, height)
						: FunctionFactory.createFunction1D(real, imaginary, centered, name);
				function.setDescriptor(name);
				return function;
			};
		}
	}

	private static int dimension(String token) throws IOException {
		try {
			int size = Integer.parseInt(token);
			if (size > 0) return size;
		} catch (NumberFormatException e) {
			// Missing, non-numeric and overflowing dimensions have the same remedy.
		}
		throw new IOException("Sample dimensions must be positive whole numbers.");
	}

	/** Parse the dot-decimal numbers written by Double.toString, independent of locale. */
	private static final class Tokens {
		private final BufferedReader reader;
		private StringTokenizer line = new StringTokenizer("");

		Tokens(BufferedReader reader) {
			this.reader = reader;
		}

		String next() throws IOException {
			while (!line.hasMoreTokens()) {
				String text = reader.readLine();
				if (text == null) return null;
				line = new StringTokenizer(text);
			}
			return line.nextToken();
		}

		double[] readPart(int count, String part) throws IOException {
			double[] values = new double[count];
			for (int i = 0; i < count; i++) {
				String token = next();
				if (token == null) throw new IOException("Missing " + part + " sample " + (i + 1) + " of " + count + ".");
				try {
					values[i] = SampleText.decimal(token);
					if (!SampleText.inRange(token, values[i])) {
						throw new IOException("Invalid " + part + " sample " + (i + 1) + " of " + count
								+ ". Use a finite decimal number that fits in double precision.");
					}
				} catch (NumberFormatException e) {
					throw new IOException("Invalid " + part + " sample " + (i + 1) + " of " + count + ".", e);
				}
			}
			return values;
		}
	}

	public static void write(File file, Function function) throws IOException {
		output(file, function).save();
	}

	public static void write1D(File file, Function1D function) throws IOException {
		write(file, function);
	}

	public static void write2D(File file, Function2D function) throws IOException {
		write(file, function);
	}

	public static OutputFile output(File file, Function function) {
		return new OutputFile(file, temp -> {
			String problem = function.editProblem();
			if (problem != null) throw new IOException(problem);
			try (BufferedWriter writer = Files.newBufferedWriter(temp.toPath())) {
				int columns;
				if (function instanceof Function1D signal) {
					writer.write("1D " + signal.getDimension() + "\n");
					columns = 1;
				} else {
					Function2D image = (Function2D) function;
					writer.write("2D " + image.getDimensionX() + " " + image.getDimensionY() + "\n");
					columns = image.getDimensionX();
				}
				writer.write(function.isZeroCentered() + "\n");
				// Operation results often carry a custom equation as their display name.
				String name = function.getCompactDescriptor();
				if (name.contains("\n") || name.contains("\r")) {
					throw new IOException("Give the signal a name on a single line before exporting.");
				}
				writer.write(name + "\n");
				writePart(writer, function.getReal(), columns, "real");
				writer.write("\n\n");
				writePart(writer, function.getImaginary(), columns, "imaginary");
			}
		});
	}

	private static void writePart(BufferedWriter writer, double[] samples, int columns, String part) throws IOException {
		for (int i = 0; i < samples.length; i++) {
			if (i % columns == 0) writer.write('\n');
			writer.write(SampleText.format(samples[i], part, i + 1));
			if (columns > 1) writer.write(' ');
		}
	}
}
