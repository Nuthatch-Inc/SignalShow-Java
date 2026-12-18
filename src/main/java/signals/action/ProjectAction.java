package signals.action;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import signals.core.Core;
import signals.core.FunctionProducer;
import signals.core.ProjectIO;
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
        FunctionProducer selected = null;
        if (saving) {
            if (!(Core.getFunctionList().getSelectedItem() instanceof FunctionProducer item)) return;
            selected = item;
        }
        JFileChooser chooser = new JFileChooser(Core.getIOOptions().getCurrentDirectory());
        chooser.setDialogTitle(saving ? "Save Selected Project and Its Inputs" : "Open Project");
        chooser.setFileFilter(new FileNameExtensionFilter("SignalShow project (*.ssproj)", EXTENSION));
        int answer = saving ? chooser.showSaveDialog(owner) : chooser.showOpenDialog(owner);
        if (answer != JFileChooser.APPROVE_OPTION) return;
        File path = saving ? projectName(chooser.getSelectedFile()) : chooser.getSelectedFile();
        try {
            if (saving) Core.getGUI().saveContent();
            run(owner, path, selected);
        } catch (RuntimeException problem) {
            report(owner, "Finish editing the current calculation and try again.");
        }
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

    private void run(JFrame owner, File file, FunctionProducer source) {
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
                return OutputFile.saveAll(List.of(ProjectIO.output(file, source)), files -> confirm(busy, file))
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
