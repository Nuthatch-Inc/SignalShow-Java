package signals.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import javax.swing.AbstractAction;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;

import signals.core.Core;
import signals.core.FunctionProducer;
import signals.core.Showable;
import signals.gui.PendingParameter;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public class DuplicateFunctionAction extends AbstractAction {

	static final String description = "Duplicate";
	
	public DuplicateFunctionAction() {
	
		super( "", ResourceLoader.createImageIcon("/guiIcons/MenuIconModify.png"));
		putValue( ACCELERATOR_KEY, 
				KeyStroke.getKeyStroke( KeyEvent.VK_D, ActionEvent.CTRL_MASK ) );
		
		putValue( SHORT_DESCRIPTION, description );
	}
	
	static Object duplicate(Showable item, PendingParameter pending) throws IOException {
		if (item instanceof FunctionProducer) pending.commit();
		return item.clone();
	}

	@Override public void actionPerformed(ActionEvent e) {
		if (!isEnabled() || !(Core.getFunctionList().getSelectedItem() instanceof Showable item)) return;
		var pending = ProjectAction.pendingParameter(item);
		try {
			Core.addToMainList(duplicate(item, pending));
		} catch (IOException invalid) {
			JOptionPane.showMessageDialog(Core.getFrame(), invalid.getMessage(), "Cannot Duplicate",
					JOptionPane.INFORMATION_MESSAGE);
			pending.restoreFocus();
		}
	}

}
