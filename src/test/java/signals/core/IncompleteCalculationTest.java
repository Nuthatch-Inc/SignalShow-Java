package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import static signals.core.CombineOpsRule.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.operation.PlusOp;
import signals.operation.SquaredMagnitudeOp;

class IncompleteCalculationTest extends MathAuditSupport {
    @TempDir Path dir;

    @ParameterizedTest
    @ValueSource(strings={"(x","x)","x()","(x+)x","(x+)(x)","xx+","x(+x)","x(+)x","x+x)","((x)+x","x+(x)()"})
    void brokenGroupsHaveNoResultAndCannotReplaceAProject(String expression) throws Exception {
        var src=FunctionFactory.createFunction1D(new double[]{1,2},new double[]{3,4},true,"source");
        var dest=dir.resolve("source.ssproj").toFile();
        ProjectIO.output(dest,src).save();
        var original=Files.readAllBytes(dest.toPath());
        var ops=new ArrayList<Operation>();
        var inputs=new ArrayList<FunctionProducer>();
        int[] tokens=new int[expression.length()];
        for (int i=0;i<tokens.length;i++) {
            tokens[i]=switch(expression.charAt(i)) {
                case 'x' -> {inputs.add(src); yield FUNCTION;}
                case '(' -> LEFT_PAREN;
                case ')' -> RIGHT_PAREN;
                case '+' -> {ops.add(new PlusOp(null)); yield BINARY_OP_TIER_1;}
                default -> throw new AssertionError(expression);
            };
        }
        var rule=new CombineOpsRule(tokens,ops);
        var system=new OperatorSystem1D(rule,inputs,ops);
        assertNull(system.getFunction());
        assertNotNull(rule.getProblem());
        var problem=assertThrows(IOException.class,()->ProjectIO.output(dest,system).save());
        assertTrue(problem.getMessage().contains(rule.getProblem()));
        assertArrayEquals(original,Files.readAllBytes(dest.toPath()));
        assertNull(system.clone().getFunction());
    }

    @Test void fixingAGroupPublishesTheLinkedResultAfterSaveAndReopen() throws Exception {
        var input=FunctionFactory.createFunction1D(new double[]{1,2},new double[]{2,3},true,"source");
        var ops=new ArrayList<Operation>(List.of(new PlusOp(null)));
        var system=new OperatorSystem1D(new CombineOpsRule(new int[]{LEFT_PAREN,1,2,1},ops),
                new ArrayList<>(List.of(input,input)),ops);
        var magnitude=(SquaredMagnitudeOp)new SquaredMagnitudeOp().getDefaultInstance();
        var follow=new ArrayList<Operation>(List.of(magnitude));
        var linked=new OperatorSystem1D(new CombineOpsRule(new int[]{1,magnitude.getPriority()},follow),
                new ArrayList<>(List.of(system)),follow);
        assertNull(linked.getFunction());
        assertEquals(1,linked.getUnavailableInput());
        system.setCombineOpsRule(new CombineOpsRule(new int[]{LEFT_PAREN,1,2,1,RIGHT_PAREN},ops));
        assertArrayEquals(new double[]{20,52},linked.getFunction().getReal(),1e-11);
        assertEquals(0,linked.getUnavailableInput());
        var dest=dir.resolve("fixed.ssproj").toFile();
        ProjectIO.output(dest,linked).save();
        assertArrayEquals(new double[]{20,52},ProjectIO.open(dest).getLast().getFunction().getReal(),1e-11);
    }

    @Test void unfinishedGroupsDoNotCalculateTheirInputs() {
        var calls=new AtomicInteger();
        var input=FunctionFactory.createFunction1D(new double[]{1,2},new double[]{2,3},true,"source");
        FunctionProducer counted=()->{calls.incrementAndGet();return input;};
        var inputs=new ArrayList<>(List.of(counted,counted));
        var ops=new ArrayList<Operation>(List.of(new PlusOp(null)));
        var system=new OperatorSystem1D(new CombineOpsRule(new int[]{LEFT_PAREN,1,2,1},ops),inputs,ops);
        system.setInputList(inputs);
        assertNull(system.getFunction());
        assertEquals(0,calls.get());
        system.setCombineOpsRule(new CombineOpsRule(new int[]{LEFT_PAREN,1,2,1,RIGHT_PAREN},ops));
        assertArrayEquals(new double[]{2,4},system.getFunction().getReal());
        assertEquals(1,calls.get(),"one resolution per distinct input");
    }
}
