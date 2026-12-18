package signals.gui;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import signals.core.Constants;
import signals.core.Constants.Part;
import signals.core.Function;
import signals.core.Function1D;
import signals.io.SampleText;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;

@SuppressWarnings("serial")
public class SaveFunction1DDialog extends SaveFunctionDialog {

	public SaveFunction1DDialog(Function1D function) {
		super("Export 1D Data", function, true, ImageType.TEXT);
	}

	@Override
	List<OutputFile> outputs(Function function) throws IOException {
		return outputs(options, (Function1D) function);
	}

	static List<OutputFile> outputs(ExportOptions options, Function1D signal) throws IOException {
		var outputs = new ArrayList<OutputFile>();
		for (Part part : options.selectedParts()) {
			outputs.add(new OutputFile(options.destination(part), temp -> {
				try (BufferedWriter writer = Files.newBufferedWriter(temp.toPath())) {
					String channel = Constants.partLabel(part);
					int position = 0;
					for (double sample : signal.getPart(part)) {
						writer.write('\n');
						writer.write(SampleText.forData(sample, channel, ++position));
					}
				}
			}));
		}
		return outputs;
	}
}
