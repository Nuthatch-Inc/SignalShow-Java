package signals.action;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;

import signals.core.Core;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.Function;
import signals.core.FunctionProducer;
import javax.swing.JOptionPane;
import signals.gui.SaveFunction1DDialog;
import signals.gui.SaveFunction2DDialog;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public class SaveFunctionAction extends AbstractAction {
	
	static final String description = "Export Function as Data or Image…";

	public SaveFunctionAction() {
		
		super( description, ResourceLoader.createImageIcon("/guiIcons/export.png") );
		putValue(SHORT_DESCRIPTION, "Export a separate file for each selected part.");
	
	}
	
	static Function selectedOutput() {
		var selected = Core.getFunctionList().getSelectedItem();
		if (!(selected instanceof FunctionProducer producer)) return null;
		Function result = producer.getFunction();
		if (result == null) {
			JOptionPane.showMessageDialog(Core.getFrame(),
					selected instanceof Function ? "Finish editing the signal before exporting its samples."
							: "Complete the calculation before exporting its samples.",
					"Cannot Export Samples", JOptionPane.INFORMATION_MESSAGE);
		}
		return result;
	}

	@Override public void actionPerformed(ActionEvent e) {
		Function result = selectedOutput();
		if (result instanceof Function1D signal) new SaveFunction1DDialog(signal).display();
		if (result instanceof Function2D image) new SaveFunction2DDialog(image).display();
	}
}
