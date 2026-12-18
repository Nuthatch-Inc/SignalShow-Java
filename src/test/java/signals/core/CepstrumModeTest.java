package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.gui.datagenerator.GUIEventListener;
import signals.operation.CepstrumOp;
import signals.operation.CepstrumOp.Mode;
import signals.operation.DivideOp;

class CepstrumModeTest extends MathAuditSupport {
    @TempDir Path temp;

    // From 0c4389e. Eight zeros, divided by the same signal, then Cepstrum.
    private static final String VERSION_ONE = """
            U1NQSgAAAAEAAAADAAAAAAAAAAAAAAAAAAAAAAAAAAEAAAALTk9UX0NPTVBMRVgAAAAAAAAACAAA
            AAEAAAAAAAAAElplcm9GdW5jdGlvblRlcm0xRAAAAAM/8AAAAAAAAAAAAAAAAAAAQEAAAAAAAAAA
            AAABAAAAAQAAAAEAAAABAAAAElplcm9GdW5jdGlvblRlcm0xRAAAAAM/8AAAAAAAAAAAAAAAAAAA
            QEAAAAAAAAAAAAABAAAAAQAAAAAAAAABAAAAAgAAAAAAAAAAAAAAAQAAAAIAAAAIRGl2aWRlT3AA
            AAADAAAAAQAAAAMAAAABAAAAAAAAAAEAAAABAAAAAQAAAAEAAAADAAAACkNlcHN0cnVtT3AAAAAA
            AAAAAgAAAAYAAAABfldycg==
            """;

    @Test void versionOneKeepsItsLegacyLogAndDivisionWhenSavedAgain() throws Exception {
        var path = temp.resolve("v1.ssproj");
        Files.write(path, Base64.getMimeDecoder().decode(VERSION_ONE));
        var graph = ProjectIO.open(path.toFile());
        for (int n = 0; n < 2; n++) {
            var quotient = (OperatorSystem) graph.get(1);
            assertFalse(((DivideOp)quotient.getOpList().getFirst()).isSelected());
            var root = (OperatorSystem)graph.getLast();
            var cep = (CepstrumOp)root.getOpList().getFirst();
            assertEquals(Mode.LEGACY,cep.getMode());
            assertEquals(-100,root.getFunction().getReal()[4]);
            ProjectIO.output(path.toFile(),root).save();
            graph = ProjectIO.open(path.toFile());
        }
    }

    @ParameterizedTest
    @CsvSource({"32,1,true", "95,1,false", "15,1,true", "17,1,false",
            "16,8,true", "16,8,false", "13,9,true", "13,9,false", "8,11,true", "8,11,false",
            "1,11,false", "1,11,true"})
    void removesIntegerDelayAndKeepsThePhaseOfAnEcho(int w, int h, boolean centered) {
        // Analytic log of A(1 + q exp(-i omega)) by a convergent power series.
        // A is complex. Each power is an impulse at a multiple of the echo lag.
        int dx = w == 1 ? 0 : 2, dy = h == 1 ? 0 : -1;
        int sx = w == 1 ? 0 : -2, sy = h == 1 ? 0 : 2;
        int dc = index(0,0,w,h,centered);
        int start = index(sx,sy,w,h,centered), echo = index(sx+dx, sy+dy,w,h,centered);
        double[] real = new double[w*h], imag = new double[w*h];
        real[start] = 3; imag[start] = 4;
        real[echo] = .75; imag[echo] = 1;
        Function src = h > 1 ? image(real,imag,w,h,centered)
                : FunctionFactory.createFunction1D(real.clone(),imag.clone(),centered,"echo");
        double[] r = new double[w*h], j = new double[w*h];
        r[dc] = Math.log(5);
        j[dc] = Math.atan2(4,3);
        for (int n = 1; n <= 32; n++) {
            r[index(n*dx,n*dy,w,h,centered)] -= Math.pow(-.25,n)/n;
        }
        var op = new CepstrumOp(null);
        op.setMode(Mode.COMPLEX);
        Function result = op.create(src);
        assertEquals(centered, result.isZeroCentered());
        assertArrayEquals(r,result.getReal(),1e-11);
        assertArrayEquals(j,result.getImaginary(),1e-11);
        assertArrayEquals(real,src.getReal());
        assertArrayEquals(imag,src.getImaginary());

        op.setSelected(true);
        var recovered = op.create(result);
        double[] shifted = new double[w*h], shiftedImag = new double[w*h];
        shifted[dc] = 3; shiftedImag[dc] = 4;
        shifted[index(dx,dy,w,h,centered)] = .75;
        shiftedImag[index(dx,dy,w,h,centered)] = 1;
        assertArrayEquals(shifted,recovered.getReal(),1e-10);
        assertArrayEquals(shiftedImag,recovered.getImaginary(),1e-10);
    }

    @Test void legacyAndFloorDifferOnlyBelowTheThreshold() {
        var source = FunctionFactory.createFunction1D(new double[]{1e-30,0,0,0}, new double[4],false,"small");
        var op = new CepstrumOp(null);
        assertEquals(Math.log(1e-10),op.create(source).getReal()[0],1e-12);
        op.setMode(Mode.LEGACY);
        assertEquals(Math.log(1e-30),op.create(source).getReal()[0],1e-12);
    }

    @Test void changeModeAndReopenBothForwardAndInverse() throws Exception {
        var op = new CepstrumOp(null);
        var count = new AtomicInteger();
        GUIEventListener listener = e -> count.incrementAndGet();
        SwingUtilities.invokeAndWait(() -> {
            var panel = op.getOptionsInterface();
            var events = new GUIEventBroadcaster();
            events.addGUIEventListener(listener);
            panel.setBroadCaster(events);
            var combo = (JComboBox<?>) panel.getComponent(1);
            var toggle = (JCheckBox) panel.getComponent(2);
            assertSame(combo, ((JLabel)panel.getComponent(0)).getLabelFor());
            assertEquals(Mode.MAGNITUDE,combo.getSelectedItem());
            combo.setSelectedIndex(1);
            toggle.doClick(0);
            assertFalse(combo.isEnabled());
            assertTrue(op.isSelected());
            toggle.doClick(0);
            assertTrue(combo.isEnabled());
        });
        assertEquals(3,count.get());
        assertEquals(Mode.COMPLEX,op.getMode());
        assertFalse(op.isSelected());
        var src = image(new double[]{1,0,0,0,0,0}, new double[]{1,0,0,0,0,0},3,2,true);
        var file = temp.resolve("mode.ssproj").toFile();
        for (boolean inverse : new boolean[]{false,true}) {
            op.setSelected(inverse);
            var root = unary(src,op);
            ProjectIO.output(file,root).save();
            var copy = (OperatorSystem)ProjectIO.open(file).getLast();
            var step = (CepstrumOp)copy.getOpList().getFirst();
            assertEquals(Mode.COMPLEX, step.getMode());
            assertEquals(inverse,step.isSelected());
            assertArrayEquals(root.getFunction().getReal(),copy.getFunction().getReal());
            assertArrayEquals(root.getFunction().getImaginary(),copy.getFunction().getImaginary());
        }
    }
}
