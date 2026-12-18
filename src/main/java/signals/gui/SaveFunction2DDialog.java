package signals.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import signals.core.Constants.Part;
import signals.core.Function2D;
import signals.io.ImageWriter;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;

@SuppressWarnings("serial")
public class SaveFunction2DDialog extends SaveFunctionDialog {

	public SaveFunction2DDialog(Function2D function) {
		super("Export 2D Data or Images", function, true, ImageType.values());
	}

	@Override
	List<OutputFile> outputs() throws IOException {
		return outputs(options, (Function2D) function);
	}

	static List<OutputFile> outputs(ExportOptions options, Function2D image) throws IOException {
		List<Part> selected = options.selectedParts();
		ImageType format = options.type();

		// BUG-005. The paired channel images must use a common brightness range.
		double[] range = null;
		if (format != ImageType.TEXT && format != ImageType.CSV
				&& selected.contains(Part.REAL_PART) && selected.contains(Part.IMAGINARY_PART)) {
			range = ImageWriter.calculateSharedMinMax(image, new Part[] { Part.REAL_PART, Part.IMAGINARY_PART });
		}

		var outputs = new ArrayList<OutputFile>();
		for (Part part : selected) {
			boolean shared = range != null && (part == Part.REAL_PART || part == Part.IMAGINARY_PART);
			outputs.add(ImageWriter.channelOutput(options.destination(part), image, part, format,
					shared ? range[0] : null, shared ? range[1] : null));
		}
		return outputs;
	}
}
