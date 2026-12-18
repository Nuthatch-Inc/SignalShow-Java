package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.image.renderable.ParameterBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import signals.action.NewComplexChirp2DAction;
import signals.functionterm.*;
import signals.gui.Borders;
import signals.gui.HorizontalThumbnailList;
import signals.gui.datagenerator.*;

class ProductEditorKeyboardTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    private Component content;
    private FunctionToolBar toolbar;

    @BeforeEach void initialize() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }

    @AfterEach void restore() throws Exception {
        if (toolbar != null) SwingUtilities.invokeAndWait(() -> {
            replace(null);
            toolbar.deconstruct();
        });
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private void replace(Component c) {
        if (content instanceof Deconstructable view) view.deconstruct();
        content = c;
    }

    private static FunctionPart2D product(boolean polar, FunctionTerm1D a, FunctionTerm1D b) {
        var sources = new ParameterBlock().addSource(a).addSource(b);
        FunctionTerm2D term = polar ? new PolarFunctionTerm2D(sources) : new XYFunctionTerm2D(sources);
        return new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
    }

    private Function2D open(boolean polar, boolean linked) {
        if (linked) {
            var action = new NewComplexChirp2DAction() {
                Function2D source;
                @Override public void addPolarReImFunction2D(FunctionTerm1D r, FunctionTerm1D a,
                        FunctionTerm1D i, FunctionTerm1D b, String name) {
                    source = new RealImagFunction2D(product(true, r, a), product(true, i, b), name, 64, 32, true);
                    source.setType(Constants.FunctionType.COMPLEX);
                }
            };
            action.actionPerformed(null);
            toolbar = new ComplexReImFunction2DToolBar(action.source) {
                @Override public void setContent(Component c, String tab) { replace(c); }
                @Override protected void refreshLibrary() {}
            };
        } else {
            var a = (FunctionTerm1D) (polar ? new ChirpFunctionTerm1D() : new GaussianFunctionTerm1D()).getDefaultInstance();
            var b = (FunctionTerm1D) new ConstantFunctionTerm1D().getDefaultInstance();
            var zero = (FunctionTerm2D) new ZeroFunctionTerm2D().getDefaultInstance();
            var imaginary = new FunctionPart2D(new ArrayList<>(List.of(zero)), CombineTermsRule.getDefaultRule());
            var source = new RealImagFunction2D(product(polar, a, b), imaginary, "Example", 64, 32, true);
            toolbar = new ReImFunction2DToolBar(source) {
                @Override public void setContent(Component c, String tab) { replace(c); }
                @Override protected void refreshLibrary() {}
            };
        }
        toolbar.editPartA();
        fit(613, 485);
        return (Function2D) toolbar.getFunction();
    }

    private void fit(int width, int height) {
        content.setSize(width, height);
        layout(content);
    }

    private static void layout(Component c) {
        if (c instanceof Container panel) {
            panel.doLayout();
            for (var child : panel.getComponents()) layout(child);
        }
    }

    private static <T> T find(Component c, Class<T> type, Predicate<T> match) {
        if (!c.isVisible()) return null;
        if (type.isInstance(c) && match.test(type.cast(c))) return type.cast(c);
        if (c instanceof Container panel) for (var child : panel.getComponents()) {
            var found = find(child, type, match);
            if (found != null) return found;
        }
        return null;
    }

    private JFormattedTextField field(String label) {
        var field = find(content, JFormattedTextField.class,
                f -> f.getAccessibleContext().getAccessibleName().startsWith(label));
        assertNotNull(field, label);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(field,
                new FocusEvent(field, FocusEvent.FOCUS_GAINED));
        assertEquals(new Rectangle(field.getSize()), field.getVisibleRect(), label);
        return field;
    }

    private static void key(JComponent field, String key) {
        KeyStroke stroke = KeyStroke.getKeyStroke(key);
        var event = new KeyEvent(field, KeyEvent.KEY_PRESSED, 0, stroke.getModifiers(),
                stroke.getKeyCode(), KeyEvent.CHAR_UNDEFINED);
        for (Component c = field; c instanceof JComponent target; c = c.getParent()) {
            int scope = c == field ? JComponent.WHEN_FOCUSED : JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT;
            var binding = target.getInputMap(scope).get(stroke);
            if (binding != null && SwingUtilities.notifyAction(target.getActionMap().get(binding),
                    stroke, event, target, stroke.getModifiers())) return;
        }
        fail("No binding for " + key);
    }

    @ParameterizedTest @CsvSource({"false,false", "true,false", "true,true"})
    void keyboardEditsMoveBetweenBothFactorsAndTheResult(boolean polar, boolean linked) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var source = open(polar, linked);
            var tabs = find(content, CreateSeparableFunctionTerm2DPanel.class, p -> true);
            var width = field(polar ? "α" : "b");
            key(tabs, "RIGHT");
            key(tabs, "RIGHT");
            assertEquals(2, tabs.getSelectedIndex());
            layout(content);
            field("Grayscale minimum");
            field("Grayscale maximum");
            key(tabs, "LEFT");
            key(tabs, "LEFT");
            assertEquals(0, tabs.getSelectedIndex());
            width.getAccessibleContext().getAccessibleEditableText().setTextContents("4");
            assertDoesNotThrow(width::commitEdit);
            key(width, "ctrl PAGE_DOWN");
            assertEquals(1, tabs.getSelectedIndex());
            fit(1180, 690);
            fit(613, 485);
            assertEquals(1, tabs.getSelectedIndex());
            var amplitude = field("A₀");
            amplitude.getAccessibleContext().getAccessibleEditableText().setTextContents("2");
            assertDoesNotThrow(amplitude::commitEdit);
            key(amplitude, "ctrl PAGE_DOWN");
            assertEquals(2, tabs.getSelectedIndex());
            layout(content);
            var min = field("Grayscale minimum");
            key(min, "ctrl PAGE_UP");
            assertEquals(1, tabs.getSelectedIndex());
            layout(content);
            assertEquals("2", field("A₀").getText());
            key(tabs, "LEFT");
            assertEquals(0, tabs.getSelectedIndex());
            layout(content);
            assertSame(width, field(polar ? "α" : "b"));
            // One sample to the right of center gives radius 1 and x = 1.
            int i = 15*64 + 33;
            double real = polar ? 2*Math.cos(Math.PI/16) : 2*Math.exp(-Math.PI/16);
            double imag = linked ? 2*Math.sin(Math.PI/16) : 0;
            assertEquals(real, source.getReal()[i], 1e-12);
            assertEquals(imag, source.getImaginary()[i], 1e-12);
            toolbar.editPartB();
            fit(613, 485);
            if (linked) assertEquals("4", field("α").getText());
            toolbar.editPartA();
            fit(613, 485);
            assertEquals("4", field(polar ? "α" : "b").getText());
            assertEquals(real, source.getReal()[i], 1e-12);
            assertEquals(imag, source.getImaginary()[i], 1e-12);
        });
    }

    @ParameterizedTest @CsvSource({"false,false", "true,false", "true,true"})
    void productCellsTabsAndHelpHaveNames(boolean polar, boolean linked) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open(polar, linked);
            var row = find(content, HorizontalThumbnailList.class, p -> true);
            String term = row.getAccessibleContext().getAccessibleChild(1).getAccessibleContext().getAccessibleName();
            assertTrue(term.contains(polar ? "Chirp" : "Gaussian"), term);
            assertTrue(term.contains("Constant"), term);
            var tabs = find(content, CreateSeparableFunctionTerm2DPanel.class, p -> true);
            assertEquals("Product term", tabs.getAccessibleContext().getAccessibleName());
            var names = polar ? List.of("f(r)", "f(θ)", "product preview") : List.of("f(x)", "f(y)", "product preview");
            for (int index = 0; index < 3; index++) {
                var page = tabs.getAccessibleContext().getAccessibleChild(index);
                String name = page.getAccessibleContext().getAccessibleName();
                assertTrue(name.contains(names.get(index)), name);
                assertEquals(name, tabs.getToolTipTextAt(index));
                if (index < 2) {
                    tabs.setSelectedIndex(index);
                    var help = find(content, JEditorPane.class, p -> true);
                    assertEquals("text/html", help.getContentType());
                    assertEquals("Function help", help.getAccessibleContext().getAccessibleName());
                }
            }
        });
    }

    @ParameterizedTest @ValueSource(booleans = {false,true})
    void operationHelpRemainsNamedAfterLoadingAndChangingHtml(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var types = Core.getDataGeneratorCollections();
            var selector = image ? new DataGeneratorSelectorPanel(types.getUnary2DList(), types.getUnary2DMap())
                    : new DataGeneratorSelectorPanel(types.getUnary1DList(), types.getUnary1DMap());
            for (String query : List.of("Fourier Transform", "Threshold")) {
                selector.displayExactMatch(query);
                var help = find(selector, JEditorPane.class, p -> true);
                assertEquals("text/html", help.getContentType());
                assertEquals("Operation help", help.getAccessibleContext().getAccessibleName());
                assertEquals("Available operations", selector.getList().getAccessibleContext().getAccessibleName());
            }
        });
    }
}
