package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.image.renderable.ParameterBlock;
import java.lang.ref.Reference;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.media.jai.Interpolation;
import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.EApertureFunctionTerm2D;
import signals.functionterm.RectApertureFunctionTerm2D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.*;
import signals.operation.RotateOp2D;

class GridOptionsWorkflowTest extends MathAuditSupport {
    private static RectApertureFunctionTerm2D rectangle(boolean weighted) {
        var term = new RectApertureFunctionTerm2D(new ParameterBlock().add(1.).add(3.).add(1.).add(4.).add(2.));
        term.setWeightedEdges(weighted);
        return term;
    }

    @ParameterizedTest
    @CsvSource({"false,false,false", "true,false,false", "false,true,false", "false,false,true",
                "true,true,false", "true,false,true", "false,true,true", "true,true,true"})
    void copyAndReopenKeepEveryIndependentChoice(boolean ccw, boolean sample, boolean weighted,
                                                @TempDir Path dir) throws Exception {
        var term = rectangle(weighted);
        var component = new FunctionPart2D(new ArrayList<>(List.of(term)), CombineTermsRule.getDefaultRule());
        var source = new RealImagFunction2D(component, component, "opening", 64, 32, true);
        var rotate = new RotateOp2D(new ParameterBlock());
        rotate.setCounterclockwise(ccw);
        rotate.setSamplePivot(sample);
        rotate.setInterpolation(Interpolation.INTERP_BICUBIC);
        var chain = unary(source, rotate);
        var expected = chain.getFunction();

        var sourceCopy = source.clone();
        var termCopy = assertInstanceOf(RectApertureFunctionTerm2D.class, sourceCopy.getPartA().getTermsList().getFirst());
        assertEquals(weighted, termCopy.isWeightedEdges());
        assertSame(termCopy, sourceCopy.getPartB().getTermsList().getFirst());
        termCopy.setWeightedEdges(!weighted);
        assertEquals(weighted, term.isWeightedEdges());

        var operationCopy = chain.clone();
        var rotationCopy = (RotateOp2D)operationCopy.getOpList().getFirst();
        assertEquals(ccw, rotationCopy.isCounterclockwise());
        assertEquals(sample, rotationCopy.isSamplePivot());
        assertArrayEquals(expected.getReal(), operationCopy.getFunction().getReal());
        rotationCopy.setSamplePivot(!sample);
        rotationCopy.setCounterclockwise(!ccw);
        assertEquals(sample, rotate.isSamplePivot());
        assertEquals(ccw, rotate.isCounterclockwise());

        var file = dir.resolve("grid.ssproj").toFile();
        ProjectIO.output(file, chain).save();
        var graph = ProjectIO.open(file);
        var opened = assertInstanceOf(OperatorSystem2D.class, graph.getLast());
        var input = assertInstanceOf(RealImagFunction2D.class, opened.getInputList().getFirst());
        var definition = assertInstanceOf(RectApertureFunctionTerm2D.class, input.getPartA().getTermsList().getFirst());
        var operation = assertInstanceOf(RotateOp2D.class, opened.getOpList().getFirst());
        assertEquals(weighted, definition.isWeightedEdges());
        assertEquals(ccw, operation.isCounterclockwise());
        assertEquals(sample, operation.isSamplePivot());
        assertEquals(Interpolation.INTERP_BICUBIC, operation.getInterpolation());
        assertImage(opened.getFunction(), expected.getReal(), expected.getImaginary(), 64, 32, true);

        definition.setWeightedEdges(!weighted);
        input.setPartA(input.getPartA());
        input.setPartB(input.getPartB());
        double sum = java.util.Arrays.stream(opened.getFunction().getReal()).sum();
        assertEquals(weighted ? 45 : 32, sum);
    }

    @Test void controlsPublishTheSelectedValuesAndFollowReplacementTerms() throws Exception {
        var previousBorders = Core.get().borders;
        var previousMenu = Core.get().dataGeneratorCollections;
        try {
            Core.get().borders = new Borders();
            Core.get().dataGeneratorCollections = new DataGeneratorCollections();
            SwingUtilities.invokeAndWait(() -> {
                var events = new GUIEventBroadcaster();
                var changes = new ArrayList<GUIEvent.Descriptor>();
                GUIEventListener observer = event -> changes.add(event.getDescriptor());
                events.addGUIEventListener(observer);
                var rotate = new RotateOp2D(new ParameterBlock());
                var panel = rotate.getOptionsInterface();
                panel.setBroadCaster(events);
                panel.setSize(panel.getPreferredSize());
                layoutTree(panel);
                var direction = combo(panel, "Positive angles");
                var pivot = combo(panel, "Pivot");
                for (var field : List.of(direction, pivot)) {
                    Rectangle box = SwingUtilities.convertRectangle(field.getParent(), field.getBounds(), panel);
                    assertTrue(new Rectangle(panel.getSize()).contains(box));
                    assertTrue(field.isFocusable() && box.width >= field.getPreferredSize().width);
                }
                assertEquals("Clockwise", direction.getSelectedItem());
                assertEquals("Image midpoint", pivot.getSelectedItem());
                double[] point = new double[64 * 32];
                point[16 * 64 + 35] = 1;
                var source = image(point, point, 64, 32, true);
                assertEquals(1, rotate.create(source).getReal()[19 * 64 + 31]);
                direction.setSelectedItem("Counterclockwise");
                pivot.setSelectedItem("Center sample");
                assertEquals(List.of(GUIEvent.Descriptor.PARAM_CHANGED, GUIEvent.Descriptor.PARAM_CHANGED), changes);
                assertEquals(1, rotate.create(source).getReal()[13 * 64 + 32]);
                var rebuilt = rotate.getOptionsInterface();
                assertEquals("Counterclockwise", combo(rebuilt, "Positive angles").getSelectedItem());
                assertEquals("Center sample", combo(rebuilt, "Pivot").getSelectedItem());
                assertInstanceOf(JRadioButton.class, find(panel, "Bicubic (sharper)")).doClick(0);
                assertEquals(Interpolation.INTERP_BICUBIC_2, rotate.getInterpolation());
                assertTrue(assertInstanceOf(JRadioButton.class,
                        find(rotate.getOptionsInterface(), "Bicubic (sharper)")).isSelected());
                assertInstanceOf(JRadioButton.class, find(panel, "Bicubic")).doClick(0);
                assertEquals(Interpolation.INTERP_BICUBIC, rotate.getInterpolation());

                var chooser = new CreateFunctionTerm2DAnalyticPanel(events, true);
                var editor = (EditAnalyticFunctionTermPanel2D)chooser.getEditor();
                editor.setIndices(64, 32, true);
                var first = rectangle(false);
                var second = rectangle(false);
                chooser.setListExisting(first);
                var edges = combo(editor, "Edge weight");
                assertEquals("Full", edges.getSelectedItem());
                changes.clear();
                edges.setSelectedItem("Half");
                assertEquals(List.of(GUIEvent.Descriptor.MODIFIED), changes);
                assertTrue(first.isWeightedEdges());
                assertEquals(32, java.util.Arrays.stream(first.create(64, 32, true)).sum());

                chooser.setListExisting(second);
                assertEquals("Full", combo(editor, "Edge weight").getSelectedItem());
                chooser.setListExisting(new EApertureFunctionTerm2D().getDefaultInstance());
                assertNull(find(editor, "Edge weight"));
                chooser.setListExisting(first);
                editor.setIndices(95, 63, false);
                assertEquals("Half", combo(editor, "Edge weight").getSelectedItem());
                var width = assertInstanceOf(ParameterEditor.class, find(editor, "Half-width"));
                width.setText("5");
                assertEquals(5, first.getWidth());
                assertEquals(4, second.getWidth());
                assertTrue(first.isWeightedEdges());
                assertFalse(second.isWeightedEdges());
                Reference.reachabilityFence(observer);
            });
        } finally {
            Core.get().borders = previousBorders;
            Core.get().dataGeneratorCollections = previousMenu;
        }
    }

    private static void layoutTree(Container parent) {
        parent.doLayout();
        for (var child : parent.getComponents()) if (child instanceof Container other) layoutTree(other);
    }

    private static JComboBox<?> combo(Container panel, String name) {
        return assertInstanceOf(JComboBox.class, find(panel, name));
    }

    private static Component find(Container panel, String name) {
        for (var child : panel.getComponents()) {
            if (child instanceof JRadioButton radio && radio.getText().equals(name)) return child;
            if (child instanceof JComboBox<?> || child instanceof ParameterEditor) {
                String label = child.getAccessibleContext().getAccessibleName();
                if (label != null && label.startsWith(name)) return child;
            } else if (child instanceof Container nested) {
                var match = find(nested, name);
                if (match != null) return match;
            }
        }
        return null;
    }
}
