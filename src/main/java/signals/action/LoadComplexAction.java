package signals.action;

import java.awt.event.ActionEvent;
import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import javax.swing.AbstractAction;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

import signals.core.Core;
import signals.core.Function;
import signals.io.ComplexIO;
import signals.io.FileFailure;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public class LoadComplexAction extends AbstractAction {

	static final String description = "Import Complex Samples…";

	public LoadComplexAction() {
		super(description, ResourceLoader.createImageIcon("/guiIcons/open32.png"));
		putValue(SHORT_DESCRIPTION, "Open the real and imaginary samples from a SignalShow text file.");
	}

	protected File chooseFile() {
		JFileChooser chooser = new JFileChooser(Core.getIOOptions().getCurrentDirectory());
		chooser.setDialogTitle("Import Complex Samples");
		return chooser.showOpenDialog(Core.getFrame()) == JFileChooser.APPROVE_OPTION
				? chooser.getSelectedFile() : null;
	}

	protected void add(Function function) {
		Core.addToMainList(function);
	}

	protected void showError(String message) {
		JOptionPane.showMessageDialog(Core.getFrame(), message, "Cannot Import Samples", JOptionPane.ERROR_MESSAGE);
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		if (!isEnabled()) return;
		File selected = chooseFile();
		if (selected == null) return;

		setEnabled(false);
		putValue(NAME, "Importing Complex Samples…");
		new SwingWorker<Supplier<Function>, Void>() {
			@Override
			protected Supplier<Function> doInBackground() throws Exception {
				return ComplexIO.readSamples(selected);
			}

			@Override
			protected void done() {
				putValue(NAME, description);
				setEnabled(true);
				try {
					Function function = get().get();
					add(function);
					Core.getIOOptions().setCurrentDirectory(selected.getAbsoluteFile().getParentFile());
				} catch (ExecutionException failure) {
					Throwable cause = failure.getCause();
					showError("Could not open " + selected.getName() + ".\n" + FileFailure.reading(cause,
							cause.getMessage() + "\nCheck the file or choose another export."));
				} catch (InterruptedException interrupted) {
					Thread.currentThread().interrupt();
					showError("The import was interrupted. Please try again.");
				}
			}
		}.execute();
	}
}
