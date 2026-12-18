package signals.gui;

import java.io.IOException;
import java.text.ParseException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;
import javax.swing.JFormattedTextField;
import javax.swing.SwingUtilities;

/** The project field that owned focus before a library or file action. */
public record PendingParameter(JFormattedTextField field, BooleanSupplier current) {
    public void restoreFocus() {
        if (field != null && current.getAsBoolean() && !field.isFocusOwner()) field.requestFocusInWindow();
    }

    /** Check before opening an export dialog. Cancel must leave typing uncommitted. */
    public void validate() throws IOException {
        apply(false);
    }

    public void commit() throws IOException {
        apply(true);
    }

    private void apply(boolean commit) throws IOException {
        if (!current.getAsBoolean()) throw new IOException("Return to the selected project and try again.");
        if (field == null) return;
        try {
            if (commit) field.commitEdit();
            else field.getFormatter().stringToValue(field.getText());
        } catch (ParseException invalid) {
            String name = field.getAccessibleContext().getAccessibleName();
            throw new IOException("Check the value in "
                    + (name == null ? "the active field" : name.strip().replaceFirst(":$", "")) + ".", invalid);
        }
    }

    /** Commit only after replacement approval. Keep Swing work off the file worker. */
    public <T> T publish(Callable<T> snapshot) throws IOException {
        var task = new FutureTask<T>(() -> {
            commit();
            return snapshot.call();
        });
        if (SwingUtilities.isEventDispatchThread()) task.run();
        else SwingUtilities.invokeLater(task);
        try {
            return task.get();
        } catch (InterruptedException interrupted) {
            task.cancel(false);
            Thread.currentThread().interrupt();
            throw new IOException("The file operation was interrupted.", interrupted);
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof IOException problem) throw problem;
            throw new IOException("Finish editing the current calculation and try again.", failed.getCause());
        }
    }
}
