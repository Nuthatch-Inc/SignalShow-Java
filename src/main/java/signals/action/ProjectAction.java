package signals.action;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import signals.core.Core;
import signals.core.FunctionProducer;
import signals.core.ProjectIO;
import signals.gui.datagenerator.EditAnalyticFunctionTermPanel;
import signals.gui.operation.OperationOptionsPanel;
import signals.io.OutputFile;
import signals.io.FileFailure;

/** Save the selected graph or append an opened graph to the library. */
@SuppressWarnings("serial")
public final class ProjectAction extends AbstractAction {
    private static final String EXTENSION = "ssproj";
    private final boolean saving;

    public static ProjectAction save() { return new ProjectAction(true); }
    public static ProjectAction open() { return new ProjectAction(false); }

    private ProjectAction(boolean saving) {
        super(saving ? "Save Project…" : "Open Project…");
        this.saving = saving;
        putValue(SHORT_DESCRIPTION, saving
                ? "Save the selected signal or calculation with all its editable inputs."
                : "Add an editable SignalShow project to this window.");
        putValue(ACCELERATOR_KEY, KeyStroke.getKeyStroke(saving ? KeyEvent.VK_S : KeyEvent.VK_O, shortcutMask()));
    }

    static int shortcutMask() {
        return GraphicsEnvironment.isHeadless() ? InputEvent.CTRL_DOWN_MASK
                : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    }

    static File projectName(File selected) {
        if (selected.getName().toLowerCase(Locale.ROOT).endsWith("." + EXTENSION)) return selected;
        return new File(selected.getParentFile(), selected.getName() + "." + EXTENSION);
    }

    @Override public void actionPerformed(ActionEvent e) {
        if (!isEnabled()) return;
        JFrame owner = Core.getFrame();
        Object selected = Core.getFunctionList().getSelectedItem();
        if (saving && !(selected instanceof FunctionProducer)) return;
        Component view = Core.getGUI().getContent();
        var focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner();
        var field = parameter(view, focus != null ? focus : owner.getMostRecentFocusOwner());
        BooleanSupplier current = () -> selected == Core.getFunctionList().getSelectedItem()
                && view == Core.getGUI().getContent() && (field == null || parameter(view, field) == field);
        JFileChooser chooser = new JFileChooser(Core.getIOOptions().getCurrentDirectory());
        chooser.setDialogTitle(saving ? "Save Selected Project and Its Inputs" : "Open Project");
        chooser.setFileFilter(new FileNameExtensionFilter("SignalShow project (*.ssproj)", EXTENSION));
        try {
            int answer = saving ? chooser.showSaveDialog(owner) : chooser.showOpenDialog(owner);
            if (answer != JFileChooser.APPROVE_OPTION) return;
            File path = saving ? projectName(chooser.getSelectedFile()) : chooser.getSelectedFile();
            OutputFile output = saving ? projectOutput(ProjectIO.output(path, (FunctionProducer) selected),
                    field, current, Core.getGUI()::saveContent) : null;
            run(owner, path, output);
        } catch (RuntimeException problem) {
            report(owner, "Finish editing the current calculation and try again.");
        } finally {
            if (field != null && current.getAsBoolean() && !field.isFocusOwner()) field.requestFocusInWindow();
        }
    }

    // Plot and histogram spinners only control the display. They do not belong to a project.
    static JFormattedTextField parameter(Component view, Component focus) {
        if (view == null || !(focus instanceof JFormattedTextField field) || !field.isEditable()) return null;
        boolean parameter = false;
        for (Component parent = field; parent != null; parent = parent.getParent()) {
            if (!parent.isVisible() || !parent.isEnabled()) return null;
            if (parent instanceof OperationOptionsPanel) parameter = true;
            if (parent instanceof EditAnalyticFunctionTermPanel form)
                parameter = !SwingUtilities.isDescendingFrom(field, form.getEditor());
            if (parent == view) return parameter ? field : null;
        }
        return null;
    }

    // The chooser causes temporary focus loss, which does not commit a spinner.
    // Defer publication until the worker has approval to create or replace the file.
    static OutputFile projectOutput(OutputFile destination, JFormattedTextField field,
            BooleanSupplier current, Runnable publish) {
        return new OutputFile(destination.target(), temporary -> {
            var edit = new FutureTask<Void>(() -> {
                if (!current.getAsBoolean()) throw new IOException("Select the project again before saving.");
                if (field != null) {
                    try {
                        field.commitEdit();
                    } catch (ParseException invalid) {
                        String name = field.getAccessibleContext().getAccessibleName();
                        throw new IOException("Check the value in "
                                + (name == null ? "the active field" : name.strip().replaceFirst(":$", ""))
                                + " before saving.", invalid);
                    }
                }
                publish.run();
                return null;
            });
            if (SwingUtilities.isEventDispatchThread()) edit.run();
            else SwingUtilities.invokeLater(edit);
            try {
                edit.get();
            } catch (InterruptedException interrupted) {
                edit.cancel(false);
                Thread.currentThread().interrupt();
                throw new IOException("Saving the project was interrupted.", interrupted);
            } catch (ExecutionException failed) {
                if (failed.getCause() instanceof IOException problem) throw problem;
                throw new IOException("Finish editing the current calculation and try again.", failed.getCause());
            }
            destination.writer().write(temporary);
        });
    }

    private void report(JFrame owner, String message) {
        JOptionPane.showMessageDialog(owner, message, saving ? "Cannot Save Project" : "Cannot Open Project",
                JOptionPane.ERROR_MESSAGE);
    }

    private static boolean confirm(JDialog owner, File file) {
        FutureTask<Boolean> answer = new FutureTask<>(() -> JOptionPane.showConfirmDialog(owner,
                "Replace “" + file.getName() + "” in this folder?", "Replace Project",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION);
        SwingUtilities.invokeLater(answer);
        try {
            return answer.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException failed) {
            return false;
        }
    }

    private void run(JFrame owner, File file, OutputFile output) {
        // Keep the editor stable while the worker streams the graph, including large
        // imported samples. A modal dialog keeps the event loop available for repaint.
        JDialog busy = new JDialog(owner, saving ? "Saving Project" : "Opening Project", true);
        busy.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setStringPainted(true);
        progress.setString(file.getName());
        progress.setPreferredSize(new Dimension(320, 30));
        busy.add(progress);
        busy.pack();
        busy.setLocationRelativeTo(owner);
        new SwingWorker<List<FunctionProducer>, Void>() {
            @Override protected List<FunctionProducer> doInBackground() throws Exception {
                if (!saving) return ProjectIO.open(file);
                return OutputFile.saveAll(List.of(output), files -> confirm(busy, file))
                        ? List.of() : null;
            }
            @Override protected void done() {
                busy.dispose();
                try {
                    var project = get();
                    if (project == null) return;
                    if (!saving) Core.addProjectToMainList(project);
                    Core.getIOOptions().setCurrentDirectory(file.getAbsoluteFile().getParentFile());
                } catch (ExecutionException problem) {
                    Throwable cause = problem.getCause();
                    String message = saving ? FileFailure.writing(cause, cause.getMessage())
                            : FileFailure.reading(cause, cause.getMessage());
                    report(owner, file.getName() + "\n" + message);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    report(owner, "The file operation stopped. Please try again.");
                }
            }
        }.execute();
        busy.setVisible(true);
    }
}
