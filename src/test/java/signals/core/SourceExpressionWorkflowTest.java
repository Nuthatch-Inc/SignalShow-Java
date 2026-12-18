package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineTermsRule.*;

import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import signals.gui.Borders;
import signals.gui.HorizontalThumbnailList;
import signals.gui.VerticalThumbnailList;
import signals.gui.datagenerator.*;
import signals.operation.SquaredMagnitudeOp;

class SourceExpressionWorkflowTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    @TempDir Path temporary;

    @BeforeEach void initialize() {
        borders = Core.get().borders;
        generators = Core.get().dataGeneratorCollections;
        Core.get().borders = new Borders();
        Core.get().dataGeneratorCollections = new DataGeneratorCollections();
    }
    @AfterEach void restore() {
        Core.get().borders = borders;
        Core.get().dataGeneratorCollections = generators;
    }

    private Function source(boolean image) {
        double[] real = new double[image ? 64*32 : 64], imaginary = new double[real.length];
        Arrays.fill(real, 3);
        Arrays.fill(imaginary, 4);
        return image ? FunctionFactory.createFunction2D(real,imaginary,true,"image",64,32)
                : FunctionFactory.createFunction1D(real,imaginary,true,"curve");
    }
    private OperatorSystem intensity(Function source) {
        var op = (SquaredMagnitudeOp)new SquaredMagnitudeOp().getDefaultInstance();
        if (source instanceof Function2D) return unary(source,op);
        var ops = new ArrayList<Operation>(List.of(op));
        return new OperatorSystem1D(new CombineOpsRule(new int[]{op.getPriority(),1},ops),
                new ArrayList<>(List.of(source)), ops);
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void cachedChainCannotProvideSamplesFromAnUnfinishedSignal(boolean image) throws Exception {
        var input=source(image);
        var result=intensity(input);
        assertEquals(25,result.getFunction().getReal()[0],1e-10);
        var path=temporary.resolve("signal.ssproj");
        ProjectIO.output(path.toFile(),result).save();
        byte[] saved=Files.readAllBytes(path);
        var pending=new CombineTermsRule(new int[]{LEFT_PAREN, FUNCTION_TERM});
        if (input instanceof Function1D f) f.setPartA(new FunctionPart1D(f.getPartA().getTermsList(),pending));
        if (input instanceof Function2D f) f.setPartB(new FunctionPart2D(f.getPartB().getTermsList(),pending));
        assertThrows(IOException.class,()->ProjectIO.output(path.toFile(),result).save());
        assertArrayEquals(saved,Files.readAllBytes(path));
        assertNull(result.getFunction(),"Do not reuse the last successful calculation");
        assertNull(input.getFunction(),"No direct sample export from the unfinished signal");
        assertNull(input.clone().getFunction(),"A duplicate should keep the unfinished group");
        assertEquals(25, ProjectIO.open(path.toFile()).getLast().getFunction().getReal()[0],1e-10);
    }

    @Test void anUnusedChannelIsStillZero() {
        var empty=new CombineTermsRule(new int[0]);
        var a=(Function1D)source(false);
        a.setPartB(new FunctionPart1D(new ArrayList<>(),empty));
        var b=(Function2D)source(true);
        b.setPartB(new FunctionPart2D(new ArrayList<>(),empty));
        for (var signal: List.<Function>of(a,b)) {
            assertSame(signal,signal.getFunction());
            assertEquals(9,intensity(signal).getFunction().getReal()[0],1e-10);
        }
    }

    @ParameterizedTest @CsvSource({"false,false","true,false","false,true","true,true"})
    void groupCanBeRepairedAfterSwitchingChannels(boolean image,boolean second) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var input=source(image);
            var result=intensity(input);
            var library=new VerticalThumbnailList();
            library.setSelecting(false);
            library.addItem(input);
            var visibleView=new Component[1];
            FunctionToolBar bar=toolbar(input,visibleView);
            try {
                String part=second ? FunctionToolBar.EDIT_B : FunctionToolBar.EDIT_A;
                bar.selectButton(part);
                assertSame(input,library.lastInput(result));
                assertEquals(25,result.getFunction().getReal()[0],1e-10);
                find(visibleView[0],HorizontalThumbnailList.class).setSelected(0);
                press(visibleView[0],"Open Parenthesis");
                assertArrayEquals(new int[]{LEFT_PAREN,FUNCTION_TERM},find(visibleView[0],DataGeneratorCalculator.class).getCodeList());
                assertNull(input.getFunction());
                assertNull(library.lastInput(result));
                assertEquals(0,(image ? library.getFunction2DList() : library.getFunction1DList()).getListSize());
                assertNull(result.getFunction());
                checkViews(bar,false);
                bar.selectButton(second ? FunctionToolBar.EDIT_A : FunctionToolBar.EDIT_B);
                checkViews(bar,false);
                var hint=components(visibleView[0],JLabel.class).stream().filter(label->label.isVisible()
                        && label.getText()!=null && label.getText().contains("closing parenthesis")).findFirst().orElseThrow();
                assertTrue(hint.getAccessibleContext().getAccessibleName().contains(second?"Imaginary Part":"Real Part"));
                bar.selectButton(part);
                var list=find(visibleView[0],HorizontalThumbnailList.class);
                list.setSelected(2);
                press(visibleView[0],"Closed Parenthesis");
                assertArrayEquals(new int[]{LEFT_PAREN,FUNCTION_TERM,RIGHT_PAREN},find(visibleView[0],DataGeneratorCalculator.class).getCodeList());
                assertSame(input,input.getFunction());
                assertSame(input,library.lastInput(result));
                checkViews(bar,true);
                assertEquals(25,result.getFunction().getReal()[0],1e-10);
            } finally { replace(visibleView,null); bar.deconstruct(); }
        });
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void loneParenthesisSurvivesSwitchingChannels(boolean image) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var input=source(image);
            var visibleView=new Component[1];
            FunctionToolBar bar=toolbar(input,visibleView);
            try {
                bar.editPartA();
                find(visibleView[0],HorizontalThumbnailList.class).setSelected(1);
                press(visibleView[0],"Delete from expression");
                assertNotNull(input.getFunction(),"An empty part stands for zero");
                press(visibleView[0],"Open Parenthesis");
                assertNull(input.getFunction());
                bar.editPartB();
                bar.editPartA();
                assertArrayEquals(new int[]{LEFT_PAREN},find(visibleView[0],DataGeneratorCalculator.class).getCodeList());
                find(visibleView[0],HorizontalThumbnailList.class).setSelected(1);
                press(visibleView[0],"Delete from expression");
                assertSame(input,input.getFunction());
                checkViews(bar,true);
                assertEquals(16,intensity(input).getFunction().getReal()[0],1e-10);
            } finally { replace(visibleView,null); bar.deconstruct(); }
        });
    }

    private static FunctionToolBar toolbar(Function input,Component[] visibleView) {
        return input instanceof Function2D ? new ReImFunction2DToolBar(input) {
            @Override public void setContent(Component c,String tab) { replace(visibleView,c); }
            @Override protected void refreshLibrary() {}
        } : new ReImFunction1DToolBar(input) {
            @Override public void setContent(Component c,String tab) { replace(visibleView,c); }
            @Override protected void refreshLibrary() {}
        };
    }

    private static void checkViews(FunctionToolBar bar,boolean enabled) {
        var buttons=components(bar,JToggleButton.class);
        assertEquals(6,buttons.size());
        for (var button:buttons)
            assertEquals(enabled||button.getText().startsWith("Edit "),button.isEnabled(),button.getText());
    }

    private static void replace(Component[] visible,Component next) {
        if (visible[0] instanceof Deconstructable previous) previous.deconstruct();
        visible[0]=next;
    }
    private static void press(Component root,String label) {
        var button=components(root,JButton.class).stream()
                .filter(c->label.equals(c.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
        button.doClick(0);
    }
    private static <T> T find(Component root,Class<T> type) { return components(root,type).getFirst(); }
    private static <T> List<T> components(Component root,Class<T> type) {
        List<T> matches=new ArrayList<>();
        if(type.isInstance(root))matches.add(type.cast(root));
        if(root instanceof Container group)
            for(var child:group.getComponents())matches.addAll(components(child,type));
        return matches;
    }
}
