package signals.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import signals.core.Core;
import signals.core.Function;
import signals.core.FunctionProducer;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;

@SuppressWarnings("serial")
public abstract class SaveFunctionDialog extends SaveDialog {

    private Function function;
    private FunctionProducer source;
    private PendingParameter pending;

    SaveFunctionDialog(String title, Function function, boolean separateParts, ImageType... types) {
        super(Core.getFrame(), title, function.getDescriptor(), separateParts, types);
        this.function = function;
    }

    public void display(FunctionProducer source, PendingParameter pending) {
        this.source = source;
        this.pending = pending;
        display();
    }

    @FunctionalInterface
    interface Parts {
        List<OutputFile> outputs(Function signal) throws IOException;
    }

    abstract List<OutputFile> outputs(Function signal) throws IOException;

    @Override final List<OutputFile> outputs() throws IOException {
        return plan(function, source, pending, this::outputs);
    }

    static List<OutputFile> plan(Function preview, FunctionProducer source, PendingParameter pending, Parts parts)
            throws IOException {
        var targets = parts.outputs(preview);
        if (pending == null || pending.field() == null) return targets;

        // OutputFile starts its serial writes only after replacement approval. An
        // operation can then yield a different sampled Function. Resolve it once
        // so all parts use the same samples and paired images share one range.
        class Batch {
            List<OutputFile> resolved;

            List<OutputFile> refresh() throws IOException {
                Function result = source.getFunction();
                if (result == null) throw new IOException("Complete the calculation before exporting its samples.");
                if (result == preview) return targets;
                var files = parts.outputs(result);
                if (!files.stream().map(OutputFile::target).toList()
                        .equals(targets.stream().map(OutputFile::target).toList()))
                    throw new IOException("The export destinations changed. Select the files again.");
                return files;
            }

            OutputFile part(int index) {
                return new OutputFile(targets.get(index).target(), temporary -> {
                    if (resolved == null || index == 0) resolved = pending.publish(this::refresh);
                    resolved.get(index).writer().write(temporary);
                });
            }
        }
        var batch = new Batch();
        var outputs = new ArrayList<OutputFile>(targets.size());
        for (int i = 0; i < targets.size(); i++) outputs.add(batch.part(i));
        return outputs;
    }

    @Override public void dispose() {
        super.dispose();
        // Native accessibility can outlive a closed dialog. Release its sample data.
        function = null;
        source = null;
        pending = null;
    }
}
