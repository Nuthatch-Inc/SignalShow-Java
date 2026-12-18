package signals.gui.datagenerator;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineOpsRule.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import javax.accessibility.AccessibleRole;
import javax.swing.KeyStroke;
import javax.swing.JViewport;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JSpinner;
import javax.swing.AbstractButton;
import javax.swing.JRadioButton;
import javax.swing.JCheckBox;
import javax.swing.ListModel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import signals.core.*;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.HorizontalThumbnailList;
import signals.gui.VerticalThumbnailList;
import javax.swing.JList;
import signals.gui.TextListItem;
import signals.gui.ParameterEditor;
import signals.operation.SquaredMagnitudeOp;
import signals.operation.ComplementFilterOp;
import signals.operation.SquareRootOp;
import signals.operation.ComponentwiseSquareRootOp;
import signals.operation.ExponentOp;
import signals.operation.TimesOp;
import signals.operation.PlusOp;
import signals.operation.MinusOp;
import signals.operation.DivideOp;
import signals.operation.RealOp;
import signals.operation.ConjugateOp;
import signals.operation.ConvolveOp;
import signals.operation.CorrelateOp;
import signals.operation.ThresholdOp;
import signals.operation.ParametricOperation;
import signals.operation.TranslateOp1D;
import signals.operation.TranslateOp2D;
import signals.operation.DerivativeOp2D;
import signals.operation.FourierTransformOp;
import signals.operation.HologramEncoderOp;
import signals.operation.PhaseDetourHologramOp;
import signals.gui.plot.ImageDisplayPanel;
import java.awt.Dimension;
import java.awt.image.RenderedImage;
import java.awt.image.Raster;
import signals.functionterm.*;
import java.awt.image.renderable.ParameterBlock;

/** Actual Swing actions and model publication, with only the desktop library supplied. */
class OperationEditingWorkflowTest {
    private final Map<Field, Object> previousServices = new LinkedHashMap<>();
    private static VerticalThumbnailList library;

    @BeforeEach void setUp() throws Exception {
        service("functionCreationOptions", new FunctionCreationOptions());
        service("displayOptions", new DisplayOptions());
        service("colors", new Colors());
        service("borders", new Borders());
        service("dataGeneratorCollections", new DataGeneratorCollections());
    }

    private void service(String name, Object value) throws Exception {
        Field field = Core.class.getDeclaredField(name);
        field.setAccessible(true);
        previousServices.put(field, field.get(Core.get()));
        field.set(Core.get(), value);
    }

    @AfterEach void tearDown() throws Exception {
        for (Map.Entry<Field, Object> entry : previousServices.entrySet())
            entry.getKey().set(Core.get(), entry.getValue());
        library = null;
    }

    @ParameterizedTest @CsvSource({"false,640,480", "true,640,480", "false,960,620", "true,960,620"})
    void startAVisibleCalculationAndChooseInputsWithKeys(boolean image, int width, int height) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var a = source(image, 1);
            var b = source(image, 2);
            var c = source(image, 3);
            var d = source(image, 4);
            var e = source(image, 5);
            OperatorSystem system = image ? new OperatorSystem2D() : new OperatorSystem1D();
            prepareLibrary(a,b,c,d,e,system);
            var panel = editor(image, system);
            try {
                panel.setSize(width, height);
                arrange(panel);
                var start = button(panel, "Choose an input");
                var unary = button(panel, "Choose a unary operation");
                for (var choice : List.of(start, unary)) {
                    assertTrue(choice.getParent().isVisible());
                    assertTrue(choice.getVisibleRect().getWidth() >= choice.getPreferredSize().width, choice.getText());
                    assertTrue(choice.getVisibleRect().getHeight() >= choice.getPreferredSize().height, choice.getText());
                }
                start.doClick(0);
                assertFalse(start.getParent().isVisible());
                assertFalse(panel.unaryOperationPanel.editorHolder.isVisible());
                arrange(panel);
                var choices = panel.functionSelectorPanel.buttons;
                assertEquals(5, choices.size());
                var first = choices.getFirst();
                var last = choices.getLast();
                assertEquals(AccessibleRole.TOGGLE_BUTTON, first.getAccessibleContext().getAccessibleRole());
                assertTrue(first.getAccessibleContext().getAccessibleName().contains("source 1"));
                assertTrue(last.isSelected());
                activate(first, "ENTER");
                assertChannels(system.getFunction(),a.getReal(),a.getImaginary());
                assertTrue(first.isSelected());
                assertFalse(last.isSelected());
                var viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class,last);
                var focus = new FocusEvent(last, FocusEvent.FOCUS_GAINED);
                for (var listener : last.getFocusListeners()) listener.focusGained(focus);
                assertTrue(viewport.getViewRect().contains(last.getBounds()), "focused input must scroll into view");
                activate(last, "SPACE");
                activate(last, "released SPACE");
                assertChannels(system.getFunction(),e.getReal(),e.getImaginary());
                assertTrue(choices.get(1).getAccessibleContext().getAccessibleAction().doAccessibleAction(0));
                assertChannels(system.getFunction(),b.getReal(),b.getImaginary());
                assertEquals(1, choices.stream().filter(AbstractButton::isSelected).count());

                button(panel,"Clear").doClick(0);
                assertTrue(start.getParent().isVisible());
                unary.doClick(0);
                assertInstanceOf(FourierTransformOp.class, system.getOpList().getFirst());
                assertTrue(panel.unaryOperationPanel.isVisible());
                arrange(panel);
                var search = panel.unaryOperationPanel.selector.textField;
                assertTrue(search.getVisibleRect().width >= 80);
                search.setText("conjugate");
                var selected = assertInstanceOf(ConjugateOp.class, system.getOpList().getFirst());
                search.setText("no match");
                assertSame(selected,system.getOpList().getFirst());
                search.setText("");
                assertSame(selected,system.getOpList().getFirst());
                assertFalse(start.getParent().isVisible());
                assertTrue(panel.saveButton.isEnabled());
                button(panel,"Clear").doClick(0);
                assertFalse(panel.unaryOperationPanel.editorHolder.isVisible());
                assertTrue(start.getParent().isVisible());
            } finally { panel.deconstruct(); }
        });
    }

    private static void arrange(Container panel) {
        panel.doLayout();
        for (var child : panel.getComponents()) if (child instanceof Container sub) arrange(sub);
    }

    private static void activate(AbstractButton control, String key) {
        var command = control.getInputMap().get(KeyStroke.getKeyStroke(key));
        assertNotNull(command,key);
        var action = control.getActionMap().get(command);
        assertNotNull(action,key);
        action.actionPerformed(new ActionEvent(control,ActionEvent.ACTION_PERFORMED,command.toString()));
    }

    @ParameterizedTest @CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void complementOrderChangesReachTheLinkedResultAndReopenedPanel(boolean image, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int width = image ? 19 : 95, height = image ? 15 : 1;
            int size = width * height;
            int origin = (centered ? width / 2 : 0) + (height - 1 - (centered ? height / 2 : 0)) * width;
            double[] constant = new double[size];
            java.util.Arrays.fill(constant, 1);
            Function input = image ? FunctionFactory.createFunction2D(constant, new double[size], centered,
                    "constant", width, height) : FunctionFactory.createFunction1D(constant, new double[size], centered, "constant");
            OperatorSystem chain = image ? new OperatorSystem2D() : new OperatorSystem1D();
            Operation intensity = (Operation) new SquaredMagnitudeOp().getDefaultInstance();
            OperatorSystem downstream = chain(image, List.of(chain), List.of(intensity), intensity.getPriority(), FUNCTION);
            prepareLibrary(input, chain, downstream);
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                button(panel.calculator, "New Unary Operation").doClick();
                selectOperation(panel, ComplementFilterOp.class);
                JSpinner spinner = find(panel.operationPanel.getEditor(), JSpinner.class);
                for (int order : new int[]{1, 2, 5}) {
                    if (order == 2) spinner.setValue(spinner.getNextValue());
                    if (order == 5) {
                        var field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
                        field.getAccessibleContext().getAccessibleEditableText().setTextContents("5");
                    }
                    // Unit DC gain and order+1 at all missing frequencies.
                    double[][] expected = new double[2][size];
                    java.util.Arrays.fill(expected[0], -order / Math.sqrt(size));
                    expected[0][origin] += (order + 1) * Math.sqrt(size);
                    assertWithIntensity(chain, downstream, expected);
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try {
                find(reopened.calculator, HorizontalThumbnailList.class).setSelected(1);
                JSpinner spinner = find(reopened.operationPanel.getEditor(), JSpinner.class);
                assertEquals(5, spinner.getValue());
            } finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void searchAndSwitchBetweenPrincipalRootChannelRootsAndHalfPower(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] real = new double[512], imaginary = new double[512];
            java.util.Arrays.fill(real, 3);
            java.util.Arrays.fill(imaginary, 4);
            Function input = image ? FunctionFactory.createFunction2D(real, imaginary, true, "z", 32, 16)
                                   : FunctionFactory.createFunction1D(real, imaginary, true, "z");
            OperatorSystem chain = image ? new OperatorSystem2D() : new OperatorSystem1D();
            prepareLibrary(input, chain);
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                button(panel.calculator, "New Unary Operation").doClick();
                DataGeneratorSelectorPanel selector = panel.operationPanel.selector;
                selector.textField.setText("sqrt");
                assertEquals(SquareRootOp.class, chain.getOpList().getFirst().getClass());
                assertEquals(2, chain.getFunction().getReal()[0]);
                assertEquals(1, chain.getFunction().getImaginary()[0]);
                selector.textField.setText("componentwise");
                assertEquals(ComponentwiseSquareRootOp.class, chain.getOpList().getFirst().getClass());
                assertEquals(Math.sqrt(3), chain.getFunction().getReal()[0]);
                assertEquals(2, chain.getFunction().getImaginary()[0]);
                assertTrue(chain.getFunction().getCompactDescriptor().contains("Componentwise"));
                selector.textField.setText("power");
                assertEquals(ExponentOp.class, chain.getOpList().getFirst().getClass());
                List<ParameterEditor> fields = new ArrayList<>();
                collect(panel.operationPanel.getEditor(), ParameterEditor.class, fields);
                assertEquals(2, fields.size());
                assertEquals("Real (a)", fields.get(0).getAccessibleContext().getAccessibleName());
                assertEquals("Imaginary (b)", fields.get(1).getAccessibleContext().getAccessibleName());
                editParameter(fields.get(0), "0.5", true);
                assertEquals(2, chain.getFunction().getReal()[0]);
                assertEquals(1, chain.getFunction().getImaginary()[0]);
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try {
                assertEquals(.5, ((ExponentOp) chain.getOpList().getFirst()).getValue(0));
                assertEquals(2, reopened.getFunction().getReal()[0]);
                assertEquals(1, reopened.getFunction().getImaginary()[0]);
            } finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void sizeMismatchExplainsHowToRecoverAndUpdatesThePreview(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a = source(image,1);
            Function b = image ? FunctionFactory.createFunction2D(new double[15],new double[15],false,"smaller",5,3)
                    : FunctionFactory.createFunction1D(new double[15],new double[15],false,"smaller");
            var op = new PlusOp(null);
            var sys = chain(image,List.of(a,b),List.of(op),FUNCTION,op.getPriority(),FUNCTION);
            prepareLibrary(a,b,sys);
            var panel = editor(image,sys);
            try {
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(2);
                assertFalse(panel.saveButton.isEnabled());
                List<javax.swing.JLabel> labels = new ArrayList<>();
                collect(panel, javax.swing.JLabel.class, labels);
                var help = labels.stream().filter(l -> l.isVisible() && l.getText() != null
                        && l.getText().contains("Align coordinates")).findFirst().orElseThrow();
                assertTrue(help.getText().contains(image ? "5 × 3" : "15"));
                assertTrue(help.getText().contains(image ? "32 × 16" : "512"));
                var align = option(panel,JCheckBox.class,"Align coordinates");
                align.doClick(0);
                assertTrue(panel.saveButton.isEnabled());
                assertFalse(help.isVisible());
                assertChannels(sys.getFunction(),a.getReal(),a.getImaginary());
                align.doClick(0);
                assertTrue(help.isVisible());
                assertFalse(panel.saveButton.isEnabled());
                button(panel,"Clear").doClick(0);
                assertFalse(help.isVisible());
            } finally {panel.deconstruct();}
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void previewAndLibraryUseOneEvaluationPerEdit(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a = source(image,1), b=source(image,2);
            var op = new PlusOp(null);
            var sys = chain(image,List.of(a,b),List.of(op),FUNCTION,op.getPriority(),FUNCTION);
            prepareLibrary(a,b,sys);
            var panel = editor(image,sys);
            try {
                assertSame(sys.getFunction(),panel.getFunction());
                assertSame(panel.getFunction(),panel.getFunction());
                var first = sys.getFunction();
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(2);
                option(panel,JCheckBox.class,"Align coordinates").doClick(0);
                assertNotSame(first,panel.getFunction());
                assertSame(sys.getFunction(),panel.getFunction());
            } finally {panel.deconstruct();}
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false,true})
    void copiedResultsAreIndependentEvenForASingleInput(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function source = source(image,1);
            OperatorSystem sys = chain(image, List.of(source),List.of(), FUNCTION);
            prepareLibrary(source,sys);
            var panel = editor(image,sys);
            try {
                assertSame(source,sys.getFunction());
                button(panel,"Copy Result to Library").doClick(0);
                assertEquals(3,library.getListSize());
                var data = assertInstanceOf(Function.class, library.getItemAt(2));
                assertNotSame(source,data);
                assertChannels(data,source.getReal(),source.getImaginary());
                double initial = source.getReal()[0];
                if (image) {
                    var f = (Function2D)data;
                    var term = (DataFunctionTerm2D)f.getPartA().getTermsList().getFirst();
                    term.getOriginalData()[0] = 112;
                    f.setPartA(f.getPartA());
                } else {
                    var f = (Function1D)data;
                    var term = (DataFunctionTerm1D)f.getPartA().getTermsList().getFirst();
                    term.getOriginalData()[0] = 112;
                    f.setPartA(f.getPartA());
                }
                assertEquals(112,data.getReal()[0]);
                assertEquals(initial,source.getReal()[0]);
                assertEquals(initial,sys.getFunction().getReal()[0]);
            } finally {panel.deconstruct();}
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void clearingAndRebuildingKeepsTheLibraryChainAndDownstreamResult(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a = source(image, 1), b = source(image, 2);
            Operation multiply = (Operation) new TimesOp().getDefaultInstance();
            OperatorSystem chain = chain(image, List.of(a, b), List.of(multiply),
                    FUNCTION, multiply.getPriority(), FUNCTION);
            Operation intensity = (Operation) new SquaredMagnitudeOp().getDefaultInstance();
            OperatorSystem downstream = chain(image, List.of(chain), List.of(intensity),
                    intensity.getPriority(), FUNCTION);
            prepareLibrary(a, b, chain, downstream);
            assertNotNull(downstream.getFunction()); // populate both caches before editing
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                button(panel, "Clear").doClick();
                assertNull(chain.getFunction(), "Clear must publish to the library's existing chain");
                assertNull(downstream.getFunction(), "A cleared input must invalidate linked results");
                assertFalse(panel.saveButton.isEnabled());

                button(panel.calculator, "New Term").doClick();
                pick(panel, b);
                assertChannels(chain.getFunction(), b.getReal(), b.getImaginary());
                assertSame(chain, panel.system, "Clear must retain the edited system's identity");
                button(panel.calculator, "New Binary Operation").doClick();
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(3);
                pick(panel, a);
                double[] real = new double[a.getReal().length], imag = new double[real.length];
                double[] power = new double[real.length];
                for (int i = 0; i < real.length; i++) {
                    real[i] = a.getReal()[i] + b.getReal()[i];
                    imag[i] = a.getImaginary()[i] + b.getImaginary()[i];
                    power[i] = real[i] * real[i] + imag[i] * imag[i];
                }
                assertChannels(chain.getFunction(), real, imag);
                assertChannels(panel.getFunction(), real, imag);
                assertChannels(downstream.getFunction(), power, new double[power.length]);
                assertTrue(panel.saveButton.isEnabled());
                assertSame(chain, library.getItemAt(2));
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try {
                assertEquals(List.of(b, a), reopened.calculator.getFunctionList());
                assertArrayEquals(new int[] {FUNCTION, BINARY_OP_TIER_1, FUNCTION},
                        reopened.calculator.getCodeList());
                assertChannels(reopened.getFunction(), chain.getFunction().getReal(), chain.getFunction().getImaginary());
            } finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void groupingAnInnerProductKeepsTheSurroundingArithmetic(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a = source(image, 1), b = source(image, 2), c = source(image, 3), d = source(image, 4);
            Operation plus = (Operation) new PlusOp().getDefaultInstance();
            Operation times = (Operation) new TimesOp().getDefaultInstance();
            OperatorSystem chain = chain(image, List.of(a, b, c, d), List.of(plus, times, times),
                    FUNCTION, plus.getPriority(), FUNCTION, times.getPriority(), FUNCTION, times.getPriority(), FUNCTION);
            prepareLibrary(a, b, c, d, chain);
            double[] real = new double[512], imag = new double[512];
            for (int i = 0; i < real.length; i++) {
                double bcReal = b.getReal()[i] * c.getReal()[i] - b.getImaginary()[i] * c.getImaginary()[i];
                double bcImag = b.getReal()[i] * c.getImaginary()[i] + b.getImaginary()[i] * c.getReal()[i];
                real[i] = a.getReal()[i] + bcReal * d.getReal()[i] - bcImag * d.getImaginary()[i];
                imag[i] = a.getImaginary()[i] + bcReal * d.getImaginary()[i] + bcImag * d.getReal()[i];
            }
            assertChannels(chain.getFunction(), real, imag); // A + B*C*D
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                HorizontalThumbnailList list = find(panel.calculator, HorizontalThumbnailList.class);
                list.setSelected(2); // insert '(' after Plus
                button(panel.calculator, "Open Parenthesis").doClick();
                list.setSelected(6); // insert ')' after C
                button(panel.calculator, "Closed Parenthesis").doClick();
                assertArrayEquals(new int[] {FUNCTION, BINARY_OP_TIER_1, LEFT_PAREN,
                        FUNCTION, BINARY_OP_TIER_2, FUNCTION, RIGHT_PAREN, BINARY_OP_TIER_2, FUNCTION},
                        panel.calculator.getCodeList());
                assertChannels(chain.getFunction(), real, imag); // A + (B*C)*D is the same value
                assertChannels(panel.getFunction(), real, imag);
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try { assertChannels(reopened.getFunction(), real, imag); }
            finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void alignAnOddImageKernelAndReopenTheCircularSum(boolean correlate, @TempDir Path folder)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] r = new double[63], i = new double[63];
            r[16] = 2; i[16] = 3; // (3, 2) in the centered 9 by 7 image
            Function a = FunctionFactory.createFunction2D(r.clone(), i.clone(), true, "A", 9, 7);
            double[] u = new double[35], v = new double[35];
            u[23] = 1; v[23] = -2; // (2, 1) on the corner-origin 7 by 5 grid
            u[6] = 500; // (6, 4) lies outside A and must be cropped before wrapping
            Function b = FunctionFactory.createFunction2D(u.clone(), v.clone(), false, "B", 7, 5);
            var system = new OperatorSystem2D();
            prepareLibrary(a, b, system);
            var panel = editor(true, system);
            String name = correlate ? "Aligned{Correlate [circular, unnormalized](A, reference=B)}"
                                    : "Aligned{Convolve [circular, unnormalized](A, B)}";
            double[] er = new double[63], ei = new double[63];
            if (correlate) { er[23] = -4; ei[23] = 7; }
            else { er[0] = 8; ei[0] = -1; }
            var file = folder.resolve("sum.ssproj").toFile();
            try {
                button(panel.calculator, "New Binary Operation").doClick(0);
                var list = find(panel.calculator, HorizontalThumbnailList.class);
                list.setSelected(1); pick(panel, a);
                list.setSelected(3); pick(panel, b);
                list.setSelected(2);
                selectOperation(panel, correlate ? CorrelateOp.class : ConvolveOp.class);
                assertFalse(panel.saveButton.isEnabled());
                option(panel, JCheckBox.class, "Align coordinates").doClick(0);
                assertTrue(panel.saveButton.isEnabled());
                assertChannels(panel.getFunction(), er, ei);
                assertEquals(name, panel.getFunction().getLongDescriptor());
                assertChannels(a, r, i);
                assertChannels(b, u, v);
                assertDoesNotThrow(() -> ProjectIO.output(file, system).save());
            } finally { panel.deconstruct(); }
            var opened = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            var inputs = opened.getInputList();
            prepareLibrary(inputs.getFirst(), inputs.getLast(), opened);
            var edit = editor(true, opened);
            try {
                find(edit.calculator, HorizontalThumbnailList.class).setSelected(2);
                assertTrue(option(edit, JCheckBox.class, "Align coordinates").isSelected());
                assertChannels(edit.getFunction(), er, ei);
                assertEquals(name, edit.getFunction().getCompactDescriptor());
                assertChannels(inputs.getFirst().getFunction(), r, i);
                assertChannels(inputs.getLast().getFunction(), u, v);
            } finally { edit.deconstruct(); }
        });
    }

    @ParameterizedTest @CsvSource({"false,+", "true,+", "false,-", "true,-", "false,*", "true,*", "false,/", "true,/"})
    void selectingBinaryOperationsAndReplacingInputsPublishesTheChosenResult(boolean image, char operator) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a = source(image, 1), b = source(image, 2), c = source(image, 3);
            OperatorSystem chain = image ? new OperatorSystem2D() : new OperatorSystem1D();
            prepareLibrary(a, b, c, chain);
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                button(panel.calculator, "New Binary Operation").doClick(); // insert the default operands
                HorizontalThumbnailList list = find(panel.calculator, HorizontalThumbnailList.class);
                list.setSelected(1); pick(panel, a);
                list.setSelected(3); pick(panel, b);
                list.setSelected(2);
                selectOperation(panel, switch (operator) {
                    case '+' -> PlusOp.class; case '-' -> MinusOp.class;
                    case '*' -> TimesOp.class; case '/' -> DivideOp.class;
                    default -> throw new AssertionError(operator);
                });
                assertBinary(chain.getFunction(), a, b, operator);
                list.setSelected(3); pick(panel, c);
                assertBinary(chain.getFunction(), a, c, operator);
                assertBinary(panel.getFunction(), a, c, operator);
                assertTrue(panel.saveButton.isEnabled());
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try { assertBinary(reopened.getFunction(), a, c, operator); }
            finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @CsvSource({"false,real", "true,real", "false,conjugate", "true,conjugate", "false,intensity", "true,intensity"})
    void nestedThresholdSelectionAndTypingUpdateSavedAndLinkedResults(boolean image, String outer) throws Exception {
        thresholdEditingWorkflow(image, outer, false);
    }

    @ParameterizedTest @CsvSource({"false,real", "true,real", "false,conjugate", "true,conjugate", "false,intensity", "true,intensity"})
    void accessibleThresholdEditsUpdateSavedAndLinkedResults(boolean image, String outer) throws Exception {
        thresholdEditingWorkflow(image, outer, true);
    }

    private void thresholdEditingWorkflow(boolean image, String outer, boolean accessible) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function source = source(image, 1);
            double[] originalReal = source.getReal().clone(), originalImag = source.getImaginary().clone();
            OperatorSystem chain = image ? new OperatorSystem2D() : new OperatorSystem1D();
            Operation intensity = (Operation) new SquaredMagnitudeOp().getDefaultInstance();
            OperatorSystem downstream = chain(image, List.of(chain), List.of(intensity), intensity.getPriority(), FUNCTION);
            prepareLibrary(source, chain, downstream);
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                button(panel.calculator, "New Unary Operation").doClick();
                selectOperation(panel, switch (outer) {
                    case "real" -> RealOp.class; case "conjugate" -> ConjugateOp.class;
                    case "intensity" -> SquaredMagnitudeOp.class; default -> throw new AssertionError(outer);
                });
                HorizontalThumbnailList list = find(panel.calculator, HorizontalThumbnailList.class);
                list.setSelected(2); // after the outer opening parenthesis
                button(panel.calculator, "New Unary Operation").doClick();
                selectOperation(panel, ThresholdOp.class);
                list.setSelected(3); button(panel.calculator, "Open Parenthesis").doClick();
                list.setSelected(5); button(panel.calculator, "Closed Parenthesis").doClick();
                list.setSelected(3); // Threshold inside the outer operation
                List<ParameterEditor> fields = new ArrayList<>();
                collect(panel.operationPanel.getEditor(), ParameterEditor.class, fields);
                assertEquals(3, fields.size());
                editParameter(fields.get(0), "3", accessible);
                editParameter(fields.get(1), "-1", accessible);
                editParameter(fields.get(2), "0.75", accessible);
                assertThresholdChain(chain, downstream, source, outer, 0.75);
                // Keep the populated downstream cache while changing an ordinary parameter.
                editParameter(fields.get(2), "1.25", accessible);
                assertThresholdChain(chain, downstream, source, outer, 1.25);
                ThresholdOp edited = assertInstanceOf(ThresholdOp.class, chain.getOpList().get(1));
                assertEquals(3, edited.getValue(0)); assertEquals(-1, edited.getValue(1)); assertEquals(1.25, edited.getValue(2));
                assertArrayEquals(originalReal, source.getReal()); assertArrayEquals(originalImag, source.getImaginary());
                if (accessible) for (int i = 0; i < fields.size(); i++) {
                    ParameterEditor field = fields.get(i);
                    javax.swing.JTextField text = ((javax.swing.JSpinner.DefaultEditor) field.getEditor()).getTextField();
                    assertEquals(edited.getParamName(i), field.getAccessibleContext().getAccessibleName());
                    assertEquals(edited.getParamName(i), text.getAccessibleContext().getAccessibleName());
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try {
                assertThresholdChain(chain, downstream, source, outer, 1.25);
                assertChannels(reopened.getFunction(), chain.getFunction().getReal(), chain.getFunction().getImaginary());
                assertArrayEquals(new int[] {UNARY_OP_TIER_2, LEFT_PAREN, UNARY_OP_TIER_2, LEFT_PAREN,
                        FUNCTION, RIGHT_PAREN, RIGHT_PAREN}, reopened.calculator.getCodeList());
            } finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @CsvSource({"false,real", "true,real", "false,conjugate", "true,conjugate", "false,intensity", "true,intensity"})
    void prependingAUnaryOperationToAnExistingChainNestsItAroundTheNextOperand(boolean image, String outer) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function source = source(image, 1);
            ThresholdOp threshold = (ThresholdOp) new ThresholdOp().getDefaultInstance();
            threshold.setValue(0, 3); threshold.setValue(1, -1); threshold.setValue(2, 0.75);
            OperatorSystem chain = chain(image, List.of(source), List.of(threshold),
                    threshold.getPriority(), LEFT_PAREN, FUNCTION, RIGHT_PAREN);
            Operation intensity = (Operation) new SquaredMagnitudeOp().getDefaultInstance();
            OperatorSystem downstream = chain(image, List.of(chain), List.of(intensity), intensity.getPriority(), FUNCTION);
            prepareLibrary(source, chain, downstream);
            assertNotNull(downstream.getFunction());
            CreateOperationSystemPanel panel = editor(image, chain);
            try {
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(0);
                button(panel.calculator, "New Unary Operation").doClick();
                selectOperation(panel, switch (outer) {
                    case "real" -> RealOp.class; case "conjugate" -> ConjugateOp.class;
                    case "intensity" -> SquaredMagnitudeOp.class; default -> throw new AssertionError(outer);
                });
                assertArrayEquals(new int[] {UNARY_OP_TIER_2, UNARY_OP_TIER_2, LEFT_PAREN,
                        FUNCTION, RIGHT_PAREN}, panel.calculator.getCodeList());
                assertThresholdChain(chain, downstream, source, outer, 0.75);
                assertTrue(panel.saveButton.isEnabled());
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(image, chain);
            try { assertThresholdChain(chain, downstream, source, outer, 0.75); }
            finally { reopened.deconstruct(); }
        });
    }

    // Swing's formatted text actions read the focused text component.
    // Deliver its normal focus events without creating a native window.
    private static void textFocus(javax.swing.JFormattedTextField field, boolean gained) {
        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, gained ? FocusEvent.FOCUS_GAINED : FocusEvent.FOCUS_LOST));
    }

    private static void sendShiftKey(javax.swing.JFormattedTextField text, String key) {
        var binding = text.getInputMap().get(KeyStroke.getKeyStroke(key));
        var action = text.getActionMap().get(binding);
        assertNotNull(action, key);
        assertTrue(action.isEnabled(), key);
        action.actionPerformed(new ActionEvent(text, ActionEvent.ACTION_PERFORMED, key));
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void translateStepsByWholeSamplesAndReopensTheExactWrappedShift(boolean image,
            @TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var file = folder.resolve("shift.ssproj").toFile();
            var input = new double[image ? 12 : 4];
            for (int j = 0; j < input.length; j++) input[j] = j + 1;
            Function source = image
                    ? FunctionFactory.createFunction2D(input, input.clone(), true, "grid", 4, 3)
                    : FunctionFactory.createFunction1D(input, input.clone(), true, "ramp");
            OperatorSystem shifts = image ? new OperatorSystem2D() : new OperatorSystem1D();
            Operation power = (Operation)new SquaredMagnitudeOp().getDefaultInstance();
            var linked = chain(image, List.of(shifts), List.of(power), power.getPriority(), FUNCTION);
            prepareLibrary(source, shifts, linked);
            var panel = editor(image, shifts);
            double[] wrapped = image ? new double[]{8,5,6,7, 12,9,10,11, 4,1,2,3} : new double[]{4,1,2,3};
            String shift = image ? "1 sample right, 1 sample up" : "1 sample right";
            String label = image ? "grid" : "ramp";
            String wrappedLabel = "Translate [" + shift + ", wrap around](" + label + ")";
            try {
                button(panel.calculator, "New Unary Operation").doClick(0);
                selectOperation(panel, image ? TranslateOp2D.class : TranslateOp1D.class);
                var wrap = option(panel, JCheckBox.class, "wrap around");
                assertFalse(wrap.isSelected());
                var fields = new ArrayList<ParameterEditor>();
                collect(panel.operationPanel.getEditor(), ParameterEditor.class, fields);
                assertEquals(image ? 2 : 1, fields.size());
                for (int axis = 0; axis < fields.size(); axis++) {
                    var spinner = fields.get(axis);
                    var text = ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
                    spinner.getActionMap().get("increment").actionPerformed(new ActionEvent(spinner, 0, "increment"));
                    assertEquals("1", text.getText());
                    assertEquals(axis == 0 ? "X (+ right)" : "Y (+ up)", text.getAccessibleContext().getAccessibleName());
                    for (String action : List.of("ENTER", "ESCAPE", "blur")) {
                        textFocus(text, true);
                        try {
                            text.selectAll();
                            for (String key : List.of("-", "1", ".", "9")) text.replaceSelection(key);
                            assertFalse(text.isEditValid());
                            assertThrows(ParseException.class, spinner::commitEdit);
                            if (!action.equals("blur")) {
                                sendShiftKey(text, action);
                                assertEquals("1", text.getText());
                            }
                        } finally { textFocus(text, false); }
                        assertTrue(text.isEditValid());
                        assertEquals("1", text.getText());
                        assertEquals(1, ((ParametricOperation)shifts.getOpList().getFirst()).getValue(axis));
                    }
                }
                double[] filled = image ? new double[]{0,5,6,7, 0,9,10,11, 0,0,0,0} : new double[]{0,1,2,3};
                assertWithIntensity(shifts, linked, new double[][]{filled, filled});
                assertEquals("Translate [" + shift + ", zero fill](" + label + ")",
                        panel.getFunction().getLongDescriptor());
                wrap.doClick(0);
                assertWithIntensity(shifts, linked, new double[][]{wrapped, wrapped});
                assertEquals(wrappedLabel, panel.getFunction().getCompactDescriptor());
                assertTrue(linked.getFunction().getLongDescriptor().contains(wrappedLabel));
                assertDoesNotThrow(() -> ProjectIO.output(file, linked).save());
            } finally { panel.deconstruct(); }

            var reopened = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            var operation = (OperatorSystem)reopened.getInputList().getFirst();
            prepareLibrary(operation.getInputList().getFirst(), operation, reopened);
            var edit = editor(image, operation);
            try {
                find(edit.calculator, HorizontalThumbnailList.class).setSelected(1);
                assertWithIntensity(operation, reopened, new double[][]{wrapped, wrapped});
                assertEquals(wrappedLabel, edit.getFunction().getLongDescriptor());
                var wrap = option(edit, JCheckBox.class, "wrap around");
                assertTrue(wrap.isSelected());
                wrap.doClick(0);
                var fields = new ArrayList<ParameterEditor>();
                collect(edit.operationPanel.getEditor(), ParameterEditor.class, fields);
                for (var spinner : fields) {
                    assertEquals(1, spinner.getValue());
                    spinner.getActionMap().get("decrement").actionPerformed(new ActionEvent(spinner, 0, "decrement"));
                    assertEquals(0, spinner.getValue());
                    var text = ((JSpinner.NumberEditor)spinner.getEditor()).getTextField();
                    textFocus(text, true);
                    try {
                        spinner.setText("-1.0");
                        sendShiftKey(text, "ENTER");
                        assertEquals(-1, spinner.getValue());
                    } finally { textFocus(text, false); }
                }
                double[] reverse = image ? new double[]{0,0,0,0, 2,3,4,0, 6,7,8,0} : new double[]{2,3,4,0};
                assertWithIntensity(operation, reopened, new double[][]{reverse, reverse});
                String opposite = image ? "1 sample left, 1 sample down" : "1 sample left";
                assertEquals("Translate [" + opposite + ", zero fill](" + label + ")",
                        edit.getFunction().getLongDescriptor());
            } finally { edit.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void anExistingShiftLargerThanTheUsualRangeCanStillBeEdited(boolean image, @TempDir Path folder)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var op = (Operation)(image ? new TranslateOp2D() : new TranslateOp1D()).getDefaultInstance();
            var params = (ParametricOperation)op;
            params.setValue(0, 165432);
            if (image) params.setValue(1, -204800);
            var system = chain(image, List.of(source(image, 1)), List.of(op), op.getPriority(), FUNCTION);
            var file = folder.resolve("large.ssproj").toFile();
            assertDoesNotThrow(() -> ProjectIO.output(file, system).save());
            var opened = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            var restored = opened.getOpList().getFirst();
            var fields = new ArrayList<ParameterEditor>();
            collect(restored.getOptionsInterface(), ParameterEditor.class, fields);
            assertEquals(165432, fields.getFirst().getValue());
            if (image) assertEquals(-204800, fields.getLast().getValue());
            for (int i = 0; i < fields.size(); i++) {
                fields.get(i).setText("2");
                assertDoesNotThrow(fields.get(i)::commitEdit);
                assertEquals(2, ((ParametricOperation)restored).getValue(i));
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void gaussianTranslationControlsUpdateWrappingAndLinkedIntensity(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function2D source = gaussianSource(centered);
            TranslateOp2D op = (TranslateOp2D) new TranslateOp2D().getDefaultInstance();
            OperatorSystem chain = chain(true, List.of(source), List.of(op), op.getPriority(), FUNCTION);
            OperatorSystem power = intensityOf(chain);
            prepareLibrary(source, chain, power);
            double[][] expectedSource = gaussianSamples();
            assertChannels(source, expectedSource[0], expectedSource[1]);
            CreateOperationSystemPanel panel = editor(true, chain);
            try {
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(1);
                List<ParameterEditor> fields = new ArrayList<>();
                collect(panel.operationPanel.getEditor(), ParameterEditor.class, fields);
                assertEquals(2, fields.size());
                fields.get(0).setText("3"); fields.get(1).setText("-2");
                JCheckBox wrap = option(panel, JCheckBox.class, "wrap around");
                for (boolean wrapping : new boolean[]{false, true, false}) {
                    if (wrap.isSelected() != wrapping) wrap.doClick();
                    assertEquals(wrapping, op.isWrapAround());
                    double[][] expected = new double[2][32*16];
                    for (int row=0;row<16;row++) for (int col=0;col<32;col++) {
                        int sx=col-3, sy=row-2;
                        if (wrapping || sx>=0 && sx<32 && sy>=0 && sy<16) {
                            int index=Math.floorMod(sy,16)*32+Math.floorMod(sx,32);
                            for(int channel=0;channel<2;channel++) expected[channel][row*32+col]=expectedSource[channel][index];
                        }
                    }
                    assertWithIntensity(chain,power,expected);
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(true, chain);
            try {
                find(reopened.calculator, HorizontalThumbnailList.class).setSelected(1);
                assertFalse(option(reopened,JCheckBox.class,"wrap around").isSelected());
                assertEquals(3,op.getValue(0)); assertEquals(-2,op.getValue(1));
                assertChannels(reopened.getFunction(),chain.getFunction().getReal(),chain.getFunction().getImaginary());
            } finally { reopened.deconstruct(); }
            assertChannels(source,expectedSource[0],expectedSource[1]);
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void gaussianDerivativeDirectionControlsUpdateLinkedIntensity(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function2D source=gaussianSource(centered);
            DerivativeOp2D op=(DerivativeOp2D)new DerivativeOp2D().getDefaultInstance();
            OperatorSystem chain=chain(true,List.of(source),List.of(op),op.getPriority(),FUNCTION);
            OperatorSystem power=intensityOf(chain);
            prepareLibrary(source,chain,power);
            double[][] input=gaussianSamples(),last=null;
            CreateOperationSystemPanel panel=editor(true,chain);
            try {
                find(panel.calculator,HorizontalThumbnailList.class).setSelected(1);
                for(boolean xDirection:new boolean[]{false,true,false}) {
                    option(panel,JRadioButton.class,xDirection?"X-Direction":"Y-Direction").doClick();
                    assertEquals(xDirection,op.isXDirection());
                    double[][] expected=new double[2][32*16];
                    for(int row=0;row<16;row++) for(int col=0;col<32;col++) {
                        if(xDirection?col>0:row<15) {
                            int index=row*32+col,previous=xDirection?index-1:index+32;
                            for(int c=0;c<2;c++)expected[c][index]=input[c][index]-input[c][previous];
                        }
                    }
                    assertWithIntensity(chain,power,expected); last=expected;
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened=editor(true,chain);
            try {
                find(reopened.calculator,HorizontalThumbnailList.class).setSelected(1);
                assertTrue(option(reopened,JRadioButton.class,"Y-Direction").isSelected());
                assertWithIntensity(chain,power,last);
            } finally { reopened.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void gaussianFftOptionControlsUpdateDirectionNormalizationAndLinkedIntensity(boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function2D source=gaussianSource(centered);
            FourierTransformOp op=(FourierTransformOp)new FourierTransformOp().getDefaultInstance();
            OperatorSystem chain=chain(true,List.of(source),List.of(op),op.getPriority(),FUNCTION);
            OperatorSystem power=intensityOf(chain);
            prepareLibrary(source,chain,power);
            double[][] input=gaussianSamples();
            CreateOperationSystemPanel panel=editor(true,chain);
            try {
                find(panel.calculator,HorizontalThumbnailList.class).setSelected(1);
                for(boolean inverse:new boolean[]{false,true}) {
                    JCheckBox checkbox=option(panel,JCheckBox.class,"inverse");
                    if(checkbox.isSelected()!=inverse)checkbox.doClick();
                    assertEquals(inverse,op.isInverse());
                    double[][] unscaled=directGaussianDft(input,centered,inverse);
                    String[] labels={"No Normalization","Divide by N","Divide by \u221aN"};
                    double[] divisors={1,512,Math.sqrt(512)};
                    for(int n=0;n<labels.length;n++) {
                        option(panel,JRadioButton.class,labels[n]).doClick();
                        double[][] expected={unscaled[0].clone(),unscaled[1].clone()};
                        for(double[] channel:expected) for(int i=0;i<channel.length;i++)channel[i]/=divisors[n];
                        assertWithIntensity(chain,power,expected);
                    }
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened=editor(true,chain);
            try {
                find(reopened.calculator,HorizontalThumbnailList.class).setSelected(1);
                assertTrue(option(reopened,JCheckBox.class,"inverse").isSelected());
                assertTrue(option(reopened,JRadioButton.class,"Divide by \u221aN").isSelected());
                assertChannels(reopened.getFunction(),chain.getFunction().getReal(),chain.getFunction().getImaginary());
            } finally { reopened.deconstruct(); }
            assertChannels(source,input[0],input[1]);
        });
    }

    @ParameterizedTest @CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void hologramOptionEditsUpdatePreviewPublicationAndCachedIntensity(boolean phaseDetour, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function2D source = gaussianSource(centered);
            double[][] original = {source.getReal().clone(), source.getImaginary().clone()};
            UnaryOperation op = hologram(phaseDetour, false, false, false);
            OperatorSystem chain = chain(true, List.of(source), List.of(op), op.getPriority(), FUNCTION);
            OperatorSystem intensity = intensityOf(chain);
            prepareLibrary(source, chain, intensity);
            double[] previous = chain.getFunction().getReal().clone();
            intensity.getFunction().getReal();
            // Each row is diffusion, wide apertures, random phase. Revisit ordinary settings.
            boolean[][] settings = phaseDetour
                ? new boolean[][]{{false,false,true},{true,false,true},{true,true,true},{true,true,false},{false,false,false},{true,true,true}}
                : new boolean[][]{{false,true,false},{true,true,false},{true,false,false},{false,false,false},{true,true,false}};
            CreateOperationSystemPanel panel = editor(true, chain);
            Function2D expected = null;
            try {
                find(panel.calculator, HorizontalThumbnailList.class).setSelected(1);
                for (boolean[] state : settings) {
                    setOption(panel, "Error Diffusion", state[0]);
                    setOption(panel, "3-Pixel-Wide Apertures", state[1]);
                    if (phaseDetour) setOption(panel, "Random Phase", state[2]);
                    // Fresh operation supplies the intended option configuration, independent
                    // of editor state/caches. MathHologramTest separately checks its mathematics.
                    expected = (Function2D) hologram(phaseDetour, state[0], state[1], state[2]).create(source);
                    assertFalse(java.util.Arrays.equals(previous, expected.getReal()), "Fixture must distinguish successive option states");
                    assertWithIntensity(chain, intensity, new double[][]{expected.getReal(), expected.getImaginary()});
                    assertChannels(panel.getFunction(), expected.getReal(), expected.getImaginary());
                    assertEquals(256, ((Function2D) chain.getFunction()).getDimensionX());
                    assertEquals(128, ((Function2D) chain.getFunction()).getDimensionY());
                    assertTrue(chain.getFunction().isZeroCentered());
                    assertPreview(panel.systemPreviewPanel, expected);
                    assertTrue(panel.saveButton.isEnabled());
                    previous = expected.getReal().clone();
                }
            } finally { panel.deconstruct(); }
            CreateOperationSystemPanel reopened = editor(true, chain);
            try {
                find(reopened.calculator, HorizontalThumbnailList.class).setSelected(1);
                assertTrue(option(reopened, JCheckBox.class, "Error Diffusion").isSelected());
                assertTrue(option(reopened, JCheckBox.class, "3-Pixel-Wide Apertures").isSelected());
                if (phaseDetour) assertTrue(option(reopened, JCheckBox.class, "Random Phase").isSelected());
                assertWithIntensity(chain, intensity, new double[][]{expected.getReal(), expected.getImaginary()});
                assertPreview(reopened.systemPreviewPanel, expected);
                assertChannels(source, original[0], original[1]);
            } finally { reopened.deconstruct(); }
        });
    }

    private static UnaryOperation hologram(boolean phaseDetour, boolean diffusion, boolean wide, boolean random) {
        if (phaseDetour) {
            PhaseDetourHologramOp op = new PhaseDetourHologramOp(new ParameterBlock());
            op.setErrorDiffusion(diffusion); op.setWiderApertures(wide); op.setRandomPhase(random);
            return op;
        }
        HologramEncoderOp op = new HologramEncoderOp(new ParameterBlock());
        op.setErrorDiffusion(diffusion); op.setWiderApertures(wide);
        return op;
    }

    private static void setOption(CreateOperationSystemPanel panel, String name, boolean selected) {
        JCheckBox checkbox = option(panel, JCheckBox.class, name);
        if (checkbox.isSelected() != selected) checkbox.doClick(0);
    }

    private static void assertPreview(OperationPreviewPanel preview, Function2D expected) {
        String[] fields = {"realImagePanel", "imagImagePanel"};
        double[][] channels = {expected.getReal(), expected.getImaginary()};
        for (int channel = 0; channel < 2; channel++) {
            ImageDisplayPanel reference = new ImageDisplayPanel(new Dimension(200, 200));
            try {
                reference.setIndices(expected.getDimensionX(), expected.getDimensionY(), expected.isZeroCentered());
                reference.display(channels[channel]);
                ImageDisplayPanel actual = readField(preview, fields[channel]);
                RenderedImage expectedImage = readField(reference, "image"), actualImage = readField(actual, "image");
                assertEquals(expectedImage.getWidth(), actualImage.getWidth());
                assertEquals(expectedImage.getHeight(), actualImage.getHeight());
                Raster a = actualImage.getData(), b = expectedImage.getData();
                assertArrayEquals(b.getPixels(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight(), (int[]) null),
                        a.getPixels(a.getMinX(), a.getMinY(), a.getWidth(), a.getHeight(), (int[]) null),
                        "actual preview pixels channel " + channel);
            } finally { reference.deconstruct(); }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T readField(Object owner, String name) {
        try { Field field = owner.getClass().getDeclaredField(name); field.setAccessible(true); return (T) field.get(owner); }
        catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static Function2D gaussianSource(boolean centered) {
        GaussianFunctionTerm1D x=(GaussianFunctionTerm1D)new GaussianFunctionTerm1D().getDefaultInstance();
        GaussianFunctionTerm1D y=(GaussianFunctionTerm1D)new GaussianFunctionTerm1D().getDefaultInstance();
        x.setAmplitude(2);x.setWidth(5);x.setCenter((centered?0:16)+3);
        y.setWidth(3);y.setCenter((centered?0:8)-2);
        XYFunctionTerm2D magnitude=new XYFunctionTerm2D(new ParameterBlock().addSource(x).addSource(y));
        ConstantFunctionTerm2D phase=(ConstantFunctionTerm2D)new ConstantFunctionTerm2D().getDefaultInstance();
        phase.setAmplitude(.7);
        FunctionPart2D a=new FunctionPart2D(new ArrayList<>(List.of(magnitude)),CombineTermsRule.getDefaultRule());
        FunctionPart2D b=new FunctionPart2D(new ArrayList<>(List.of(phase)),CombineTermsRule.getDefaultRule());
        return new MagPhaseFunction2D(a,b,"complex Gaussian",32,16,centered);
    }

    private static double[][] gaussianSamples() {
        double[][] result=new double[2][512];
        for(int row=0;row<16;row++)for(int col=0;col<32;col++) {
            double dx=(col-19)/5.0,dy=(9-row)/3.0;
            double magnitude=2*Math.exp(-Math.PI*(dx*dx+dy*dy));
            result[0][row*32+col]=magnitude*Math.cos(.7);
            result[1][row*32+col]=magnitude*Math.sin(.7);
        }
        return result;
    }

    private static double[][] directGaussianDft(double[][] input,boolean centered,boolean inverse) {
        double[][] result=new double[2][512];
        for(int fr=0;fr<16;fr++)for(int fc=0;fc<32;fc++) {
            int fx=fc-(centered?16:0),fy=15-fr-(centered?8:0),out=fr*32+fc;
            for(int row=0;row<16;row++)for(int col=0;col<32;col++) {
                int x=col-(centered?16:0),y=15-row-(centered?8:0),in=row*32+col;
                double angle=(inverse?1:-1)*2*Math.PI*(x*fx/32.0+y*fy/16.0);
                result[0][out]+=input[0][in]*Math.cos(angle)-input[1][in]*Math.sin(angle);
                result[1][out]+=input[1][in]*Math.cos(angle)+input[0][in]*Math.sin(angle);
            }
        }
        return result;
    }

    private static OperatorSystem intensityOf(OperatorSystem source) {
        Operation op=(Operation)new SquaredMagnitudeOp().getDefaultInstance();
        return chain(true,List.of(source),List.of(op),op.getPriority(),FUNCTION);
    }

    private static void assertWithIntensity(OperatorSystem chain,OperatorSystem intensity,double[][] expected) {
        assertChannels(chain.getFunction(),expected[0],expected[1]);
        double[] power=new double[expected[0].length];
        for(int i=0;i<power.length;i++)power[i]=expected[0][i]*expected[0][i]+expected[1][i]*expected[1][i];
        assertChannels(intensity.getFunction(),power,new double[power.length]);
    }

    private static <T extends AbstractButton> T option(CreateOperationSystemPanel panel,Class<T> type,String label) {
        List<T> controls=new ArrayList<>();collect(panel.operationPanel.getEditor(),type,controls);
        return controls.stream().filter(c->label.equals(c.getText())).findFirst().orElseThrow(()->new AssertionError("Missing option "+label));
    }

    private static void assertBinary(Function result, Function a, Function b, char operator) {
        double[] real = new double[a.getReal().length], imag = new double[real.length];
        for (int i = 0; i < real.length; i++) {
            double ar = a.getReal()[i], ai = a.getImaginary()[i], br = b.getReal()[i], bi = b.getImaginary()[i];
            if (operator == '+' || operator == '-') {
                int sign = operator == '+' ? 1 : -1;
                real[i] = ar + sign*br; imag[i] = ai + sign*bi;
            } else {
                double r = operator == '*' ? Math.hypot(ar, ai)*Math.hypot(br, bi) : Math.hypot(ar, ai)/Math.hypot(br, bi);
                double phase = Math.atan2(ai, ar) + (operator == '*' ? 1 : -1)*Math.atan2(bi, br);
                real[i] = r*Math.cos(phase); imag[i] = r*Math.sin(phase);
            }
        }
        assertChannels(result, real, imag);
    }

    private static void editParameter(ParameterEditor editor, String value, boolean accessible) {
        if (!accessible) { editor.setText(value); return; }
        javax.swing.JTextField field = ((javax.swing.JSpinner.DefaultEditor) editor.getEditor()).getTextField();
        javax.accessibility.AccessibleContext context = field.getAccessibleContext();
        assertTrue(context.getAccessibleStateSet().contains(javax.accessibility.AccessibleState.EDITABLE));
        assertNotNull(context.getAccessibleEditableText());
        context.getAccessibleEditableText().setTextContents(value);
        assertEquals(value, field.getText());
    }

    private static void assertThresholdChain(OperatorSystem chain, OperatorSystem downstream, Function source, String outer, double level) {
        double[] real = new double[source.getReal().length], imag = new double[real.length], power = new double[real.length];
        for (int i = 0; i < real.length; i++) {
            double r = source.getReal()[i] < level ? -1 : 3, im = source.getImaginary()[i] < level ? -1 : 3;
            real[i] = outer.equals("intensity") ? r*r+im*im : r;
            imag[i] = outer.equals("conjugate") ? -im : 0;
            power[i] = real[i]*real[i]+imag[i]*imag[i];
        }
        assertChannels(chain.getFunction(), real, imag);
        assertChannels(downstream.getFunction(), power, new double[real.length]);
    }

    private static void selectOperation(CreateOperationSystemPanel panel, Class<? extends Operation> type) {
        JList<?> list = panel.operationPanel.selector.getList();
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (((TextListItem) list.getModel().getElementAt(i)).getValue() == type) {
                list.setSelectedIndex(i); return;
            }
        }
        fail("Missing operation " + type);
    }

    private static <T> void collect(Container parent, Class<T> type, List<T> matches) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) matches.add(type.cast(child));
            else if (child instanceof Container) collect((Container) child, type, matches);
        }
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void deletingTheLastSignalStopsInsertionsUntilAnotherCanBeChosen(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var original = source(image,1);
            var opposite = source(!image,2);
            var sys = chain(image,List.of(original),List.of(),FUNCTION);
            // A downstream calculation and one of the other dimension cannot be inputs.
            var downstream = chain(image,List.of(sys),List.of(),FUNCTION);
            prepareLibrary(original,opposite,sys,downstream);
            library.removeItem(original);
            var panel = editor(image,sys);
            try {
                assertSame(original,panel.getFunction(), "the retained link still evaluates");
                assertTrue(panel.saveButton.isEnabled());
                button(panel,"Clear").doClick(0);
                for (String text : List.of("Choose an input","Choose a unary operation","New Term",
                        "New Unary Operation","New Binary Operation")) {
                    var control = button(panel,text);
                    assertFalse(control.isEnabled(),text);
                    control.doClick(0);
                }
                for (String key : List.of("new","newUnary","newBinary")) {
                    var action = panel.calculator.getActionMap().get(key);
                    assertFalse(action.isEnabled(),key);
                    action.actionPerformed(new ActionEvent(this,0,key));
                }
                assertEquals(0,sys.getCombineOpsRule().getInfix().length);
                assertNull(sys.getFunction());
                assertFalse(panel.saveButton.isEnabled());
                assertTrue(panel.functionSelectorPanel.buttons.isEmpty());
            } finally { panel.deconstruct(); }

            var next = source(image,3);
            library.addItem(next);
            var again = editor(image,sys);
            try {
                button(again,"Choose an input").doClick(0);
                assertSame(next,again.getFunction());
                assertSame(next,downstream.getFunction());
            } finally { again.deconstruct(); }
        });
    }

    private static javax.swing.JLabel advice(CreateOperationSystemPanel panel,String text) {
        var labels = new ArrayList<javax.swing.JLabel>();
        collect(panel,javax.swing.JLabel.class,labels);
        return labels.stream().filter(label -> label.isVisible() && label.getText()!=null
                && label.getText().contains(text)).findFirst().orElseThrow();
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void incompleteLinkCanBeInspectedAndRepairedWithoutLosingTheCalculation(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Function a=source(image,1), b=source(image,3);
            var upstream=chain(image,List.of(a),List.of(),FUNCTION);
            var plus=new PlusOp(null);
            var downstream=chain(image,List.of(upstream,b),List.of(plus),FUNCTION,plus.getPriority(),FUNCTION);
            prepareLibrary(a,b,upstream,downstream);
            var calculated = downstream.getFunction();
            assertEquals(6.0,calculated.getReal()[0],1e-10);
            var first=editor(image,upstream);
            button(first,"Clear").doClick(0);
            first.deconstruct();
            assertNull(downstream.getFunction());

            var second=editor(image,downstream);
            try {
                var strip = find(second.calculator,HorizontalThumbnailList.class);
                strip.setSelected(1);
                var item = (signals.gui.CalculatorListItem)strip.getSelectedItem();
                var buffer = new java.awt.image.BufferedImage(256,256,2);
                var g=buffer.createGraphics();
                try { item.paintSmallGraphic(g); item.paintLargeGraphic(g); }
                finally { g.dispose(); }
                assertFalse(second.saveButton.isEnabled());
                assertSame(upstream,downstream.getInputList().getFirst());
                var message=advice(second,"Input 1");
                assertTrue(message.getAccessibleContext().getAccessibleName().contains("choose another input"));
                pick(second,b);
                assertFalse(message.isVisible());
                assertTrue(second.saveButton.isEnabled());
                assertEquals(8,second.getFunction().getReal()[0],1e-10);
                assertSame(b,downstream.getInputList().getFirst());
            } finally { second.deconstruct(); }
            assertNull(upstream.getFunction(),"choosing a replacement must not edit the old input");
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void missingParenthesisHidesTheResultUntilTheGroupIsRepaired(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var a=source(image,1);
            var plus=new PlusOp(null);
            var sys=chain(image,List.of(a,a),List.of(plus),LEFT_PAREN,FUNCTION,plus.getPriority(),FUNCTION,RIGHT_PAREN);
            prepareLibrary(a,sys);
            var panel=editor(image,sys);
            try {
                var strip=find(panel.calculator,HorizontalThumbnailList.class);
                assertEquals(4,panel.getFunction().getReal()[0],1e-10);
                strip.setSelected(5);
                button(panel,"Delete from expression").doClick(0);
                assertNull(sys.getFunction());
                assertFalse(panel.saveButton.isEnabled());
                var message=advice(panel,"closing parenthesis");
                panel.calculator.getActionMap().get("right").actionPerformed(new ActionEvent(this,0,"right"));
                assertTrue(panel.saveButton.isEnabled());
                assertFalse(message.isVisible());
                assertEquals(4,panel.getFunction().getReal()[0],1e-10);
            } finally { panel.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void selectionAndTabChangesPreserveTheResultUntilAnActualEdit(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var input = source(image, 1);
            var replacement = source(image, 2);
            var fft = new FourierTransformOp(new ParameterBlock());
            var system = chain(image, List.of(input), List.of(fft), fft.getPriority(), LEFT_PAREN, FUNCTION, RIGHT_PAREN);
            prepareLibrary(input, replacement, system);
            Function previous = system.getFunction();
            var panel = editor(image, system);
            try {
                var strip = find(panel.calculator, HorizontalThumbnailList.class);
                assertEquals(4, strip.getSelectedIndex(), "a fresh expression accepts an append at the end");
                assertSame(previous, panel.getFunction(), "opening must reuse the saved computation");
                var edit = button(panel, "Edit operation");
                assertNotNull(edit);
                assertTrue(edit.isVisible() && edit.isEnabled());
                edit.doClick(0);
                assertEquals(1, strip.getSelectedIndex());
                assertTrue(panel.unaryOperationPanel.isVisible());
                for (int i : new int[]{2,3,4,0,3,1}) {
                    strip.setSelected(i);
                    panel.saveStateToModel();
                    assertSame(previous, panel.getFunction());
                }
                option(panel, JCheckBox.class, "inverse").doClick(0);
                assertTrue(fft.isInverse());
                assertNotSame(previous, panel.getFunction());
                previous = panel.getFunction();
                assertChannels(previous,fft.create(input).getReal(),fft.create(input).getImaginary());
            } finally { panel.deconstruct(); }
            var again = editor(image, system);
            try {
                var strip = find(again.calculator, HorizontalThumbnailList.class);
                assertEquals(1, strip.getSelectedIndex());
                assertTrue(option(again, JCheckBox.class, "inverse").isSelected());
                assertSame(previous, again.getFunction());
                strip.setSelected(3);
                pick(again,replacement);
                assertNotSame(previous, again.getFunction());
                assertSame(replacement, system.getInputList().getFirst());
                var replaced = again.getFunction();
                replacement.modifyID();
                strip.setSelected(4);
                assertNotSame(replaced, again.getFunction(), "a new input revision must invalidate the result");
                button(again,"New Binary Operation").doClick(0);
                assertEquals(2, system.getInputList().size());
                assertNotNull(again.getFunction());
                button(again,"Clear").doClick(0);
                assertFalse(button(again,"Edit operation").isVisible());
                assertNull(again.getFunction());
            } finally { again.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void closingParenthesesNavigateToTheirOwnOperation(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var input = source(image,1);
            var outer = new FourierTransformOp(new ParameterBlock());
            var inner = new ConjugateOp(new ParameterBlock());
            var system = chain(image, List.of(input), List.of(outer, inner), outer.getPriority(),
                    LEFT_PAREN, inner.getPriority(), LEFT_PAREN, FUNCTION, RIGHT_PAREN, RIGHT_PAREN);
            prepareLibrary(input,system);
            var panel = editor(image,system);
            try {
                var strip = find(panel.calculator, HorizontalThumbnailList.class);
                for (int column : new int[]{7,6,4,2}) {
                    strip.setSelected(column);
                    var edit = button(panel,"Edit operation");
                    assertTrue(edit.isVisible());
                    edit.doClick(0);
                    assertEquals(column == 7 || column == 2 ? 1 : 3, strip.getSelectedIndex());
                }
                strip.setSelected(7);
                button(panel,"Delete from expression").doClick(0);
                assertNull(panel.getFunction());
                assertFalse(panel.saveButton.isEnabled());
            } finally { panel.deconstruct(); }
        });
    }

    @ParameterizedTest @CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void linkedProductKeepsItsGroupingThroughTheEditorAndProject(boolean image, boolean centered,
            @TempDir Path temp) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int length = image ? 35 : 7;
            int origin = (image ? (centered ? 2 : 4) * 7 : 0) + (centered ? 3 : 0);
            Function[] samples = new Function[3];
            double[][] pairs = {{1, 2}, {3, -1}, {2, 1}};
            for (int i = 0; i < samples.length; ++i) {
                double[] real = new double[length], imag = new double[length];
                real[origin] = pairs[i][0];
                imag[origin] = pairs[i][1];
                String name = List.of("A", "B", "C").get(i);
                samples[i] = image ? FunctionFactory.createFunction2D(real, imag, centered, name, 7, 5)
                        : FunctionFactory.createFunction1D(real, imag, centered, name);
            }
            OperatorSystem inner = image ? new OperatorSystem2D() : new OperatorSystem1D();
            OperatorSystem outer = image ? new OperatorSystem2D() : new OperatorSystem1D();
            prepareLibrary(samples[0], samples[1], samples[2], inner, outer);
            for (OperatorSystem system : List.of(inner, outer)) {
                var panel = editor(image, system);
                try {
                    button(panel.calculator, "New Binary Operation").doClick(0);
                    var strip = find(panel.calculator, HorizontalThumbnailList.class);
                    strip.setSelected(1);
                    pick(panel, system == inner ? samples[0] : inner);
                    strip.setSelected(3);
                    pick(panel, system == inner ? samples[1] : samples[2]);
                    strip.setSelected(2);
                    if (system == outer) selectOperation(panel, TimesOp.class);
                } finally { panel.deconstruct(); }
            }
            // (1 + 2i + 3 - i)(2 + i) = 7 + 6i. Without grouping it would be 8 + 3i.
            assertProduct(outer, image, centered, length, origin, 7, 6, "(A + B) x C");
            var file = temp.resolve("linked.sig").toFile();
            assertDoesNotThrow(() -> ProjectIO.output(file, outer).save());
            var reopened = assertDoesNotThrow(() -> ProjectIO.open(file));
            prepareLibrary(reopened.toArray(FunctionProducer[]::new));
            var product = (OperatorSystem) reopened.getLast();
            var sum = (OperatorSystem) product.getInputList().getFirst();
            assertProduct(product, image, centered, length, origin, 7, 6, "(A + B) x C");
            var libraryRow = library.getAccessibleContext().getAccessibleChild(reopened.indexOf(sum))
                    .getAccessibleContext();
            assertTrue(libraryRow.getAccessibleName().contains("Sum + (A, B)"));
            var edit = editor(image, sum);
            try {
                find(edit.calculator, HorizontalThumbnailList.class).setSelected(2);
                selectOperation(edit, MinusOp.class);
            } finally { edit.deconstruct(); }
            assertProduct(product, image, centered, length, origin, -7, 4, "(A - B) x C");
            assertTrue(libraryRow.getAccessibleName().contains("Difference - (A, B)"));
            var view = editor(image, product);
            try {
                var strip = find(view.calculator, HorizontalThumbnailList.class);
                strip.setSelected(1);
                var linked = view.functionSelectorPanel.selectedButton;
                assertSame(sum, linked.function);
                assertTrue(linked.getToolTipText().endsWith("Difference - (A, B)"));
                assertEquals(linked.getToolTipText(), linked.getAccessibleContext().getAccessibleName());
                var inputCell = strip.getAccessibleContext().getAccessibleChild(1).getAccessibleContext();
                assertTrue(inputCell.getAccessibleName().contains("Difference - (A, B)"));
                strip.setSelected(2);
                selectOperation(view, MinusOp.class);
                strip.setSelected(1);
                pick(view, product.getInputList().getLast());
                strip.setSelected(3);
                activate(linked, "ENTER");
                assertProduct(product, image, centered, length, origin, 4, -2, "C - (A - B)");
                view.saveButton.doClick(0);
                var copy = (Function) library.getSelectedItem();
                assertEquals("C - (A - B)", copy.getCompactDescriptor());
                var snapshot = temp.resolve("snapshot.sig").toFile();
                assertDoesNotThrow(() -> ProjectIO.output(snapshot, copy).save());
                var saved = assertDoesNotThrow(() -> ProjectIO.open(snapshot)).getFirst();
                assertProduct(saved, image, centered, length, origin, 4, -2, "C - (A - B)");
            } finally { view.deconstruct(); }
        });
    }

    private static void assertProduct(FunctionProducer producer, boolean image, boolean centered, int length,
            int origin, double re, double im, String label) {
        var result = producer.getFunction();
        assertEquals(centered, result.isZeroCentered());
        double[] real = new double[length], imag = new double[length];
        real[origin] = re;
        imag[origin] = im;
        assertChannels(result, real, imag);
        var plot = image ? new signals.gui.plot.Function2DOverviewPanel(result)
                : new signals.gui.plot.Function1DOverviewPanel(result);
        try {
            assertEquals(label, find(plot, javax.swing.JTextArea.class).getText());
        } finally { plot.deconstruct(); }
    }

    @Test void copiedSharedCalculationStillFitsAnEditableProject(@TempDir Path temp) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] data = {0, 0, 0, 1, 0, 0, 0};
            Function source = FunctionFactory.createFunction1D(data, data, true, "A");
            OperatorSystem result = chain(false, List.of(source), List.of(), FUNCTION);
            for (int i = 0; i < 17; ++i) {
                var sum = new PlusOp(null);
                result = chain(false, List.of(result, result), List.of(sum), FUNCTION, sum.getPriority(), FUNCTION);
            }
            prepareLibrary(source, result);
            var panel = editor(false, result);
            try {
                panel.saveButton.doClick(0);
                Function copy = (Function) library.getSelectedItem();
                var file = temp.resolve("copy.sig").toFile();
                assertDoesNotThrow(() -> ProjectIO.output(file, copy).save());
                var saved = assertDoesNotThrow(() -> ProjectIO.open(file)).getFirst().getFunction();
                assertEquals(131072, saved.getReal()[3]);
                assertEquals(131072, saved.getImaginary()[3]);
                assertTrue(saved.getCompactDescriptor().contains("…"));
                assertTrue(saved.getCompactDescriptor().length() < 4096);
            } finally { panel.deconstruct(); }
        });
    }

    private static CreateOperationSystemPanel editor(boolean image, OperatorSystem system) {
        // Preserve the real event bus, pickers, operation editors, preview, and saveStateToModel.
        // No JFrame, desktop input, or replacement calculation/publication implementation.
        return image ? new CreateOperationSystem2DPanel(system) {
            @Override public void createFunctionSelectorPanel() {
                functionSelectorPanel = new Function2DSelectorPanel(broadcaster, this.system) {
                    @Override public ListModel getFunctionListModel() {
                        return library.getFunction2DList(excludeSystem).getModel();
                    }
                };
            }
            @Override public void createCalculator() {
                calculator = new OperationCalculator2D(broadcaster) {
                    @Override protected VerticalThumbnailList getLibrary() { return library; }
                };
            }
            @Override protected void refreshLibrary() { library.refresh(); }
        } : new CreateOperationSystem1DPanel(system) {
            @Override public void createFunctionSelectorPanel() {
                functionSelectorPanel = new Function1DSelectorPanel(broadcaster, this.system) {
                    @Override public ListModel getFunctionListModel() {
                        return library.getFunction1DList(excludeSystem).getModel();
                    }
                };
            }
            @Override public void createCalculator() {
                calculator = new OperationCalculator1D(broadcaster) {
                    @Override protected VerticalThumbnailList getLibrary() { return library; }
                };
            }
            @Override protected void refreshLibrary() { library.refresh(); }
        };
    }

    private static void prepareLibrary(FunctionProducer... sources) {
        library = new VerticalThumbnailList();
        library.setSelecting(false);
        for (FunctionProducer source : sources) library.addItem(source);
    }

    private static Function source(boolean image, int variant) {
        double[] real = new double[512], imag = new double[512];
        for (int i = 0; i < real.length; i++) {
            real[i] = variant + Math.cos(2 * Math.PI * i / 32);
            imag[i] = 0.5 * variant + Math.sin(2 * Math.PI * i / 16);
        }
        return image ? FunctionFactory.createFunction2D(real, imag, true, "source " + variant, 32, 16)
                : FunctionFactory.createFunction1D(real, imag, true, "source " + variant);
    }

    private static OperatorSystem chain(boolean image, List<FunctionProducer> inputs, List<Operation> operations, int... tokens) {
        ArrayList<Operation> ops = new ArrayList<>(operations);
        CombineOpsRule rule = new CombineOpsRule(tokens, ops);
        return image ? new OperatorSystem2D(rule, new ArrayList<>(inputs), ops)
                : new OperatorSystem1D(rule, new ArrayList<>(inputs), ops);
    }

    private static void pick(CreateOperationSystemPanel panel, FunctionProducer source) {
        FunctionSelectorPanel.FunctionButton target = panel.functionSelectorPanel.buttons.stream()
                .filter(b -> b.function == source).findFirst().orElseThrow();
        target.setSize(target.getPreferredSize());
        target.dispatchEvent(new MouseEvent(target, MouseEvent.MOUSE_PRESSED, 0, MouseEvent.BUTTON1_DOWN_MASK, 5, 5, 1, false, MouseEvent.BUTTON1));
        target.dispatchEvent(new MouseEvent(target, MouseEvent.MOUSE_RELEASED, 1, 0, 5, 5, 1, false, MouseEvent.BUTTON1));
    }

    private static void assertChannels(Function result, double[] real, double[] imag) {
        assertNotNull(result);
        assertArrayEquals(real, result.getReal(), 1e-8, "real channel");
        assertArrayEquals(imag, result.getImaginary(), 1e-8, "imaginary channel");
    }

    private static JButton button(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton && (name.equals(((JButton) child).getText())
                    || name.equals(((JButton) child).getToolTipText()))) return (JButton) child;
            if (child instanceof Container) {
                JButton found = button((Container) child, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T> T find(Container parent, Class<T> type) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container) {
                T found = find((Container) child, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    void fractionalDelayUpdatesThePlotAndDownstreamIntensityOnEachEdit(@TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] real = {1, -1, 1, -1}, imag = new double[4], negated = {-1, 1, -1, 1};
            var source = FunctionFactory.createFunction1D(real, imag, true, "alternating");
            var system = new OperatorSystem1D();
            Operation power = (Operation)new SquaredMagnitudeOp().getDefaultInstance();
            var linked = chain(false, List.of(system), List.of(power), power.getPriority(), FUNCTION);
            prepareLibrary(source, system, linked);
            var panel = editor(false, system);
            var file = folder.resolve("fraction.ssproj").toFile();
            try {
                button(panel.calculator, "New Unary Operation").doClick(0);
                selectOperation(panel, signals.operation.FractionalDelayOp.class);
                var field = find(panel.operationPanel.getEditor(), ParameterEditor.class);
                assertEquals("Delay (samples)", field.getAccessibleContext().getAccessibleName());
                assertWithIntensity(system, linked, new double[][]{imag, real});
                editParameter(field, "1", false);
                assertDoesNotThrow(field::commitEdit);
                assertWithIntensity(system, linked, new double[][]{negated, imag});
                editParameter(field, "-0.5", true);
                assertDoesNotThrow(field::commitEdit);
                assertWithIntensity(system, linked, new double[][]{imag, negated});
                assertDoesNotThrow(() -> ProjectIO.output(file, linked).save());
            } finally { panel.deconstruct(); }

            var restored = (OperatorSystem)assertDoesNotThrow(() -> ProjectIO.open(file)).getLast();
            var delay = (OperatorSystem)restored.getInputList().getFirst();
            prepareLibrary(delay.getInputList().getFirst(), delay, restored);
            var reopened = editor(false, delay);
            try {
                find(reopened.calculator, HorizontalThumbnailList.class).setSelected(1);
                var field = find(reopened.operationPanel.getEditor(), ParameterEditor.class);
                assertEquals(-.5, field.getValue());
                assertWithIntensity(delay, restored, new double[][]{imag, negated});
                editParameter(field, "0", false);
                assertDoesNotThrow(field::commitEdit);
                assertWithIntensity(delay, restored, new double[][]{real, imag});
            } finally { reopened.deconstruct(); }
        });
    }

    private static javax.swing.JFormattedTextField pendingControl(CreateOperationSystemPanel panel,
            boolean seed, String text) {
        find(panel.calculator, HorizontalThumbnailList.class).setSelected(1);
        var fields = new ArrayList<javax.swing.JFormattedTextField>();
        collect(panel.operationPanel.getEditor(), javax.swing.JFormattedTextField.class, fields);
        var field = fields.stream().filter(f -> (seed ? "Phase seed" : "Imaginary (b)")
                .equals(f.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
        textFocus(field, true);
        field.selectAll();
        for (char c : text.toCharArray()) field.replaceSelection(String.valueOf(c));
        return field;
    }

    @ParameterizedTest @CsvSource({"true,true,42", "true,true,42.5", "false,false,-4.25",
            "true,false,-4.25", "false,false,-4.25e", "true,false,-4.25e"})
    void linkedRecipientReadsTheSameSamplesBeforeAndAfterLateFocusLoss(
            boolean image, boolean seed, String value, @TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var input = source(image, 1);
            var op = seed ? hologram(true, false, false, true) : new signals.operation.ScaleOp(new ParameterBlock());
            var system = chain(image, List.of(input), List.of(op), op.getPriority(), FUNCTION);
            var intensity = new SquaredMagnitudeOp(new ParameterBlock());
            var linked = chain(image, List.of(system), List.of(intensity), intensity.getPriority(), FUNCTION);
            prepareLibrary(input, system, linked);
            var panel = editor(image, system);
            OperatorSystemToolBar toolbar = image ? new OperatorSystemToolBar2D(system) : new OperatorSystemToolBar1D(system);
            toolbar.content = panel;
            var field = pendingControl(panel, seed, value);
            Function first;
            try {
                // Selecting a later library item drops the previous cache, then changes
                // the toolbar. The recipient can ask for its result before removing Edit.
                system.freeMemory();
                toolbar.deconstruct();
                first = linked.getFunction();
                panel.saveStateToModel();
            } finally {
                panel.deconstruct();
                textFocus(field, false);
            }
            Function expected;
            if (seed) {
                var reference = (PhaseDetourHologramOp) hologram(true, false, false, true);
                reference.setPhaseSeed(value.equals("42") ? 42 : 1);
                expected = reference.create(input);
                assertEquals(reference.getPhaseSeed(), ((PhaseDetourHologramOp) op).getPhaseSeed());
            } else {
                var reference = new signals.operation.ScaleOp(new ParameterBlock());
                reference.setValue(1, value.equals("-4.25") ? -4.25 : 0);
                expected = reference.create(input);
            }
            assertWithIntensity(system, linked, new double[][]{expected.getReal(), expected.getImaginary()});
            assertChannels(first, linked.getFunction().getReal(), linked.getFunction().getImaginary());
            var file = folder.resolve("recipient.ssproj").toFile();
            assertDoesNotThrow(() -> ProjectIO.output(file, linked).save());
            var reopened = assertDoesNotThrow(() -> ProjectIO.open(file)).getLast().getFunction();
            assertChannels(reopened, first.getReal(), first.getImaginary());
        });
    }

    @ParameterizedTest @ValueSource(strings = {"copy", "view", "expression"})
    void readPendingPhaseSeedBeforeUsingOrLeavingItsResult(String action) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var input = source(true, 1);
            var op = (PhaseDetourHologramOp) hologram(true, false, false, true);
            var system = chain(true, List.of(input), List.of(op), op.getPriority(), FUNCTION);
            prepareLibrary(input, system);
            var panel = editor(true, system);
            var toolbar = new OperatorSystemToolBar2D(system);
            toolbar.content = panel;
            var field = pendingControl(panel, true, "42");
            try {
                Function result;
                if (action.equals("view")) result = toolbar.getResultForView();
                else if (action.equals("copy")) {
                    panel.saveButton.doClick(0);
                    result = (Function) library.getSelectedItem();
                } else {
                    find(panel.calculator, HorizontalThumbnailList.class).setSelected(2);
                    result = system.getFunction();
                }
                assertEquals(42, op.getPhaseSeed());
                var reference = (PhaseDetourHologramOp) hologram(true, false, false, true);
                reference.setPhaseSeed(42);
                var expected = reference.create(input);
                assertChannels(result, expected.getReal(), expected.getImaginary());
            } finally {
                textFocus(field, false);
                toolbar.deconstruct();
                panel.deconstruct();
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void unavailablePlotKeepsTheActiveIncompleteOperationAndItsEditor(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var op = new signals.operation.ScaleOp(new ParameterBlock());
            var system = chain(image, List.of(), List.of(op), op.getPriority());
            prepareLibrary(source(image, 1), system);
            var panel = editor(image, system);
            OperatorSystemToolBar toolbar = image ? new OperatorSystemToolBar2D(system) {
                @Override public void edit() { fail("Keep the existing 2D editor"); }
            } : new OperatorSystemToolBar1D(system) {
                @Override public void edit() { fail("Keep the existing 1D editor"); }
            };
            toolbar.content = panel;
            var field = pendingControl(panel, false, "-4.25e");
            try {
                assertFalse(panel.saveButton.isEnabled());
                toolbar.plot();
                toolbar.plotFFT();
                toolbar.plotHistogram();
                toolbar.editButton.doClick(0);
                assertEquals("-4.25e", field.getText());
                assertEquals(1, system.getEditorColumn());
                assertNull(system.getFunction());
                assertTrue(toolbar.editButton.isSelected());
            } finally {
                textFocus(field, false);
                toolbar.deconstruct();
                panel.deconstruct();
            }
        });
    }
}
