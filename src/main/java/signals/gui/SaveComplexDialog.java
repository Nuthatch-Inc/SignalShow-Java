package signals.gui;

import java.io.IOException;
import java.util.List;

import signals.core.Function;
import signals.io.ComplexIO;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;

@SuppressWarnings("serial")
public class SaveComplexDialog extends SaveFunctionDialog {

	public SaveComplexDialog(Function function) {
		super("Export Complex Samples", function, false, ImageType.TEXT);
	}

	@Override
	List<OutputFile> outputs(Function function) throws IOException {
		return List.of(ComplexIO.output(options.destination(null), function));
	}
}
