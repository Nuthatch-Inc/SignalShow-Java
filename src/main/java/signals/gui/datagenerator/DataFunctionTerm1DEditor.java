package signals.gui.datagenerator;

import java.awt.CardLayout;
import java.io.File;
import signals.functionterm.AnalyticFunctionTerm;
import signals.functionterm.DataFunctionTerm1D;
import signals.io.TextImport;

@SuppressWarnings("serial")
public class DataFunctionTerm1DEditor extends AnalyticFunctionTerm1DEditor {
    final SampleLoadPanel<double[]> loadFilePanel;
    final AnalyticInteractivePlot plot;
    private final CardLayout layout = new CardLayout();
    private final EditAnalyticFunctionTerm1DPanel editor;

    public DataFunctionTerm1DEditor(GUIEventBroadcaster broadcaster,
            GUIEvent.Descriptor modifiedDescriptor, EditAnalyticFunctionTerm1DPanel editor) {
        super(broadcaster, modifiedDescriptor);
        this.editor = editor;
        plot = new AnalyticInteractivePlot(broadcaster, modifiedDescriptor, editor);
        loadFilePanel = new SampleLoadPanel<>(this::emptyTerm, this::attach);
        loadFilePanel.addSource("Load Text File", TextImport::read1D);
        setLayout(layout);
        add(loadFilePanel, "file");
        add(plot, "plot");
    }

    private DataFunctionTerm1D emptyTerm() {
        return editor.getEditor() == this && editor.currentFunction == currentFunction
                && currentFunction instanceof DataFunctionTerm1D data && !data.hasData() ? data : null;
    }

    private void attach(File file, double[] samples) {
        DataFunctionTerm1D data = emptyTerm();
        data.getParamBlock().addSource(samples);
        data.setDescriptor(file.getName());
        editor.updateDependents();
    }

    @Override public void setFunctionTerm(AnalyticFunctionTerm term) {
        if (currentFunction != term) loadFilePanel.cancel();
        if (!(term instanceof DataFunctionTerm1D data)) return;
        super.setFunctionTerm(data);
        if (data.hasData()) {
            plot.setFunctionTerm(data);
            showPlot();
        } else {
            layout.show(this, "file");
        }
    }

    public void showPlot() {
        layout.show(this, "plot");
    }

    @Override public void setIndices(double[] indices) {
        super.setIndices(indices);
        plot.setIndices(indices);
    }
}
