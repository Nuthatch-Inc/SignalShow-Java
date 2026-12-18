package signals.gui.datagenerator;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import signals.core.*;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.TextListItem;
import signals.gui.plot.Indices;
import signals.io.ImageImport;
import signals.io.TextImport;

class SampleLoadWorkflowTest {
    @TempDir Path directory;
    private final Map<Field, Object> prior = new LinkedHashMap<>();
    private final GUIEventBroadcaster events = new GUIEventBroadcaster();
    private final CountDownLatch published = new CountDownLatch(1);
    private final AtomicBoolean onEdt = new AtomicBoolean();
    private final GUIEventListener observer = event -> {
        if (event.getDescriptor() != GUIEvent.Descriptor.MODIFIED) return;
        Object value = event.getValue(0);
        if ((value instanceof DataFunctionTerm1D curve && curve.hasData())
                || (value instanceof DataFunctionTerm2D image && image.hasData())) {
            onEdt.set(SwingUtilities.isEventDispatchThread());
            published.countDown();
        }
    };

    @BeforeEach void setup() throws Exception {
        service("functionCreationOptions", new FunctionCreationOptions());
        service("displayOptions", new DisplayOptions());
        service("colors", new Colors());
        service("borders", new Borders());
        service("ioOptions", new IOOptions());
        service("dataGeneratorCollections", new DataGeneratorCollections());
        events.addGUIEventListener(observer);
    }

    private void service(String name, Object value) throws Exception {
        Field field = Core.class.getDeclaredField(name);
        field.setAccessible(true);
        prior.put(field, field.get(Core.get()));
        field.set(Core.get(), value);
    }

    @AfterEach void restore() throws Exception {
        for (var entry : prior.entrySet()) entry.getKey().set(Core.get(), entry.getValue());
    }

    private static <T> T edt(Callable<T> work) throws Exception {
        var call = new FutureTask<>(work);
        SwingUtilities.invokeAndWait(call);
        return call.get();
    }

    private EditAnalyticFunctionTerm1DPanel curve() {
        var panel = new EditAnalyticFunctionTerm1DPanel(events, GUIEvent.Descriptor.MODIFIED);
        panel.setIndices(Indices.indices1D(16, true));
        panel.setFunctionTerm(new DataFunctionTerm1D().getDefaultInstance());
        panel.setDefaultWidth(true);
        assertInstanceOf(DataFunctionTerm1DEditor.class, panel.getEditor());
        return panel;
    }

    private static <T extends Component> T item(Container panel, Class<T> type, String text) {
        for (Component child : panel.getComponents()) {
            if (type.isInstance(child) && ((child instanceof JLabel label && text.equals(label.getText()))
                    || (child instanceof JButton button && text.equals(button.getText())))) return type.cast(child);
            if (child instanceof Container nested) {
                T found = item(nested, type, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void waitFor(CountDownLatch signal) {
        try {
            if (!signal.await(5, TimeUnit.SECONDS)) fail("No worker signal");
        } catch (InterruptedException ex) {
            throw new CancellationException();
        }
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void loadIntoCurrentCurveAndRetainEditsMadeDuringTheRead(boolean factor) throws Exception {
        File input = Files.writeString(directory.resolve("five numbers.txt"), "1 2 3 4 5").toFile();
        var panel = edt(this::curve);
        var widget = (DataFunctionTerm1DEditor)panel.getEditor();
        var target = (DataFunctionTerm1D)panel.currentFunction;
        var started = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> widget.loadFilePanel.load(input, file -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            started.countDown();
            waitFor(finish);
            return TextImport.read1D(file);
        }));
        waitFor(started);
        try {
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(item(widget, JButton.class, "Cancel import").isVisible());
                panel.setAmplitude(2);
                panel.setCenter(1);
                if (factor) {
                    panel.modeSelector.setSelectedItem("scale by factor");
                    panel.textFields[2].setText("1.5");
                } else {
                    panel.modeSelector.setSelectedItem("scale and zero-pad");
                    panel.textFields[2].setText("5");
                }
                assertFalse(target.hasData());
                assertNotNull(item(panel, JLabel.class, "—"));
            });
        } finally {
            finish.countDown();
        }
        waitFor(published);
        var source = edt(() -> {
            assertTrue(onEdt.get());
            assertSame(target, panel.currentFunction);
            assertTrue(widget.plot.isVisible());
            assertFalse(widget.loadFilePanel.isVisible());
            assertEquals(input.getParentFile(), Core.getIOOptions().getCurrentDirectory());
            assertEquals(input.getName(), target.getDescriptor());
            assertArrayEquals(new double[]{0,1,2,3,4,5,0,0}, target.getOriginalData());
            assertEquals(2, target.getAmplitude());
            assertEquals(1, target.getCenter());
            assertEquals(factor, target.usesFactor());
            if (factor) assertEquals(1.5, target.getScaleFactor());
            else assertEquals(2.5, target.getWidth());
            assertNotNull(item(panel, JLabel.class, factor ? "13 samples" : "5 samples"));
            panel.setAmplitude(3);
            return FunctionFactory.createFunction1D(target, 16, true, "trace");
        });
        File project = directory.resolve("curve.ssproj").toFile();
        ProjectIO.output(project, source).save();
        var reopened = (Function1D)ProjectIO.open(project).getFirst();
        var restored = (DataFunctionTerm1D)reopened.getPartA().getTermsList().getFirst();
        assertArrayEquals(source.getReal(), reopened.getReal());
        assertArrayEquals(target.getOriginalData(), restored.getOriginalData());
        assertEquals(3, restored.getAmplitude());
        assertEquals(1, restored.getCenter());
        assertEquals(target.getDescriptor(), restored.getDescriptor());
        assertEquals(target.getMode(), restored.getMode());
        if (factor) assertEquals(1.5, restored.getScaleFactor());
    }

    @Test void failedAllocationGivesAnAccessibleExplanationAndAllowsRetry() throws Exception {
        File valid=Files.writeString(directory.resolve("numbers.txt"), "2 3 5 7").toFile();
        var panel=edt(this::curve);
        var widget=(DataFunctionTerm1DEditor)panel.getEditor();
        var target=(DataFunctionTerm1D)panel.currentFunction;
        File previous=Core.getIOOptions().getCurrentDirectory();
        var error=new CountDownLatch(1);
        JLabel label=edt(()->item(widget.loadFilePanel,JLabel.class,""));
        SwingUtilities.invokeAndWait(()->{
            label.addPropertyChangeListener("text",e->{
                if (e.getNewValue().toString().contains("body")) error.countDown();
            });
            widget.loadFilePanel.load(valid,f->{ throw new java.io.IOException("decoder",new OutOfMemoryError()); });
        });
        waitFor(error);
        SwingUtilities.invokeAndWait(()->{
            assertFalse(target.hasData());
            assertEquals(previous,Core.getIOOptions().getCurrentDirectory());
            assertTrue(label.getText().contains("memory"));
            assertTrue(label.getAccessibleContext().getAccessibleName().contains("smaller"));
            assertTrue(item(widget,JButton.class,"Load Text File").isEnabled());
            widget.loadFilePanel.load(valid,TextImport::read1D);
        });
        waitFor(published);
        SwingUtilities.invokeAndWait(()->assertArrayEquals(new double[]{2,3,5,7},target.getOriginalData()));
    }

    @Test void badInputKeepsTheChoiceAndAllowsRetryWithAnotherFile() throws Exception {
        File invalid = Files.writeString(directory.resolve("invalid.txt"), "1 2 bad 4").toFile();
        File valid = Files.writeString(directory.resolve("fixed.txt"), "1 2 3 4").toFile();
        var panel = edt(this::curve);
        var widget = (DataFunctionTerm1DEditor)panel.getEditor();
        var target = (DataFunctionTerm1D)panel.currentFunction;
        var error = new CountDownLatch(1);
        File original = Core.getIOOptions().getCurrentDirectory();
        SwingUtilities.invokeAndWait(() -> {
            JLabel label = item(widget.loadFilePanel, JLabel.class, "");
            label.addPropertyChangeListener("text", event -> {
                if (event.getNewValue().toString().contains("Invalid sample 3")) error.countDown();
            });
            widget.loadFilePanel.load(invalid, TextImport::read1D);
        });
        waitFor(error);
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(item(widget, JButton.class, "Load Text File").isVisible());
            assertFalse(target.hasData());
            assertEquals(original, Core.getIOOptions().getCurrentDirectory());
            widget.loadFilePanel.load(valid, TextImport::read1D);
        });
        waitFor(published);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(8, target.getWidth());
            assertEquals(Constants.CROP_MODE, target.getMode());
            assertArrayEquals(new double[]{1,2,3,4}, target.getOriginalData());
            panel.setFunctionTerm(new DataFunctionTerm1D().getDefaultInstance());
            assertTrue(widget.loadFilePanel.isVisible());
            assertFalse(widget.plot.isVisible());
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void cancellationOrSelectionChangeDiscardsAnOldWorker(boolean replace) throws Exception {
        File file = Files.writeString(directory.resolve("first.txt"), "1 2 3 4").toFile();
        var panel = edt(this::curve);
        var widget = (DataFunctionTerm1DEditor)panel.getEditor();
        var original = (DataFunctionTerm1D)panel.currentFunction;
        var started = new CountDownLatch(1);
        var interrupted = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> widget.loadFilePanel.load(file, input -> {
            started.countDown();
            try {
                new CountDownLatch(1).await(5, TimeUnit.SECONDS);
            } catch (InterruptedException cancelled) {
                interrupted.countDown();
            }
            return new double[]{99}; // The result must be ignored even if a decoder finishes after cancel.
        }));
        waitFor(started);
        SwingUtilities.invokeAndWait(() -> {
            if (replace) panel.setFunctionTerm(new DataFunctionTerm1D().getDefaultInstance());
            else item(widget, JButton.class, "Cancel import").doClick(0);
        });
        waitFor(interrupted);
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(original.hasData());
            assertFalse(((DataFunctionTerm1D)panel.currentFunction).hasData());
            assertEquals(1, published.getCount());
            widget.loadFilePanel.load(file, TextImport::read1D);
        });
        waitFor(published);
        SwingUtilities.invokeAndWait(() -> {
            assertArrayEquals(new double[]{1, 2, 3, 4}, ((DataFunctionTerm1D)panel.currentFunction).getOriginalData());
            if (replace) assertFalse(original.hasData());
        });
    }

    private static <T> T component(Component root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        if (root instanceof Container panel) for (Component child : panel.getComponents()) {
            T found = component(child, type);
            if (found != null) return found;
        }
        return null;
    }

    private static void choose(Component view, Class<?> type) {
        var palette = component(view, DataGeneratorSelectorPanel.class).getList();
        for (int i = 0; i < palette.getModel().getSize(); i++) {
            if (((TextListItem)palette.getModel().getElementAt(i)).getValue() == type) {
                palette.setSelectedIndex(i);
                return;
            }
        }
        fail("Missing choice " + type);
    }

    @ParameterizedTest @CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void choosingDataHoldsResultsUntilLoadedOrRemoved(boolean image, boolean remove) throws Exception {
        var file = Files.writeString(directory.resolve("zero.txt"), image ? "2 2 0 0 0 0" : "0 0 0 0").toFile();
        var ready = new CountDownLatch(1);
        var loading = new AtomicBoolean();
        var bar = edt(() -> {
            var input = image ? FunctionFactory.createZeroFunction2D() : FunctionFactory.createZeroFunction1D();
            FunctionToolBar toolbar = image ? new ReImFunction2DToolBar(input) {
                @Override public void setContent(Component c, String tab) { content = c; }
                @Override protected void refreshLibrary() { if (loading.get()) ready.countDown(); }
            } : new ReImFunction1DToolBar(input) {
                @Override public void setContent(Component c, String tab) { content = c; }
                @Override protected void refreshLibrary() { if (loading.get()) ready.countDown(); }
            };
            toolbar.editPartA();
            choose(toolbar.content, image ? DataFunctionTerm2D.class : DataFunctionTerm1D.class);
            return toolbar;
        });
        try {
            SwingUtilities.invokeAndWait(() -> {
                assertNull(bar.getFunction().getFunction());
                assertFalse(bar.plotButton.isEnabled());
                assertFalse(bar.fftButton.isEnabled());
                assertTrue(item((Container)bar.content, JButton.class, "Load Text File").isVisible());
                assertNotNull(item((Container)bar.content, JLabel.class, "Real Part — Load samples for Data term 1 or remove it."));
                if (remove) {
                    var calculator = component(bar.content, DataGeneratorCalculator.class);
                    String key = image ? "BACK_SPACE" : "DELETE";
                    Object binding = calculator.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                            .get(KeyStroke.getKeyStroke(key));
                    var action = calculator.getActionMap().get(binding);
                    assertTrue(action.isEnabled());
                    action.actionPerformed(new ActionEvent(calculator, 0, key));
                } else {
                    loading.set(true);
                    if (image) component(bar.content, DataFunctionTerm2DEditor.class).loadFilePanel.load(file, TextImport::read2D);
                    else component(bar.content, DataFunctionTerm1DEditor.class).loadFilePanel.load(file, TextImport::read1D);
                }
            });
            if (!remove) waitFor(ready);
            var source = edt(() -> {
                assertTrue(bar.plotButton.isEnabled());
                assertTrue(bar.fftButton.isEnabled());
                var result = bar.getFunction().getFunction();
                assertNotNull(result);
                if (!remove) {
                    var data = result.getPartA().getTermsList().getFirst();
                    if (image) assertTrue(((DataFunctionTerm2D)data).hasData());
                    else assertTrue(((DataFunctionTerm1D)data).hasData());
                }
                return result;
            });
            var target = directory.resolve("resolved.ssproj").toFile();
            ProjectIO.output(target, source).save();
            var reopened = ProjectIO.open(target).getLast().getFunction();
            assertArrayEquals(new double[source.getReal().length], reopened.getReal());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (bar.content instanceof Deconstructable editor) editor.deconstruct();
                bar.deconstruct();
            });
        }
    }

    @Test void malformedRasterKeepsBothLoadChoicesAndTheEditedTerm() throws Exception {
        File invalid = Files.writeString(directory.resolve("short.txt"), "2 2 1 2 3").toFile();
        File valid = Files.writeString(directory.resolve("pixels.txt"), "2 2 1 2 3 4").toFile();
        var term = (DataFunctionTerm2D)new DataFunctionTerm2D().getDefaultInstance();
        var error = new CountDownLatch(1);
        var panel = edt(() -> {
            var p = new EditImageFunctionTermPanel(events, GUIEvent.Descriptor.MODIFIED);
            p.setIndices(8, 8, true);
            p.setFunctionTerm(term);
            p.setAmplitude(2);
            var widget = (DataFunctionTerm2DEditor)p.getEditor();
            JLabel label = item(widget.loadFilePanel, JLabel.class, "");
            label.addPropertyChangeListener("text", event -> {
                if (event.getNewValue().toString().contains("3 of 4")) error.countDown();
            });
            widget.loadFilePanel.load(invalid, TextImport::read2D);
            return p;
        });
        waitFor(error);
        SwingUtilities.invokeAndWait(() -> {
            var widget = (DataFunctionTerm2DEditor)panel.getEditor();
            assertTrue(item(widget, JButton.class, "Load Image").isVisible());
            assertTrue(item(widget, JButton.class, "Load Text File").isVisible());
            assertSame(term, panel.currentFunction);
            assertFalse(term.hasData());
            assertEquals(2, term.getAmplitude());
            widget.loadFilePanel.load(valid, TextImport::read2D);
            panel.setAmplitude(3);
        });
        waitFor(published);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(3, term.getAmplitude());
            assertArrayEquals(new double[]{1,2,3,4}, term.getOriginalData());
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void imageAndTextReadersUseTheSameEditorAndKeepParameters(boolean image) throws Exception {
        File file;
        if (image) {
            var pixels = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
            for (int k = 0; k < 6; k++) pixels.setRGB(k % 3, k / 3, ((k + 1) << 16) | 0x0066);
            file = directory.resolve("color.png").toFile();
            assertTrue(ImageIO.write(pixels, "PNG", file));
        } else file = Files.writeString(directory.resolve("two rows.txt"), "3 2\n1 2 3\n4 5 6").toFile();
        var term = (DataFunctionTerm2D)new DataFunctionTerm2D().getDefaultInstance();
        var panel = edt(() -> {
            var p = new EditImageFunctionTermPanel(events, GUIEvent.Descriptor.MODIFIED);
            p.setIndices(8, 8, true);
            p.setFunctionTerm(term);
            p.setDefaultWidthOn();
            p.setAmplitude(2);
            p.setWidth(4);
            p.setHeight(4);
            p.setCenterX(1);
            p.setCenterY(-1);
            p.setMode(Constants.SCALE_AND_PAD_MODE);
            var widget = (DataFunctionTerm2DEditor)p.getEditor();
            widget.loadFilePanel.load(file, image ? ImageImport::readSamples : TextImport::read2D);
            return p;
        });
        waitFor(published);
        var source = edt(() -> {
            assertTrue(onEdt.get());
            assertSame(term, panel.currentFunction);
            assertTrue(((DataFunctionTerm2DEditor)panel.getEditor()).display.isVisible());
            assertEquals(4, term.getXDimension());
            assertEquals(4, term.getYDimension());
            assertEquals(4, term.getWidth());
            assertEquals(4, term.getHeight());
            assertEquals(2, term.getAmplitude());
            assertEquals(1, term.getCenterX());
            assertEquals(-1, term.getCenterY());
            assertEquals(Constants.SCALE_AND_PAD_MODE, term.getMode());
            assertArrayEquals(new double[]{0,0,0,0, 1,2,3,0, 4,5,6,0, 0,0,0,0}, term.getOriginalData());
            panel.setAmplitude(3);
            var part = new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
            return new RealImagFunction2D(part, part, "two rows", 8, 8, true);
        });
        File project = directory.resolve("image.ssproj").toFile();
        ProjectIO.output(project, source).save();
        var reopened = (Function2D)ProjectIO.open(project).getFirst();
        assertArrayEquals(source.getReal(), reopened.getReal());
        var saved = (DataFunctionTerm2D)reopened.getPartA().getTermsList().getFirst();
        assertArrayEquals(term.getOriginalData(), saved.getOriginalData());
        assertEquals(3, saved.getAmplitude());
        assertEquals(Constants.SCALE_AND_PAD_MODE, saved.getMode());
    }
}
