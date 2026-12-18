package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.lang.ref.SoftReference;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;

import signals.core.Constants.Part;
import signals.functionterm.DataFunctionTerm1D;
import signals.functionterm.DataFunctionTerm2D;
import signals.operation.PlusOp;
import signals.operation.ScaleOp;
import signals.operation.SquaredMagnitudeOp;

class SampleCacheWorkflowTest extends MathAuditSupport {
    // Model a reference cleared just after a successful lookup without forcing a collection.
    private static <T> SoftReference<T> once(T value) {
        return new SoftReference<>(value) {
            @Override public T get() {
                T current = super.get();
                clear();
                return current;
            }
        };
    }

    @ParameterizedTest @EnumSource(value = Part.class, names = {"REAL_PART", "IMAGINARY_PART", "MAGNITUDE", "PHASE"})
    void sampleAccessRetainsTheFirstSuccessfulLookup(Part part) {
        var signal = image(new double[]{3, 4, 5, 6}, new double[]{4, -3, 0, 8}, 2, 2, true);
        var expected = signal.getPart(part);
        var ref = once(expected);
        switch (part) {
            case REAL_PART -> signal.real = ref;
            case IMAGINARY_PART -> signal.imaginary = ref;
            case MAGNITUDE -> signal.magnitude = ref;
            case PHASE -> signal.phase = ref;
            default -> throw new AssertionError(part);
        }
        assertSame(expected, signal.getPart(part));
        assertArrayEquals(expected, signal.getPart(part));
    }

    @Test void linkedResultRetainsTheFirstSuccessfulLookupThenRecomputes() {
        var signal = image(new double[]{3, 4, 5, 6}, new double[]{4, -3, 0, 8}, 2, 2, true);
        var operation = unary(signal, new SquaredMagnitudeOp(new ParameterBlock()));
        var expected = operation.getFunction();
        operation.output = once(expected);
        assertSame(expected, operation.getFunction());
        var refreshed = operation.getFunction();
        assertNotSame(expected, refreshed);
        assertArrayEquals(new double[]{25, 25, 25, 100}, refreshed.getReal(), 1e-12);
    }

    @Test void reusedCalculationVisitsTheOriginalOnceAndRespondsToEdits() {
        var current = new AtomicReference<>(image(new double[]{1, 2, 3, 4}, new double[4], 2, 2, true));
        var reads = new AtomicInteger();
        FunctionProducer source = () -> {
            reads.incrementAndGet();
            return current.get();
        };
        for (int step = 0; step < 10; step++) {
            var operation = new PlusOp(new ParameterBlock());
            var operations = new ArrayList<Operation>(List.of(operation));
            var rule = new CombineOpsRule(new int[]{CombineOpsRule.FUNCTION, operation.getPriority(),
                    CombineOpsRule.FUNCTION}, operations);
            source = new OperatorSystem2D(rule, new ArrayList<>(List.of(source, source)), operations);
        }
        for (int pass = 0; pass < 3; pass++) {
            if (pass == 2) current.set(image(new double[]{8, 7, 6, 5}, new double[4], 2, 2, true));
            reads.set(0);
            var result = source.getFunction();
            assertEquals(1, reads.get());
            for (int i = 0; i < 4; i++) assertEquals(1024 * current.get().getReal()[i], result.getReal()[i]);
        }
    }

    @Test void aCycleReturnsNoSampleUntilTheEditorReplacesTheLink() {
        var signal = image(new double[]{3, 4, 5, 6}, new double[]{4, -3, 0, 8}, 2, 2, true);
        var operation = unary(signal, new SquaredMagnitudeOp(new ParameterBlock()));
        assertNotNull(operation.getFunction());
        operation.getInputList().set(0, operation);
        assertNull(operation.getFunction());
        operation.getInputList().set(0, signal);
        assertArrayEquals(new double[]{25, 25, 25, 100}, operation.getFunction().getReal(), 1e-12);
    }

    @ParameterizedTest @CsvSource({"false,false","false,true","true,false","true,true"})
    void reopeningSharedInputsSurvivesReclamationAndEdits(boolean image, boolean centered,
                                                          @TempDir Path folder) throws Exception {
        double[] re = {1, 2, 3, 4}, im = {2, 1, -1, -2};
        Function original = image ? image(re, im, 2, 2, centered)
                : FunctionFactory.createFunction1D(re, im, centered, "source");
        var scale = (ScaleOp) new ScaleOp().getDefaultInstance();
        scale.setValue(0, 2);
        var inner = calculation(image, scale, List.of(original));
        var outer = calculation(image, new PlusOp(new ParameterBlock()), List.of(inner, inner));
        var file = folder.resolve("linked.ssproj").toFile();
        ProjectIO.output(file, outer).save();
        var graph = ProjectIO.open(file);
        assertEquals(3, graph.size());
        var source = (Function) graph.getFirst();
        var child = (OperatorSystem) graph.get(1);
        var root = (OperatorSystem) graph.getLast();
        assertSame(child, root.getInputList().get(0));
        assertSame(child, root.getInputList().get(1));
        assertNull(root.output);
        assertNull(child.output);
        var previous = root.getFunction();
        assertEquals(centered, previous.isZeroCentered());
        assertArrayEquals(new double[]{4, 8, 12, 16}, previous.getReal());
        assertArrayEquals(new double[]{8, 4, -4, -8}, previous.getImaginary());

        child.output.clear();
        var rebuilt = root.getFunction();
        assertNotSame(previous, rebuilt);
        assertArrayEquals(previous.getReal(), rebuilt.getReal());
        assertArrayEquals(previous.getImaginary(), rebuilt.getImaginary());

        assertInstanceOf(ScaleOp.class, child.getOpList().getFirst()).setValue(0, -3);
        child.freeMemory();
        assertArrayEquals(new double[]{-6, -12, -18, -24}, root.getFunction().getReal());
        if (source instanceof Function2D grid) {
            ((DataFunctionTerm2D) grid.getPartA().getTermsList().getFirst()).getOriginalData()[0] = 9;
        } else {
            ((DataFunctionTerm1D) ((Function1D) source).getPartA().getTermsList().getFirst()).getOriginalData()[0] = 9;
        }
        source.freeMemory();
        source.modifyID();
        var edited = root.getFunction();
        assertArrayEquals(new double[]{-54, -12, -18, -24}, edited.getReal());
        assertArrayEquals(new double[]{-12, -6, 6, 12}, edited.getImaginary());
        assertArrayEquals(new double[]{4, 8, 12, 16}, previous.getReal());
        assertArrayEquals(re, original.getReal());
        ProjectIO.output(file, root).save();
        var again = ProjectIO.open(file).getLast().getFunction();
        assertArrayEquals(edited.getReal(), again.getReal());
        assertArrayEquals(edited.getImaginary(), again.getImaginary());
    }

    private static OperatorSystem calculation(boolean image, Operation operation, List<FunctionProducer> inputs) {
        var ops = new ArrayList<Operation>(List.of(operation));
        int[] tokens = inputs.size() == 1 ? new int[]{operation.getPriority(), CombineOpsRule.FUNCTION}
                : new int[]{CombineOpsRule.FUNCTION, operation.getPriority(), CombineOpsRule.FUNCTION};
        var rule = new CombineOpsRule(tokens, ops);
        return image ? new OperatorSystem2D(rule, new ArrayList<>(inputs), ops)
                : new OperatorSystem1D(rule, new ArrayList<>(inputs), ops);
    }
}
