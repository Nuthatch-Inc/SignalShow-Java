package signals.action;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;

import signals.core.Function;
import signals.gui.SaveComplexDialog;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public class SaveComplexAction extends AbstractAction {

	static final String description = "Export Complex Samples…";

	public SaveComplexAction() {

		super( description, ResourceLoader.createImageIcon("/guiIcons/save.png") );
		putValue(SHORT_DESCRIPTION, "Export the real and imaginary samples together, with the origin and dimensions.");

	}

	@Override public void actionPerformed(ActionEvent e) {
		Function result = SaveFunctionAction.selectedOutput();
		if (result != null) new SaveComplexDialog(result).display();
	}
}
