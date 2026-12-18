package signals.gui.datagenerator;

import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileSystemException;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import signals.core.Core;
import signals.io.FileFailure;

/** A cancellable import owned by the selected empty Data term. All UI callbacks run on the EDT. */
@SuppressWarnings("serial")
final class SampleLoadPanel<T> extends JPanel {
    @FunctionalInterface
    interface Reader<T> {
        T read(File file) throws IOException;
    }

    private final Box actions = Box.createVerticalBox();
    private JButton source;
    private final JButton cancel = new JButton("Cancel import");
    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final Supplier<?> target;
    private final BiConsumer<File, T> publish;
    private SwingWorker<T, Void> worker;

    SampleLoadPanel(Supplier<?> target, BiConsumer<File, T> publish) {
        super(new BorderLayout());
        this.target = target;
        this.publish = publish;
        cancel.setAlignmentX(CENTER_ALIGNMENT);
        cancel.setVisible(false);
        cancel.addActionListener(event -> {
            cancel();
            source.requestFocusInWindow();
        });
        actions.add(cancel);
        add(actions, BorderLayout.NORTH);
        add(status, BorderLayout.CENTER);
    }

    void addSource(String title, Reader<T> reader) {
        JButton button = new JButton(title);
        button.setAlignmentX(CENTER_ALIGNMENT);
        if (source == null) source = button;
        button.addActionListener(event -> {
            var chooser = new JFileChooser(Core.getIOOptions().getCurrentDirectory());
            chooser.setDialogTitle(title);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                source = button;
                load(chooser.getSelectedFile(), reader);
            }
        });
        actions.add(button);
    }

    void load(File file, Reader<T> reader) {
        Object term = target.get();
        if (term == null || worker != null || file == null) return;
        worker = new SwingWorker<>() {
            @Override protected T doInBackground() throws IOException {
                return reader.read(file);
            }

            @Override protected void done() {
                if (worker != this) return;
                worker = null;
                busy(false);
                if (target.get() != term || isCancelled()) return;
                try {
                    T result = get();
                    publish.accept(file, result);
                    Core.getIOOptions().setCurrentDirectory(file.getAbsoluteFile().getParentFile());
                } catch (ExecutionException failure) {
                    showError(failure.getCause());
                } catch (CancellationException ignored) {
                    // A cancelled or superseded import must leave the editor unchanged.
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    showError(interrupted);
                }
            }
        };
        busy(true);
        worker.execute();
    }

    private void showError(Throwable cause) {
        String message;
        if (cause instanceof CharacterCodingException) message = "Choose a UTF-8 text file containing numbers.";
        else if (cause instanceof IOException && !(cause instanceof FileSystemException)
                && cause.getMessage() != null) message = cause.getMessage();
        else message = "Cannot read this file. Check the file and try again.";
        message = FileFailure.reading(cause, message);
        String safe = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        status.setText("<html><body style='width:160px'>" + safe + "</body></html>");
        status.getAccessibleContext().setAccessibleName(message);
        source.requestFocusInWindow();
    }

    void cancel() {
        SwingWorker<T, Void> running = worker;
        worker = null;
        if (running != null) running.cancel(true);
        busy(false);
    }

    private void busy(boolean importing) {
        for (var button : actions.getComponents()) button.setVisible(button == cancel ? importing : !importing);
        String message = importing ? "Loading samples…" : "";
        status.setText(message);
        status.getAccessibleContext().setAccessibleName(message);
        if (importing) cancel.requestFocusInWindow();
    }

    @Override public void removeNotify() {
        cancel();
        super.removeNotify();
    }
}
