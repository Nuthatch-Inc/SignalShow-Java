package signals.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Predicate;

import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileSystemView;

import signals.core.Constants;
import signals.core.Constants.Part;
import signals.core.IOOptions;
import signals.io.ImageWriter;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;
import signals.io.Utils;

/** Shared controls for a single export or a group of separate sample parts. */
@SuppressWarnings("serial")
final class ExportOptions extends JPanel {
	final JTextField path = new JTextField(28);
	final JButton browse = new JButton("Browse…");
	final JComboBox<String> format = new JComboBox<>();
	final EnumMap<Part, JCheckBox> parts = new EnumMap<>(Part.class);
	private final ImageType[] types;
	private File directory;

	ExportOptions(IOOptions preferences, String defaultName, boolean separateParts, Action submit, ImageType... types) {
		super(new BorderLayout(4, 4));
		this.types = types;
		directory = preferences.getCurrentDirectory();
		if (directory == null) directory = FileSystemView.getFileSystemView().getDefaultDirectory();
		String name = safeName(defaultName);
		path.setText(new File(directory, name).getPath());
		path.select(path.getText().length() - name.length(), path.getText().length());

		JPanel row = new JPanel();
		JLabel label = new JLabel(separateParts ? "File prefix" : "Filename");
		label.setLabelFor(path);
		row.add(label);
		row.add(path);
		browse.addActionListener(e -> chooseFile());
		row.add(browse);
		for (ImageType type : types) format.addItem(ImageWriter.typeToExtension(type));
		if (types.length > 1) {
			JLabel formatLabel = new JLabel("Format");
			formatLabel.setLabelFor(format);
			row.add(formatLabel);
			row.add(format);
		} else {
			row.add(new JLabel(ImageWriter.typeToExtension(types[0])));
		}
		add(row, BorderLayout.NORTH);

		Runnable validate = () -> submit.setEnabled(!path.getText().isBlank()
				&& (!separateParts || !selectedParts().isEmpty()));
		if (separateParts) {
			JPanel choices = new JPanel(new GridLayout(0, 2));
			choices.setBorder(BorderFactory.createTitledBorder("Export one file per selected part"));
			for (Part part : Part.values()) {
				JCheckBox button = new JCheckBox(Constants.partLabel(part), preferences.getOutputParts().contains(part));
				button.addItemListener(e -> validate.run());
				parts.put(part, button);
				choices.add(button);
			}
			add(choices, BorderLayout.CENTER);
		}
		path.getDocument().addDocumentListener(new DocumentListener() {
			@Override public void insertUpdate(DocumentEvent event) { validate.run(); }
			@Override public void removeUpdate(DocumentEvent event) { validate.run(); }
			@Override public void changedUpdate(DocumentEvent event) { validate.run(); }
		});
		path.addActionListener(e -> { if (submit.isEnabled()) submit.actionPerformed(e); });
		validate.run();
	}

	private static String safeName(String name) {
		if (name == null || name.isBlank()) return "signal";
		// Equations and imported names are labels, never relative paths.
		String result = name.strip().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
		return result.equals(".") || result.equals("..") ? "signal" : result;
	}

	private void chooseFile() {
		JFileChooser chooser = new JFileChooser(directory);
		if (!path.getText().isBlank()) chooser.setSelectedFile(baseFile());
		if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
			acceptSelection(chooser.getSelectedFile());
		}
	}

	void acceptSelection(File file) {
		directory = file.getAbsoluteFile().getParentFile();
		String name = file.getName();
		String extension = Utils.getExtension(name);
		ImageType chosen = extension == null ? null : ImageWriter.extensionToType(extension);
		for (int i = 0; i < types.length; i++) {
			if (chosen != types[i]) continue;
			format.setSelectedIndex(i);
			if (!parts.isEmpty() && file.isFile()) {
				// A previously exported part supplies the prefix for the next batch.
				// Use the longest match because LOG_MAGNITUDE also ends in MAGNITUDE.
				String stem = Utils.getNameNoExtension(name);
				int end = stem.length();
				for (Part part : parts.keySet()) {
					String suffix = "_" + part;
					if (stem.endsWith(suffix)) end = Math.min(end, stem.length() - suffix.length());
				}
				if (end > 0) file = new File(directory, stem.substring(0, end) + name.substring(stem.length()));
			}
			break;
		}
		path.setText(file.getAbsolutePath());
	}

	private File baseFile() {
		File file = new File(path.getText());
		return file.isAbsolute() ? file : new File(directory, file.getPath());
	}

	ImageType type() {
		return types[format.getSelectedIndex()];
	}

	ArrayList<Part> selectedParts() {
		var selected = new ArrayList<Part>();
		parts.forEach((part, button) -> { if (button.isSelected()) selected.add(part); });
		return selected;
	}

	File destination(Part part) throws IOException {
		File base = baseFile();
		if (base.getName().isBlank() || path.getText().isBlank() || path.getText().endsWith(File.separator)
				|| Files.isDirectory(base.toPath())) throw new IOException("Enter a filename after the folder.");
		String name = base.getName();
		String ext = Utils.getExtension(name);
		ImageType previous = ext == null ? null : ImageWriter.extensionToType(ext);
		String suffix = ImageWriter.typeToExtension(type());
		if (previous != null) {
			String stem = Utils.getNameNoExtension(name);
			if (previous == type()) suffix = name.substring(stem.length());
			name = stem;
		}
		// Only replace a known extension. Trial.1 and Trial.2 are distinct filenames.
		if (part != null) name += "_" + part;
		return new File(base.getParentFile(), name + suffix);
	}

	/** Capture the selection on Swing. Only file work runs off the event thread. */
	CompletableFuture<Boolean> save(List<OutputFile> outputs, IOOptions preferences, Predicate<List<File>> confirm) {
		var selected = selectedParts();
		return CompletableFuture.supplyAsync(() -> {
			try {
				return OutputFile.saveAll(outputs, files -> CompletableFuture
						.supplyAsync(() -> confirm.test(files), SwingUtilities::invokeLater).join());
			} catch (IOException failure) {
				throw new CompletionException(failure);
			}
		}, Thread::startVirtualThread).thenApplyAsync(saved -> {
			if (saved) {
				preferences.setCurrentDirectory(outputs.get(0).target().getAbsoluteFile().getParentFile());
				if (!selected.isEmpty()) preferences.setOutputParts(selected);
			}
			return saved;
		}, SwingUtilities::invokeLater);
	}
}
