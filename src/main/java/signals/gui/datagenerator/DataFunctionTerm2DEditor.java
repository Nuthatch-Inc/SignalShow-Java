package signals.gui.datagenerator;

import java.awt.CardLayout;
import java.io.File;
import javax.swing.JPanel;
import signals.functionterm.AnalyticFunctionTerm2D;
import signals.functionterm.DataFunctionTerm2D;
import signals.io.ImageImport;
import signals.io.TextImport;

@SuppressWarnings("serial")
public class DataFunctionTerm2DEditor extends JPanel implements AnalyticFunctionTerm2DEditor {
    final SampleLoadPanel<ImageImport.Samples> loadFilePanel;
    final InteractiveFunctionTerm2DDisplay display;
    private final CardLayout layout = new CardLayout();
    private final EditImageFunctionTermPanel editor;
    private DataFunctionTerm2D currentFunction;

    public DataFunctionTerm2DEditor(EditImageFunctionTermPanel editor) {
        this.editor = editor;
        display = new InteractiveFunctionTerm2DDisplay(editor);
        loadFilePanel = new SampleLoadPanel<>(this::emptyTerm, this::attach);
        loadFilePanel.addSource("Load Text File", TextImport::read2D);
        loadFilePanel.addSource("Load Image", ImageImport::readSamples);
        setLayout(layout);
        add(loadFilePanel, "file");
        add(display, "plot");
    }

    private DataFunctionTerm2D emptyTerm() {
        return editor.getEditor() == this && editor.currentFunction == currentFunction
                && currentFunction != null && !currentFunction.hasData() ? currentFunction : null;
    }

    private void attach(File file, ImageImport.Samples samples) {
        samples.attach(currentFunction);
        setFunctionTerm(currentFunction);
        editor.updateDependents();
    }

    public void showPlot() {
        layout.show(this, "plot");
    }

    @Override public void setFunctionTerm(AnalyticFunctionTerm2D term) {
        if (term != currentFunction) loadFilePanel.cancel();
        currentFunction = term instanceof DataFunctionTerm2D data ? data : null;
        if (currentFunction != null && currentFunction.hasData()) {
            display.setFunctionTerm(currentFunction);
            showPlot();
        } else {
            layout.show(this, "file");
        }
    }

    @Override public void setIndices(int width, int height, boolean zeroCentered) {
        display.setIndices(width, height, zeroCentered);
    }
}
