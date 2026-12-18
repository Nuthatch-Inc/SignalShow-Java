package signals.gui;

import signals.core.Core;
import signals.core.Function;
import signals.io.ImageWriter.ImageType;

@SuppressWarnings("serial")
public abstract class SaveFunctionDialog extends SaveDialog {

	protected Function function;

	SaveFunctionDialog(String title, Function function, boolean separateParts, ImageType... types) {
		super(Core.getFrame(), title, function.getDescriptor(), separateParts, types);
		this.function = function;
	}

	@Override
	public void dispose() {
		super.dispose();
		// Native accessibility can outlive a closed dialog. Release its sample data.
		function = null;
	}
}
