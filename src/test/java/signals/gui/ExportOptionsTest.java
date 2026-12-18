package signals.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.image.renderable.ParameterBlock;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.JFormattedTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import signals.core.Constants.Part;
import signals.core.Core;
import signals.core.DisplayOptions;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionCreationOptions;
import signals.core.FunctionFactory;
import signals.core.IOOptions;
import signals.core.RealImagFunction2D;
import signals.functionterm.BinomialNoiseFunctionTerm1D;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.io.ComplexIO;
import signals.io.ImageWriter.ImageType;
import signals.operation.PhaseDetourHologramOp;
import signals.io.OutputFile;
import signals.io.TextImport;

/** Headless coverage of the controls and output plans used by the modal export dialogs. */
class ExportOptionsTest {
    @TempDir Path directory;
    private final IOOptions preferences = new IOOptions();
    private final Map<Field, Object> previous = new LinkedHashMap<>();
    private int submissions;
    private final AbstractAction submit = new AbstractAction() {
        @Override public void actionPerformed(ActionEvent event) { submissions++; }
    };

    @BeforeEach void setup() throws Exception {
        preferences.setCurrentDirectory(directory.toFile());
        install("functionCreationOptions", new FunctionCreationOptions());
        install("displayOptions", new DisplayOptions());
        install("colors", new Colors());
    }

    private void install(String name, Object service) throws Exception {
        Field field = Core.class.getDeclaredField(name);
        field.setAccessible(true);
        previous.put(field, field.get(Core.get()));
        field.set(Core.get(), service);
    }

    @AfterEach void restore() throws Exception {
        for (var entry : previous.entrySet()) entry.getKey().set(Core.get(), entry.getValue());
    }

    @Test void labeledControlsRejectAnEmptySelectionAndBlankFilename() throws Exception {
        onEdt(() -> {
            var panel = new ExportOptions(preferences, "", true, submit, ImageType.values());
            assertEquals("File prefix", panel.path.getAccessibleContext().getAccessibleName());
            assertEquals("Format", panel.format.getAccessibleContext().getAccessibleName());
            assertEquals("Browse…", panel.browse.getAccessibleContext().getAccessibleName());
            assertEquals(directory.resolve("signal_REAL_PART.tiff").toFile(), panel.destination(Part.REAL_PART));
            assertTrue(submit.isEnabled());
            panel.parts.get(Part.REAL_PART).setSelected(false);
            panel.path.postActionEvent();
            assertFalse(submit.isEnabled());
            assertEquals(0, submissions);
            assertEquals(List.of(Part.REAL_PART), preferences.getOutputParts());
            panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
            panel.path.setText("  ");
            assertFalse(submit.isEnabled());
            assertThrows(IOException.class, () -> panel.destination(Part.IMAGINARY_PART));
            panel.path.setText(directory.toString());
            assertThrows(IOException.class, () -> panel.destination(Part.IMAGINARY_PART));
            panel.path.setText("Study.2");
            panel.path.postActionEvent();
            assertTrue(submit.isEnabled());
            assertEquals(1, submissions);
            assertEquals(directory.resolve("Study.2_IMAGINARY_PART.tiff").toFile(), panel.destination(Part.IMAGINARY_PART));
            return null;
        });
    }

    @Test void shotFormatsAndFilenamesStayUnambiguous() throws Exception {
        onEdt(() -> {
            var panel = new ExportOptions(preferences, "../a/b", false, submit, SaveImageDialog.formats());
            assertEquals("Filename", panel.path.getAccessibleContext().getAccessibleName());
            assertEquals(directory.toFile(), panel.destination(null).getParentFile());
            assertEquals(ImageType.PNG, panel.type());
            assertEquals(4, panel.format.getItemCount());
            for (int i = 0; i < panel.format.getItemCount(); i++) {
                panel.format.setSelectedIndex(i);
                assertNotEquals(ImageType.TEXT, panel.type());
                assertNotEquals(ImageType.CSV, panel.type());
            }
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.forLanguageTag("tr"));
                panel.path.setText("Study.2.TIFF");
                panel.format.setSelectedItem(".png");
                assertEquals(directory.resolve("Study.2.png").toFile(), panel.destination(null));
                panel.format.setSelectedItem(".tiff");
                assertEquals(directory.resolve("Study.2.TIFF").toFile(), panel.destination(null));
            } finally {
                Locale.setDefault(original);
            }
            return null;
        });
    }

    @Test void cancellationAndRetryUseTheExactPartNamesAndCommitPreferencesOnlyOnSuccess() throws Exception {
        Path next = Files.createDirectory(directory.resolve("experiment.1"));
        Path real = Files.writeString(next.resolve("Trial.2_REAL_PART.txt"), "original");
        Path imaginary = next.resolve("Trial.2_IMAGINARY_PART.txt");
        onEdt(() -> {
            var signal = (Function1D) FunctionFactory.createFunction1D(
                new double[] {1, -2, 3, 4}, new double[] {8, 7, -6, 5}, true, "Test");
            var panel = new ExportOptions(preferences, "Test", true, submit, ImageType.TEXT);
            panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
            panel.path.setText(next.resolve("Trial.2.txt").toString());
            List<OutputFile> outputs = SaveFunction1DDialog.outputs(panel, signal);
            assertFalse(await(panel.save(outputs, preferences, files -> {
                assertEquals(List.of(real.toFile()), files);
                return false;
            })));
            assertEquals("original", Files.readString(real));
            assertFalse(Files.exists(imaginary));
            assertEquals(directory.toFile(), preferences.getCurrentDirectory());
            assertEquals(List.of(Part.REAL_PART), preferences.getOutputParts());

            panel.path.setText(next.resolve("missing/Trial.2.txt").toString());
            assertThrows(IOException.class, () -> await(panel.save(
                    SaveFunction1DDialog.outputs(panel, signal), preferences, files -> true)));
            assertEquals(directory.toFile(), preferences.getCurrentDirectory());
            assertEquals(List.of(Part.REAL_PART), preferences.getOutputParts());

            panel.path.setText(next.resolve("Trial.2").toString());
            assertTrue(await(panel.save(SaveFunction1DDialog.outputs(panel, signal), preferences, files -> true)));
            assertEquals(next.toFile(), preferences.getCurrentDirectory());
            assertEquals(List.of(Part.REAL_PART, Part.IMAGINARY_PART), preferences.getOutputParts());
            assertEquals("\n1.0\n-2.0\n3.0\n4.0", Files.readString(real));
            assertEquals("\n8.0\n7.0\n-6.0\n5.0", Files.readString(imaginary));
            return null;
        });
    }


    @Test void browsingAnExistingExportKeepsThePrefixAndFormat() throws Exception {
        Path folder = Files.createDirectory(directory.resolve("Exp.2"));
        onEdt(() -> {
            var panel = new ExportOptions(preferences, "Study", true, submit, ImageType.values());
            for (Part selected : Part.values()) {
                var prior = Files.writeString(folder.resolve("Trial.3_" + selected + ".CSV"), "prior");
                panel.format.setSelectedItem(".png");
                panel.acceptSelection(prior.toFile());
                assertAll(
                        () -> assertEquals(ImageType.CSV, panel.type()),
                        () -> assertEquals(prior.toFile(), panel.destination(selected)),
                        () -> assertEquals(folder.resolve("Trial.3_REAL_PART.CSV").toFile(), panel.destination(Part.REAL_PART)));
                assertEquals(List.of(Part.REAL_PART), panel.selectedParts());
                assertEquals(directory.toFile(), preferences.getCurrentDirectory());
            }
            panel.path.setText("Trial_REAL_PART");
            assertEquals(folder.resolve("Trial_REAL_PART_REAL_PART.csv").toFile(), panel.destination(Part.REAL_PART));
            panel.acceptSelection(folder.resolve("New_REAL_PART.csv").toFile());
            assertEquals(folder.resolve("New_REAL_PART_REAL_PART.csv").toFile(), panel.destination(Part.REAL_PART));
            return null;
        });
    }

    @Test void browsingASingleFileSelectsOnlySupportedFormatsAndKeepsTheName() throws Exception {
        var jpeg = Files.writeString(directory.resolve("Plot_REAL_PART.JPEG"), "prior");
        onEdt(() -> {
            var shot = new ExportOptions(preferences, "Study", false, submit, SaveImageDialog.formats());
            shot.acceptSelection(jpeg.toFile());
            assertEquals(ImageType.JPG, shot.type());
            assertEquals(jpeg.toFile(), shot.destination(null));
            shot.acceptSelection(directory.resolve("Study.txt").toFile());
            assertEquals(ImageType.JPG, shot.type());
            assertEquals(directory.resolve("Study.jpg").toFile(), shot.destination(null));
            shot.acceptSelection(directory.resolve("Study.2").toFile());
            assertEquals(directory.resolve("Study.2.jpg").toFile(), shot.destination(null));
            return null;
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void textChannelsRemainPortableAcrossNumberFormats(boolean image) throws Exception {
        double[] real = {1.234, -23.456, 123.456, 1234.567, -0.125, 1.234e-7, -1.234e13, 9.876,
                1, 10, -0.0, Double.MIN_VALUE, 1.0e7, 1.2e8, 123.555, Double.MAX_VALUE};
        double[] imaginary = Arrays.stream(real).map(x -> -x).toArray();
        Locale original = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.US);
            onEdt(() -> {
                var panel = new ExportOptions(preferences, "Wave", true, submit, ImageType.TEXT);
                panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
                var outputs = image
                        ? SaveFunction2DDialog.outputs(panel, (Function2D) FunctionFactory.createFunction2D(
                                real, imaginary, true, "Wave", 4, 4))
                        : SaveFunction1DDialog.outputs(panel, (Function1D) FunctionFactory.createFunction1D(
                                real, imaginary, true, "Wave"));
                assertTrue(await(panel.save(outputs, preferences, files -> fail())));
                return null;
            });
            for (Locale locale : List.of(Locale.US, Locale.GERMANY, Locale.ITALY, Locale.FRANCE,
                    Locale.forLanguageTag("es-ES"))) {
                Locale.setDefault(Locale.Category.FORMAT, locale);
                for (Part part : List.of(Part.REAL_PART, Part.IMAGINARY_PART)) {
                    var file = directory.resolve("Wave_" + part + ".txt").toFile();
                    double[] samples = image ? TextImport.read2D(file).values() : TextImport.read1D(file);
                    assertArrayEquals(part == Part.REAL_PART ? real : imaginary, samples, locale + " " + part);
                }
            }
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, original);
        }
    }

    @ParameterizedTest @ValueSource(strings = {"curve", "image", "csv"})
    void lateInvalidChannelLeavesBothEarlierFilesAvailable(String mode) throws Exception {
        boolean csv = "csv".equals(mode);
        boolean curve = "curve".equals(mode);
        String suffix = csv ? ".csv" : ".txt";
        var real = Files.writeString(directory.resolve("Pair_REAL_PART" + suffix), "first");
        var imag = Files.writeString(directory.resolve("Pair_IMAGINARY_PART" + suffix), "second");
        onEdt(() -> {
            var panel = new ExportOptions(preferences, "Pair", true, submit, csv ? ImageType.CSV : ImageType.TEXT);
            panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
            var signal = curve
                    ? FunctionFactory.createFunction1D(new double[4], new double[4], true, "Pair")
                    : FunctionFactory.createFunction2D(new double[4], new double[4], true, "Pair", 2, 2);
            signal.getImaginary()[3] = Double.POSITIVE_INFINITY;
            var outputs = curve ? SaveFunction1DDialog.outputs(panel, (Function1D) signal)
                    : SaveFunction2DDialog.outputs(panel, (Function2D) signal);
            var problem = assertThrows(IOException.class, () -> await(panel.save(outputs, preferences, files -> true)));
            assertTrue(problem.getMessage().contains("Imaginary Part sample 4"));
            assertEquals("first", Files.readString(real));
            assertEquals("second", Files.readString(imag));
            signal.getImaginary()[3] = -4;
            assertTrue(await(panel.save(outputs, preferences, files -> true)));
            assertTrue(Files.readString(imag).contains("-4.0"));
            assertTrue(Files.readString(real).contains("0.0"));
            return null;
        });
    }

    private static JFormattedTextField entry(Component root, String name) {
        if (root instanceof JFormattedTextField input
                && String.valueOf(input.getAccessibleContext().getAccessibleName()).startsWith(name)) return input;
        if (root instanceof Container group) for (var child : group.getComponents()) {
            var found = entry(child, name);
            if (found != null) return found;
        }
        return null;
    }

    @Test void bothChannelsReadTheApprovedPhaseSeedAndKeepThePreviousFileOnCancel() throws Exception {
        var old = Files.writeString(directory.resolve("phase.txt"), "keep");
        onEdt(() -> {
            var grid = FunctionFactory.createFunction2D(new double[]{1,2,3,4}, new double[]{2,3,4,5}, true, "grid", 2, 2);
            var phase = new PhaseDetourHologramOp(new ParameterBlock());
            phase.setRandomPhase(true);
            var first = phase.create(grid);
            var seed = entry(phase.getOptionsInterface(), "Phase seed");
            seed.setText("42");
            var pending = new PendingParameter(seed, () -> true);
            pending.validate();
            var panel = new ExportOptions(preferences, "phase", false, submit, ImageType.TEXT);
            var outputs = SaveFunctionDialog.plan(first, () -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                return phase.create(grid);
            }, pending, result -> List.of(ComplexIO.output(panel.destination(null), result)));
            assertFalse(await(panel.save(outputs, preferences, files -> false)));
            assertEquals("keep", Files.readString(old));
            assertEquals("42", seed.getText());
            assertEquals(1, phase.getPhaseSeed());
            assertTrue(await(panel.save(outputs, preferences, files -> true)));
            assertEquals(42, phase.getPhaseSeed());
            var expected = phase.create(grid);
            assertFalse(Arrays.equals(first.getReal(), expected.getReal()));
            var loaded = ComplexIO.readSamples(old.toFile()).get();
            assertEquals(expected.getCompactDescriptor(), loaded.getCompactDescriptor());
            assertArrayEquals(expected.getReal(), loaded.getReal());
            assertArrayEquals(expected.getImaginary(), loaded.getImaginary());
            return null;
        });
    }

    @Test void sourceExportReadsTheNewTrialCountAfterConfirmation() throws Exception {
        install("borders", new Borders());
        install("dataGeneratorCollections", new signals.core.DataGeneratorCollections());
        onEdt(() -> {
            var term = (BinomialNoiseFunctionTerm1D) new BinomialNoiseFunctionTerm1D().getDefaultInstance();
            term.setParameter(100, BinomialNoiseFunctionTerm1D.TRIALS);
            term.setCenter(50);
            var signal = FunctionFactory.createFunction1D(term, 95, true, "counts");
            var toolbar = new ReImFunction1DToolBar(signal) {
                JFormattedTextField trials;
                @Override public void setContent(Component view, String tab) { trials = entry(view, "Trials"); }
                @Override protected void refreshLibrary() {}
            };
            try {
                toolbar.editPartA();
                signal.getReal();
                toolbar.trials.setText("20");
                var panel = new ExportOptions(preferences, "counts", true, submit, ImageType.TEXT);
                var pending = new PendingParameter(toolbar.trials, () -> true);
                var outputs = SaveFunctionDialog.plan(signal, signal, pending,
                        result -> SaveFunction1DDialog.outputs(panel, (Function1D) result));
                assertEquals(100, term.getN());
                assertTrue(await(panel.save(outputs, preferences, files -> fail())));
                assertEquals(20, term.getN());
                var file = panel.destination(Part.REAL_PART);
                var written = Files.readString(file.toPath()).strip().split("\\s+");
                assertEquals(95, written.length);
                for (String value : written) assertEquals(20, Double.parseDouble(value));
                // The Data editor intentionally centers plain text on a power-of-two grid.
                var padded = new double[128];
                Arrays.fill(padded, 16, 16 + 95, 20);
                assertArrayEquals(padded, TextImport.read1D(file));
            } finally { toolbar.deconstruct(); }
            return null;
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void aNewSelectionOrChangedFilenameCannotRedirectAnApprovedWrite(boolean newSelection) throws Exception {
        var old = Files.writeString(directory.resolve("old_REAL_PART.txt"), "keep");
        onEdt(() -> {
            var first = FunctionFactory.createFunction1D(new double[]{1}, new double[]{0}, false, "first");
            var next = FunctionFactory.createFunction1D(new double[]{2}, new double[]{0}, false, "second");
            var panel = new ExportOptions(preferences, "old", true, submit, ImageType.TEXT);
            var pending = new PendingParameter(new JFormattedTextField(1), () -> !newSelection);
            var outputs = SaveFunctionDialog.plan(first, () -> next, pending,
                    result -> SaveFunction1DDialog.outputs(panel, (Function1D) result));
            if (!newSelection) panel.path.setText("other");
            assertThrows(IOException.class, () -> await(panel.save(outputs, preferences, files -> true)));
            assertEquals("keep", Files.readString(old));
            assertFalse(Files.exists(directory.resolve("other_REAL_PART.txt")));
            return null;
        });
    }

    @Test void pairedRangeWaitsForConfirmationAndRunsOffSwing() throws Exception {
        Path prior = Files.writeString(directory.resolve("Pair_REAL_PART.png"), "prior");
        Path other = directory.resolve("Pair_IMAGINARY_PART.png");
        onEdt(() -> {
            var source = (Function2D) FunctionFactory.createFunction2D(
                    new double[] {-2, -1, -2, -1}, new double[] {0, 1, 0, 1}, false, "Pair", 2, 2);
            var image = new RealImagFunction2D(source.getPartA(), source.getPartB(), "Pair", 2, 2, false) {
                int reads;
                boolean sampledOnSwing;
                @Override public double[] getPart(signals.core.Constants.Part part) {
                    reads++;
                    sampledOnSwing |= SwingUtilities.isEventDispatchThread();
                    return super.getPart(part);
                }
            };
            var panel = new ExportOptions(preferences, "Pair", true, submit, ImageType.values());
            panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
            panel.format.setSelectedItem(".png");
            var first = FunctionFactory.createFunction2D(new double[4], new double[4], false, "old", 2, 2);
            int[] resolutions = {0};
            var pending = new PendingParameter(new JFormattedTextField(1), () -> true);
            var outputs = SaveFunctionDialog.plan(first, () -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                resolutions[0]++;
                return image;
            }, pending, result -> SaveFunction2DDialog.outputs(panel, (Function2D) result));
            assertFalse(await(panel.save(outputs, preferences, files -> false)));
            assertEquals(0, resolutions[0]);
            assertEquals("prior", Files.readString(prior));
            assertFalse(Files.exists(other));
            assertEquals(0, image.reads);
            assertTrue(await(panel.save(outputs, preferences, files -> true)));
            assertEquals(1, resolutions[0]);
            assertFalse(image.sampledOnSwing);
            assertEquals(85, ImageIO.read(prior.toFile()).getRaster().getSample(1, 0, 0));
            assertEquals(170, ImageIO.read(other.toFile()).getRaster().getSample(0, 0, 0));
            return null;
        });
    }

    @Test void pairedImageExportsShareARangeAndNumericExportsKeepTheSamples() throws Exception {
        onEdt(() -> {
            var image = (Function2D) FunctionFactory.createFunction2D(
                new double[] {-2, -1, -2, -1}, new double[] {0, 1, 0, 1}, false, "Paired", 2, 2);
            var panel = new ExportOptions(preferences, "Paired", true, submit, ImageType.values());
            panel.parts.get(Part.IMAGINARY_PART).setSelected(true);
            panel.format.setSelectedItem(".png");
            assertTrue(await(panel.save(SaveFunction2DDialog.outputs(panel, image), preferences, files -> fail())));
            var real = ImageIO.read(directory.resolve("Paired_REAL_PART.png").toFile());
            var imaginary = ImageIO.read(directory.resolve("Paired_IMAGINARY_PART.png").toFile());
            assertEquals(85, real.getRaster().getSample(1, 0, 0));
            assertEquals(170, imaginary.getRaster().getSample(0, 0, 0));
            panel.format.setSelectedItem(".csv");
            assertTrue(await(panel.save(SaveFunction2DDialog.outputs(panel, image), preferences, files -> fail())));
            assertEquals("-2.0,-1.0", Files.readAllLines(directory.resolve("Paired_REAL_PART.csv")).get(5));
            assertEquals("0.0,1.0", Files.readAllLines(directory.resolve("Paired_IMAGINARY_PART.csv")).get(5));
            return null;
        });
    }


    @ParameterizedTest @ValueSource(booleans = {false, true})
    void allSelectedPartsHaveTheExpectedValues(boolean image) throws Exception {
        onEdt(() -> {
            double[] real = new double[32], imaginary = new double[32];
            Arrays.setAll(real, i -> 3 * (i + 1));
            Arrays.setAll(imaginary, i -> (i % 2 == 0 ? 4 : -4) * (i + 1));
            var panel = new ExportOptions(preferences, "Parts", true, submit, ImageType.TEXT);
            panel.parts.values().forEach(button -> button.setSelected(true));
            var outputs = image
                    ? SaveFunction2DDialog.outputs(panel, (Function2D) FunctionFactory.createFunction2D(
                            real, imaginary, false, "Parts", 8, 4))
                    : SaveFunction1DDialog.outputs(panel, (Function1D) FunctionFactory.createFunction1D(
                            real, imaginary, false, "Parts"));
            assertEquals(Part.values().length, outputs.size());
            assertTrue(await(panel.save(outputs, preferences, files -> fail())));
            for (Part part : Part.values()) {
                String[] samples = Files.readString(directory.resolve("Parts_" + part + ".txt")).trim().split("\\s+");
                int offset = image ? 2 : 0;
                assertEquals(real.length + offset, samples.length);
                for (int i = 0; i < real.length; i++) {
                    double magnitude = 5 * (i + 1);
                    double expected = switch (part) {
                        case REAL_PART -> real[i];
                        case IMAGINARY_PART -> imaginary[i];
                        case MAGNITUDE -> magnitude;
                        case PHASE, UNWRAPPED_PHASE -> Math.atan2(imaginary[i], real[i]);
                        case SQUARED_MAGNITUDE -> magnitude * magnitude;
                        case LOG_MAGNITUDE -> Math.log10(magnitude);
                        case LOG_SQUARED_MAGNITUDE -> Math.log10(magnitude * magnitude);
                    };
                    assertEquals(expected, Double.parseDouble(samples[offset + i]), 1e-10, part + " at " + i);
                }
            }
            return null;
        });
    }

    @Test void exportAllowsEventsWhileWritingAndConfirmsOnSwing() throws Exception {
        var target = Files.writeString(directory.resolve("Existing.txt"), "old");
        onEdt(() -> {
            var panel = new ExportOptions(preferences, "Existing", false, submit, ImageType.TEXT);
            var output = new OutputFile(target.toFile(), temporary -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                var event = new CountDownLatch(1);
                SwingUtilities.invokeLater(event::countDown);
                try {
                    assertTrue(event.await(2, TimeUnit.SECONDS), "Swing stopped while writing");
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException(interrupted);
                }
                Files.writeString(temporary.toPath(), "new");
            });
            assertTrue(await(panel.save(List.of(output), preferences, files -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                assertEquals(List.of(target.toFile()), files);
                return true;
            })));
            assertEquals("new", Files.readString(target));
            return null;
        });
    }

    // Process Swing callbacks the way the modal dialog does, without creating a native window.
    private static boolean await(CompletableFuture<Boolean> result) throws IOException {
        var modal = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        result.whenCompleteAsync((saved, failure) -> modal.exit(), SwingUtilities::invokeLater);
        assertTrue(modal.enter());
        try {
            return result.join();
        } catch (CompletionException failure) {
            if (failure.getCause() instanceof IOException io) throw io;
            throw failure;
        }
    }

    private static void onEdt(Callable<Void> test) throws Exception {
        var task = new FutureTask<>(test);
        SwingUtilities.invokeLater(task);
        task.get(10, TimeUnit.SECONDS);
    }
}
