package signals.action;

import java.awt.event.ActionEvent;
import java.io.IOException;
import javax.swing.AbstractAction;
import javax.swing.JOptionPane;
import signals.core.Core;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionProducer;
import signals.gui.SaveComplexDialog;
import signals.gui.SaveFunctionDialog;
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
	
	static void export(boolean complex) {
		if (!(Core.getFunctionList().getSelectedItem() instanceof FunctionProducer source)) return;
		var pending = ProjectAction.pendingParameter(source);
		try {
			pending.validate();
			var result = source.getFunction();
			if (result == null) {
				throw new IOException(source instanceof Function
						? "Finish editing the signal before exporting its samples."
						: "Complete the calculation before exporting its samples.");
			}
			SaveFunctionDialog dialog = complex ? new SaveComplexDialog(result)
					: result instanceof Function1D signal ? new SaveFunction1DDialog(signal)
					: new SaveFunction2DDialog((Function2D) result);
			dialog.display(source, pending);
		} catch (IOException invalid) {
			JOptionPane.showMessageDialog(Core.getFrame(), invalid.getMessage(),
					"Cannot Export Samples", JOptionPane.INFORMATION_MESSAGE);
		} finally {
			pending.restoreFocus();
		}
	}

	@Override public void actionPerformed(ActionEvent e) {
		if (isEnabled()) export(false);
	}
}
