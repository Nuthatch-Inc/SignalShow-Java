package signals.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.InvalidPathException;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import signals.core.Core;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;
import signals.io.FileFailure;

@SuppressWarnings("serial")
public abstract class SaveDialog extends DialogTemplate {

	final ExportOptions options;

	SaveDialog(JFrame frame, String title, String defaultName, boolean separateParts, ImageType... types) {
		super(frame, title);
		okAction.putValue(Action.NAME, "Export");
		options = new ExportOptions(Core.getIOOptions(), defaultName, separateParts, okAction, types);
		options.setBorder(Core.getBorders().getBuffer());
		addContentPanel(options, BorderLayout.CENTER);
		getRootPane().registerKeyboardAction(new CancelAction(), KeyStroke.getKeyStroke("ESCAPE"),
				JComponent.WHEN_IN_FOCUSED_WINDOW);
	}

	abstract List<OutputFile> outputs() throws IOException;

	@Override
	public final boolean commitSettings() {
		try {
			var outputs = outputs();
			// Keep the editor and selection stable while the worker streams the files.
			var busy = new JDialog(this, "Exporting", true);
			busy.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
			var progress = new JProgressBar();
			progress.setIndeterminate(true);
			progress.setStringPainted(true);
			progress.setString(outputs.size() == 1 ? outputs.getFirst().target().getName() : outputs.size() + " files");
			progress.setPreferredSize(new Dimension(320, 30));
			busy.add(progress);
			busy.pack();
			busy.setLocationRelativeTo(this);
			var result = options.save(outputs, Core.getIOOptions(), files -> confirmReplacement(busy, files));
			result.whenCompleteAsync((saved, error) -> busy.dispose(), SwingUtilities::invokeLater);
			busy.setVisible(true);
			// Completion closes the modal loop. Never wait on Swing, even if the window was closed externally.
			return result.getNow(false);
		} catch (IOException | InvalidPathException | CompletionException failure) {
			Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
			String message = cause.getMessage();
			if (message == null || message.isBlank()) message = "Could not write the selected files.";
			if (cause instanceof FileSystemException || cause instanceof InvalidPathException) {
				message += "\nCheck the filename and folder, then try again.";
			}
			JOptionPane.showMessageDialog(this, FileFailure.writing(cause, message),
					"Export Incomplete", JOptionPane.ERROR_MESSAGE);
			return false;
		}
	}

	private boolean confirmReplacement(JDialog owner, List<File> files) {
		String paths = files.stream().map(File::getPath).collect(Collectors.joining("\n"));
		String prompt = files.size() == 1 ? "Replace this existing file?" : "Replace these existing files?";
		String[] choices = {"Replace", "Cancel"};
		return JOptionPane.showOptionDialog(owner, prompt + "\n" + paths, "Confirm Replacement",
				JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, choices, choices[1]) == 0;
	}
}
