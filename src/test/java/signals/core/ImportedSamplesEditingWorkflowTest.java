package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.image.renderable.ParameterBlock;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import signals.gui.Borders;
import signals.gui.datagenerator.*;
import signals.gui.plot.ImageDisplayPanel;
import signals.gui.plot.PlottingMath;
import signals.io.ComplexIO;
import signals.operation.SquaredMagnitudeOp;

class ImportedSamplesEditingWorkflowTest extends MathAuditSupport {
    @TempDir Path directory;
    private Borders previousBorders;
    private DataGeneratorCollections previousGenerators;

    @BeforeEach void prepareEditors() {
        previousBorders = Core.get().borders;
        previousGenerators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void restoreEditors() {
        Core.get().borders = previousBorders;
        Core.get().dataGeneratorCollections = previousGenerators;
    }

    @ParameterizedTest @CsvSource({"95,63,true", "63,95,true", "95,63,false", "64,128,true", "1,1,true", "1,1,false"})
    void imageAxesCoverTheLastSampleEvenForOddSizes(int width, int height, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new ImageDisplayPanel(new Dimension(256, 256)) {
                PlottingMath axes() { return plottingMath; }
            };
            try {
                panel.setIndices(width, height, centered);
                int size = Math.max(width, height);
                if (size == 1) {
                    assertEquals(127.5, panel.axes().mathToPlotX(0));
                    assertEquals(127.5, panel.axes().mathToPlotY(0));
                    return;
                }
                int first = centered ? -size / 2 : 0;
                int last = first + size - 1;
                assertEquals(0, panel.axes().mathToPlotX(first), 1e-12);
                assertEquals(255, panel.axes().mathToPlotX(last), 1e-12);
                assertEquals(255, panel.axes().mathToPlotY(first), 1e-12);
                assertEquals(0, panel.axes().mathToPlotY(last), 1e-12);
            } finally {
                panel.deconstruct();
            }
        });
    }

    @ParameterizedTest
    @CsvSource({"95,63,true,false", "95,63,false,false", "128,95,true,false", "95,64,false,false",
                "95,63,true,true", "95,63,false,true", "128,95,true,true", "95,64,false,true"})
    void originEditsPreserveActualImportedDimensions(int width, int height, boolean centered,
                                                     boolean project) throws Exception {
        var image = (Function2D) load(width, height, centered, project);
        var defaults = Core.getFunctionCreationOptions();
        int defaultWidth = defaults.getDefaultDimensionX2D();
        int defaultHeight = defaults.getDefaultDimensionY2D();
        double[] real = image.getReal().clone();
        double[] imaginary = image.getImaginary().clone();
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ReImFunction2DToolBar(image, image.newState) {
                @Override public void setContent(Component c, String tab) {}
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                var widths = (JComboBox<?>) field(toolbar, "widthSelector");
                var heights = (JComboBox<?>) field(toolbar, "heightSelector");
                var origin = (JCheckBox) field(toolbar, "zeroCenteredCheckBox");
                assertEquals(width, widths.getSelectedItem());
                assertEquals(height, heights.getSelectedItem());
                origin.doClick(0);
                assertAll(
                    () -> assertEquals(width, image.getDimensionX()),
                    () -> assertEquals(height, image.getDimensionY()),
                    () -> assertEquals(!centered, image.isZeroCentered()));
                origin.doClick(0);
                assertArrayEquals(real, image.getReal());
                assertArrayEquals(imaginary, image.getImaginary());
                var next = (Function2D) FunctionFactory.createZeroFunction2D();
                var presets = Arrays.asList(defaults.getAvailableDimensions());
                assertEquals(presets.contains(width) ? width : defaultWidth, next.getDimensionX());
                assertEquals(presets.contains(height) ? height : defaultHeight, next.getDimensionY());
                heights.setSelectedItem(128);
                assertEquals(128, image.getDimensionY());
                widths.setSelectedItem(64);
                assertEquals(64, image.getDimensionX());
                assertEquals(64, image.getDimensionY());
            } finally {
                ((CreateFunctionPart2DPanel) field(toolbar, "editor")).deconstruct();
                toolbar.deconstruct();
            }
        });
    }

    @ParameterizedTest @CsvSource({"true,false", "false,false", "true,true", "false,true"})
    void singleSignalOriginEditsKeepCustomDimensions(boolean centered, boolean project) throws Exception {
        var samples = (Function1D) load(95, 1, centered, project);
        int defaultSize = Core.getFunctionCreationOptions().getDefaultDimension1D();
        var real = samples.getReal().clone();
        var imaginary = samples.getImaginary().clone();
        SwingUtilities.invokeAndWait(() -> {
            var toolbar = new ReImFunction1DToolBar(samples) {
                @Override public void setContent(Component c, String tab) {}
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                var size = (JComboBox<?>) field(toolbar, "dimensionSelector");
                var origin = (JCheckBox) field(toolbar, "zeroCenteredCheckBox");
                assertEquals(95, size.getSelectedItem());
                origin.doClick(0);
                assertEquals(95, samples.getDimension());
                assertEquals(!centered, samples.isZeroCentered());
                origin.doClick(0);
                assertArrayEquals(real, samples.getReal());
                assertArrayEquals(imaginary, samples.getImaginary());
                assertEquals(defaultSize, ((Function1D) FunctionFactory.createZeroFunction1D()).getDimension());
                size.setSelectedItem(64);
                assertEquals(64, samples.getDimension());
                assertEquals(64, ((Function1D) FunctionFactory.createZeroFunction1D()).getDimension());
            } finally {
                toolbar.deconstruct();
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void renamingImportedSamplesSurvivesCalculationsAndAnotherExport(boolean image) throws Exception {
        var samples = load(64, image ? 32 : 1, false, true);
        var op = new SquaredMagnitudeOp(new ParameterBlock());
        var operations = new ArrayList<Operation>(List.of(op));
        var rule = new CombineOpsRule(new int[]{op.getPriority(), CombineOpsRule.FUNCTION}, operations);
        var source = new ArrayList<FunctionProducer>(List.of(samples));
        OperatorSystem linked = image ? new OperatorSystem2D(rule, source, operations)
                                      : new OperatorSystem1D(rule, source, operations);
        assertTrue(linked.getFunction().getCompactDescriptor().contains("Initial"));
        SwingUtilities.invokeAndWait(() -> {
            FunctionToolBar toolbar = image ? new ReImFunction2DToolBar(samples, false) {
                @Override public void setContent(Component c, String tab) {}
                @Override protected void refreshLibrary() {}
            } : new ReImFunction1DToolBar(samples) {
                @Override public void setContent(Component c, String tab) {}
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                ((JTextField) field(toolbar, "nameTextField")).setText("Revised");
            } finally {
                if (field(toolbar, "editor") instanceof CreateFunctionPart2DPanel editor) editor.deconstruct();
                toolbar.deconstruct();
            }
        });
        long revisedVersion = samples.getID();
        samples.setDescriptor("Revised");
        assertEquals(revisedVersion, samples.getID());
        Path file = directory.resolve("export.txt");
        ComplexIO.write(file.toFile(), samples);
        var reopened = ComplexIO.read(file.toFile());
        var project = directory.resolve("revised.ssproj").toFile();
        ProjectIO.output(project, linked).save();
        var graph = ProjectIO.open(project);
        assertEquals("Revised", graph.getFirst().getFunction().getCompactDescriptor());
        assertTrue(graph.getLast().getFunction().getCompactDescriptor().contains("Revised"));
        assertAll(
            () -> assertEquals("Revised", samples.getCompactDescriptor()),
            () -> assertTrue(samples.getLongDescriptor().contains("Revised")),
            () -> assertTrue(linked.getFunction().getCompactDescriptor().contains("Revised")),
            () -> assertEquals("Revised", reopened.getDescriptor()),
            () -> assertArrayEquals(samples.getReal(), reopened.getReal()),
            () -> assertArrayEquals(samples.getImaginary(), reopened.getImaginary()));
    }

    private Function load(int width, int height, boolean centered, boolean project) throws IOException {
        double[] real = new double[width * height], imaginary = new double[real.length];
        for (int i = 0; i < real.length; i++) {
            real[i] = (i % 11) / 8.0;
            imaginary[i] = -(i % 17) / 16.0;
        }
        var initial = height == 1 ? FunctionFactory.createFunction1D(real, imaginary, centered, "Initial")
                : FunctionFactory.createFunction2D(real, imaginary, centered, "Initial", width, height);
        Path file = directory.resolve("samples.txt");
        ComplexIO.write(file.toFile(), initial);
        Function imported = ComplexIO.read(file.toFile());
        if (!project) return imported;
        var saved = directory.resolve("samples.ssproj").toFile();
        ProjectIO.output(saved, imported).save();
        return ProjectIO.open(saved).getLast().getFunction();
    }

    private static Object field(Object owner, String name) {
        for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field f = type.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(owner);
            } catch (NoSuchFieldException ignored) {
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
        throw new AssertionError("Missing field " + name);
    }
}
