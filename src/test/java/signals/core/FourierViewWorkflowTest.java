package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.lang.reflect.Field;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.functionterm.DataFunctionTerm2D;
import signals.functionterm.GaussianNoiseFunctionTerm2D;
import signals.gui.Borders;
import signals.gui.ParameterEditor;
import signals.gui.datagenerator.EditNoiseFunctionTerm2DPanel;
import signals.gui.datagenerator.OperatorSystemToolBar2D;
import signals.io.ComplexIO;
import signals.operation.FourierTransformOp;
import signals.operation.ScaleOp;
import signals.gui.datagenerator.EditImageFunctionTermPanel;
import signals.gui.datagenerator.ReImFunction1DToolBar;
import signals.gui.datagenerator.ReImFunction2DToolBar;
import signals.gui.plot.DisplayCursorPanel;
import signals.gui.plot.Function1DOverviewPanel;
import signals.gui.plot.Function2DOverviewPanel;
import signals.gui.plot.PlotGraphic;
import signals.gui.plot.ImageCursorPanel;
import signals.gui.plot.ImageDisplayPanel;
import signals.operation.SquaredMagnitudeOp;

/** Ordinary channel edits must reach both the FFT view and an existing operation chain. */
class FourierViewWorkflowTest extends MathAuditSupport {
    private Borders borders;
    private DataGeneratorCollections generators;
    @BeforeEach void setupEditorServices() {
        borders=Core.get().borders; generators=Core.get().dataGeneratorCollections;
        Core.get().borders=new Borders(); Core.get().dataGeneratorCollections=new DataGeneratorCollections();
    }
    @AfterEach void restoreEditorServices() {
        Core.get().borders=borders; Core.get().dataGeneratorCollections=generators;
    }

    @ParameterizedTest
    @CsvSource({"128,64,true", "64,128,true", "128,64,false", "64,128,false",
            "95,63,true", "95,64,false", "64,95,true", "63,95,false"})
    void channelEditsAndViewRevisitsKeepFourierCoefficientsAndLinkedIntensityCurrent(
            int width,int height,boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] originalReal=new double[width*height],originalImag=new double[width*height];
            for(int row=0;row<height;row++) for(int col=0;col<width;col++) {
                double angle=2*Math.PI*(2.0*x(col,width,centered)/width+3.0*y(row,height,centered)/height);
                originalReal[row*width+col]=.25+.8*Math.cos(angle)-.2*Math.sin(angle);
                originalImag[row*width+col]=-.5+.7*Math.sin(angle)+.3*Math.cos(angle);
            }
            Function2D source=image(originalReal,originalImag,width,height,centered);
            OperatorSystem2D intensity=unary(source,(SquaredMagnitudeOp)new SquaredMagnitudeOp().getDefaultInstance());
            intensity.getFunction().getReal(); // Materialize the linked result before any edits.
            Toolbar toolbar=new Toolbar(source);
            try {
                double[][] edits={{1,1},{2,1},{2,-.75}};
                for(int step=0;step<edits.length;step++) {
                    double a=edits[step][0],b=edits[step][1];
                    if(step>0) {
                        press(toolbar,step==1?"Edit Real Part":"Edit Imaginary Part");
                        EditImageFunctionTermPanel editor=find((Container)toolbar.visible(),EditImageFunctionTermPanel.class);
                        assertNotNull(editor); editor.setAmplitude(step==1?a:b); // Writes the actual parameter text field.
                        assertTrue(toolbar.refreshes>0,"The real toolbar must receive and publish the edit event");
                    }
                    double[] real=originalReal.clone(),imag=originalImag.clone();
                    for(int i=0;i<real.length;i++) { real[i]*=a; imag[i]*=b; }
                    assertImage(source,real,imag,width,height,centered);
                    Function result=intensity.getFunction();
                    for(int i=0;i<real.length;i++) {
                        assertEquals(real[i]*real[i]+imag[i]*imag[i],result.getReal()[i],1e-10,"linked intensity");
                        assertEquals(0,result.getImaginary()[i],0);
                    }
                    press(toolbar,"FFT");
                    double[] spectrumReal=new double[real.length],spectrumImag=new double[real.length];
                    double scale=Math.sqrt(width*height);
                    int dc=index(0,0,width,height,centered);
                    int positive=index(2,3,width,height,centered),negative=index(-2,-3,width,height,centered);
                    // Closed-form coefficients of cos/sin modes under the view's unitary forward FFT.
                    spectrumReal[dc]=.25*a*scale; spectrumImag[dc]=-.5*b*scale;
                    spectrumReal[positive]=(.4*a+.35*b)*scale; spectrumImag[positive]=(.1*a+.15*b)*scale;
                    spectrumReal[negative]=(.4*a-.35*b)*scale; spectrumImag[negative]=(-.1*a+.15*b)*scale;
                    assertOverview(toolbar.visible(),spectrumReal,spectrumImag);
                    press(toolbar,"Plot"); assertOverview(toolbar.visible(),real,imag);
                    press(toolbar,"FFT"); assertOverview(toolbar.visible(),spectrumReal,spectrumImag);
                }
            } finally { toolbar.close(); }
        });
    }

    private static void assertOverview(Component view,double[] real,double[] imag) {
        assertInstanceOf(Function2DOverviewPanel.class,view);
        DisplayCursorPanel[] panels=field(view,"plots");
        for(int channel=0;channel<4;channel++) {
            Object graphic=field(panels[channel],"graphic");
            double[] actual=field(graphic,"data"); assertEquals(real.length,actual.length);
            for(int i=0;i<real.length;i++) {
                double expected;
                if(channel==0) expected=real[i];
                else if(channel==1) expected=imag[i];
                else if(channel==2) expected=Math.hypot(real[i],imag[i]);
                else { expected=Math.atan2(imag[i],real[i]); if(expected==Math.PI) expected=-Math.PI; }
                assertEquals(expected,actual[i],1e-8,"visible channel "+channel+" sample "+i);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"95,true", "95,false", "96,true", "96,false"})
    void oneDimensionalFftPlotKeepsEveryFrequencyAndPhaseOnRevisit(int n, boolean centered) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            double[] impulse = new double[n], imaginary = new double[n];
            impulse[index(1, 0, n, 1, centered)] = 1;
            SignalToolbar toolbar = new SignalToolbar(FunctionFactory.createFunction1D(impulse, imaginary, centered, "delay"));
            try {
                for (int visit = 0; visit < 2; visit++) {
                    press(toolbar, "FFT");
                    assertInstanceOf(Function1DOverviewPanel.class, toolbar.visible());
                    DisplayCursorPanel[] plots = field(toolbar.visible(), "plots");
                    for (int channel = 0; channel < 4; channel++) {
                        PlotGraphic graphic = field(plots[channel], "graphic");
                        var data = graphic.getDataSequences().getFirst();
                        assertEquals(n, data.getYData().length);
                        for (int k = 0; k < n; k++) {
                            int frequency = x(k, n, centered);
                            assertEquals(frequency, data.getXData()[k]);
                            double phase = -2 * Math.PI * frequency / n;
                            double value = data.getYData()[k];
                            switch (channel) {
                                case 0 -> assertEquals(Math.cos(phase) / Math.sqrt(n), value, 1e-11);
                                case 1 -> assertEquals(Math.sin(phase) / Math.sqrt(n), value, 1e-11);
                                case 2 -> assertEquals(1 / Math.sqrt(n), value, 1e-11);
                                // ±π are the same phase at Nyquist.
                                case 3 -> assertEquals(0, Math.IEEEremainder(value - phase, 2 * Math.PI), 1e-11);
                            }
                        }
                    }
                    press(toolbar, "Plot");
                    DisplayCursorPanel[] plotsAfter = field(toolbar.visible(), "plots");
                    PlotGraphic real = field(plotsAfter[0], "graphic");
                    assertArrayEquals(impulse, real.getDataSequences().getFirst().getYData());
                }
            } finally { toolbar.close(); }
        });
    }


    @ParameterizedTest
    @CsvSource({"1024,512,true,-4,7", "512,256,false,0,0", "255,511,true,0,0", "255,511,false,-4,7",
            "511,255,true,3,-2", "512,256,true,1,0", "512,256,true,-256,-128", "256,256,false,2,-9",
            "95,63,true,4,3", "513,1,true,1,0", "1,513,false,0,-1", "95,1,true,4,0", "1,95,false,0,7"})
    void visibleToneAndCursorAgreeAfterResizing(int w, int h, boolean centered, int fx, int fy) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var source = tone(w, h, centered, fx, fy);
            var bar = new Toolbar(source);
            try {
                press(bar, "FFT");
                var view = (Function2DOverviewPanel)bar.visible();
                double amplitude = Math.sqrt(w * h);
                int position = index(fx, fy, w, h, centered);
                DisplayCursorPanel[] plots = field(view, "plots");
                var thumb = (ImageCursorPanel)plots[2];
                for (int[] size : new int[][]{{620, 510}, {575, 485}, {800, 600}}) {
                    resize(view, size[0], size[1]);
                    for (var plot : plots) {
                        Object graphic = field(plot, "graphic");
                        fullyVisible(field(graphic, "key"));
                        fullyVisible(field(graphic, "imageAxesPanel"));
                    }
                    brightPixel(thumb, position, w, h, centered);
                }
                thumb.getActionMap().get("expand").actionPerformed(new java.awt.event.ActionEvent(thumb, 0, ""));
                ImageCursorPanel large = field(view, "largePlotPanel");
                resize(view, 620, 510);
                Point pixel = brightPixel(large, position, w, h, centered);
                JPanel toolbar = field(large, "toolBar");
                ((JButton)toolbar.getComponent(0)).doClick(0);
                selectBin(large, pixel, position, w, h, centered, amplitude);

                large.shutOffCursorMode();
                large.setSquaredMagnitude(true);
                large.setLogMagnitude(true);
                resize(view, 575, 485);
                pixel = brightPixel(large, position, w, h, centered);
                ((JButton)toolbar.getComponent(0)).doClick(0);
                selectBin(large, pixel, position, w, h, centered, Math.log10(w * h));
                if (w > 1) {
                    boolean canMoveRight = position % w + 1 < w;
                    ((JButton)toolbar.getComponent(canMoveRight ? 2 : 1)).doClick(0);
                    int moved = (centered ? Math.max(w, h) / 2 - w / 2 : 0)
                            + position % w + (canMoveRight ? 1 : -1);
                    assertEquals(moved, (int)field(large, "cursorIndexX"), "arrows still move one raw bin");
                    selectBin(large, pixel, position, w, h, centered, Math.log10(w * h));
                }
                press(bar, "FFT");
                assertSame(view, bar.visible());
                assertTrue(large.isSquaredMagnitude());
                assertTrue(large.isLogMagnitude());
                Function fft = field(view, "function");
                assertEquals(amplitude, fft.getMagnitude()[position], 1e-8);
                assertEquals(0, fft.getImaginary()[position], 1e-8);
            } finally { bar.close(); }
        });
    }

    private static Function2D tone(int w, int h, boolean centered, int fx, int fy) {
        double[] re = new double[w*h], im = new double[w*h];
        for (int row = 0; row < h; row++) for (int col = 0; col < w; col++) {
            double angle = 2 * Math.PI * ((double)fx * x(col, w, centered) / w
                    + (double)fy * y(row, h, centered) / h);
            re[row*w+col] = Math.cos(angle);
            im[row*w+col] = Math.sin(angle);
        }
        return image(re, im, w, h, centered);
    }

    private static void resize(Function2DOverviewPanel view, int width, int height) {
        view.setSize(width, height);
        view.sizeChanged();
        layout(view);
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (var child : parent.getComponents()) if (child instanceof Container nested) layout(nested);
    }

    private static void fullyVisible(JComponent component) {
        assertTrue(component.getWidth() > 0 && component.getHeight() > 0);
        assertEquals(component.getSize(), component.getVisibleRect().getSize());
    }

    private static Point brightPixel(ImageCursorPanel plot, int index, int w, int h, boolean centered) {
        JPanel canvas = field(field(plot, "graphic"), "imageAxesPanel");
        int side = canvas.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        var pixels = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = pixels.createGraphics();
        try { canvas.paint(g); } finally { g.dispose(); }
        // Fit the original coordinates into the painted square. Allow a pixel for rounded margins.
        double scale = (double)side / Math.max(w, h);
        double x = (index % w + .5) * scale + (centered ? (side - w * scale) / 2 : 0) - .5;
        double y = (index / w + .5) * scale + (side - h * scale) / (centered ? 2 : 1) - .5;
        Point chosen = null;
        for (int row = 0; row < side; row++) for (int col = 0; col < side; col++) {
            if ((pixels.getRGB(col, row) & 0xfefefe) != 0xfefefe) continue;
            if (chosen == null || Point.distance(col, row, x, y) < chosen.distance(x, y))
                chosen = new Point(col, row);
        }
        assertNotNull(chosen, "FFT magnitude painted no bright peak");
        assertTrue(chosen.distance(x, y) <= 1.5, "peak at " + chosen + " expected near " + x + "," + y);
        return chosen;
    }

    private static void selectBin(ImageCursorPanel plot, Point point, int index, int w, int h,
                                  boolean centered, double expected) {
        Object graphic = field(plot, "graphic");
        JPanel canvas = field(graphic, "imageAxesPanel");
        for (int event : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
            canvas.dispatchEvent(new MouseEvent(canvas, event, System.currentTimeMillis(), 0,
                    point.x, point.y, 1, false, MouseEvent.BUTTON1));
        }
        int x = x(index % w, w, centered), y = y(index / w, h, centered);
        int origin = centered ? Math.max(w, h) / 2 : 0;
        assertEquals(x, (int)field(plot, "cursorIndexX") - origin);
        assertEquals(y, (int)field(plot, "cursorIndexY") - origin);
        double[] data = field(graphic, "data");
        assertEquals(w * h, data.length);
        assertEquals(expected, data[index], 1e-8);
        JLabel label = field(plot, "label");
        SourceData2D shown = field(plot, "sourceData");
        boolean phase = shown.getPart() == Constants.Part.PHASE;
        String value = phase ? StringConversions.parameter(data[index] / Math.PI) + "π"
                : StringConversions.parameter(data[index]);
        assertTrue(label.getToolTipText().endsWith("(" + (double)x + ", " + (double)y + " ): " + value), label.getToolTipText());
    }



    @Test void oneScreenPixelReportsTheStrongerBinAndArrowsStillReachItsNeighbor() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int w = 1024, h = 128;
            var unit = tone(w, h, true, 1, 0);
            var real = unit.getReal().clone();
            var imaginary = unit.getImaginary().clone();
            for (int i = 0; i < real.length; i++) {
                real[i] = 1 + 2 * real[i];
                imaginary[i] *= 2;
            }
            var bar = new Toolbar(image(real, imaginary, w, h, true));
            try {
                press(bar, "FFT");
                Function2DOverviewPanel view = (Function2DOverviewPanel)bar.visible();
                DisplayCursorPanel[] plots = field(view, "plots");
                plots[2].getActionMap().get("expand").actionPerformed(new java.awt.event.ActionEvent(plots[2], 0, ""));
                resize(view, 800, 600);
                ImageCursorPanel large = field(view, "largePlotPanel");
                int stronger = index(1, 0, w, h, true);
                var pixel = brightPixel(large, stronger, w, h, true);
                JPanel toolbar = field(large, "toolBar");
                ((JButton)toolbar.getComponent(0)).doClick(0);
                selectBin(large, pixel, stronger, w, h, true, 2 * Math.sqrt(w * h));
                ((JButton)toolbar.getComponent(1)).doClick(0);
                assertEquals(w / 2, (int)field(large, "cursorIndexX"));
                JLabel label = field(large, "label");
                assertTrue(label.getText().contains("(0.0, 0.0"), label.getText());
                Object graphic = field(large, "graphic");
                double[] samples = field(graphic, "data");
                assertEquals(Math.sqrt(w * h), samples[stronger - 1], 1e-8);
                // Refit the same image with a custom grayscale range and an active cursor.
                ImageDisplayPanel display = (ImageDisplayPanel)graphic;
                ParameterEditor max = field(display, "maxEditor");
                max.setText("2048");
                resize(view, 575, 485);
                signals.gui.plot.ImageDisplayMath math = field(display, "imageMath");
                assertEquals(2048, math.getMaxValue());
                JPanel canvas = field(display, "imageAxesPanel");
                int side = canvas.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
                int rows = side * h / w;
                var center = new Point((int)(side * (.5 + 1.5 / w)),
                        (side - rows) / 2 + (int)(rows * (.5 - .5 / h)));
                var painted = math.getScaledImage().getData();
                double amplitude = 2 * Math.sqrt(w * h);
                assertEquals(255 * amplitude / 2048, painted.getSample(center.x, center.y, 0), 1.1);
                selectBin(large, center, stronger, w, h, true, amplitude);
                bar.close();
                assertNull(field(display, "peaks"));
                assertNull(field(display, "spectrum"));
                assertNull(field(display, "data"));
            } finally { if (bar.visible() != null) bar.close(); }
        });
    }


    @ParameterizedTest
    @CsvSource({"5,0,1,0,0,-5,0,0", "0,5,1,0,5,0,0,0", "5,0,1,1,0,-5,1,1", "5,0,1,0,0,-6,1,0",
            "-3,4,1,0,5,0,0,0"})
    void allFourPanelsUseOneBinEvenWhenTheComponentsTie(double a, double b, int x2, int y2,
            double c, double d, int xPeak, int yPeak) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Both bins occupy the same pixel at these two display resolutions.
            int w = 1024, h = 128;
            double[] real = new double[w*h], imaginary = new double[w*h];
            int first = index(0, 0, w, h, true), second = index(x2, y2, w, h, true);
            real[first] = a; imaginary[first] = b;
            real[second] = c; imaginary[second] = d;
            real[0] = -2; imaginary[0] = -2;
            var source = image(real, imaginary, w, h, true);
            var view = new Function2DOverviewPanel(source, source, true);
            int winner = index(xPeak, yPeak, w, h, true);
            try {
                resize(view, 800, 600);
                DisplayCursorPanel[] plots = field(view, "plots");
                ImageCursorPanel large = field(view, "largePlotPanel");
                for (int part = 0; part < 4; part++) {
                    double value = component(part, real[winner], imaginary[winner]);
                    double min = Math.min(Math.min(0, component(part, -2, -2)),
                            Math.min(component(part, a, b), component(part, c, d)));
                    double max = Math.max(Math.max(0, component(part, -2, -2)),
                            Math.max(component(part, a, b), component(part, c, d)));
                    double gray = 255 * (value - min) / (max - min);
                    paintedCenter((ImageCursorPanel)plots[part], gray);
                    plots[part].getActionMap().get("expand").actionPerformed(new java.awt.event.ActionEvent(plots[part], 0, ""));
                    resize(view, 800, 600);
                    Point point = paintedCenter(large, gray);
                    JPanel toolbar = field(large, "toolBar");
                    ((JButton)toolbar.getComponent(0)).doClick(0);
                    selectBin(large, point, winner, w, h, true, value);
                    if (part == 3) {
                        large.setPhaseUnwrapped(true);
                        double[] unwrapped = field(field(large, "graphic"), "data");
                        assertEquals(0, Math.IEEEremainder(unwrapped[winner] - value, 2 * Math.PI), 1e-10);
                        selectBin(large, point, winner, w, h, true, unwrapped[winner]);
                    }
                    view.updatePlots();
                }
                resize(view, 800, 445);
                Object mapping = field(field(plots[0], "graphic"), "peaks");
                assertNotNull(mapping);
                for (int i = 1; i < 4; i++) assertSame(mapping, field(field(plots[i], "graphic"), "peaks"));
            } finally { view.deconstruct(); }
        });
    }

    private static double component(int channel, double a, double b) {
        return switch (channel) {
            case 0 -> a;
            case 1 -> b;
            case 2 -> Math.hypot(a, b);
            default -> Math.atan2(b, a);
        };
    }

    private static Point paintedCenter(ImageCursorPanel panel, double expected) {
        JPanel canvas = field(field(panel, "graphic"), "imageAxesPanel");
        int side = canvas.getWidth() - ImageDisplayPanel.AXIS_BAR_WIDTH;
        var pixels = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = pixels.createGraphics();
        try { canvas.paint(g); } finally { g.dispose(); }
        var center = new Point(side / 2, (side - 1) / 2);
        assertEquals(expected, pixels.getRGB(center.x, center.y) & 255, 1.1);
        return center;
    }

    @Test void linkedAndReopenedFftShowTheSameBinAndExportTheRawSpectrum(@TempDir Path dir) throws Exception {
        int w = 512, h = 256;
        var source = tone(w, h, true, 3, -2);
        var fft = unary(source, new FourierTransformOp(new ParameterBlock()));
        var project = dir.resolve("tone.ssproj").toFile();
        ProjectIO.output(project, fft).save();
        var reopened = (OperatorSystem2D)ProjectIO.open(project).getLast();
        int bin = index(3, -2, w, h, true);
        for (var system : new OperatorSystem2D[]{fft, reopened}) {
            Function2D raw = (Function2D)system.getInputList().getFirst();
            SwingUtilities.invokeAndWait(() -> {
                var direct = new Toolbar(raw);
                var result = new ResultToolbar(system);
                try {
                    press(direct, "FFT");
                    press(result, "Plot of Result");
                    var view = result.visible();
                    var overview = (Function2DOverviewPanel)direct.visible();
                    assertEquals(visiblePeak(overview, bin, w, h), visiblePeak(view, bin, w, h));
                    Function shown = field(view, "function");
                    assertSame(system.getFunction(), shown);
                    assertEquals(Math.sqrt(w*h), shown.getMagnitude()[bin], 1e-8);
                    DisplayCursorPanel[] plots = field(view, "plots");
                    plots[2].setSquaredMagnitude(true);
                    press(result, "Plot of Result");
                    assertSame(view, result.visible());
                    assertTrue(plots[2].isSquaredMagnitude());

                    var term = (DataFunctionTerm2D)raw.getPartA().getTermsList().getFirst();
                    term.setAmplitude(3);
                    raw.setPartA(raw.getPartA());
                    press(result, "Plot of Result");
                    assertNotSame(view, result.visible());
                    assertEquals(2 * Math.sqrt(w*h), system.getFunction().getReal()[bin], 1e-8);
                    press(result, "FFT of Result");
                    var transformedAgain = result.visible();
                    press(result, "FFT of Result");
                    assertSame(transformedAgain, result.visible());
                    raw.setDescriptor("updated tone");
                    press(result, "FFT of Result");
                    assertNotSame(transformedAgain, result.visible());
                    Function relabeled = field(result.visible(), "function");
                    assertTrue(relabeled.getCompactDescriptor().contains("updated tone"));
                } finally { result.close(); direct.close(); }
            });
            var samples = dir.resolve(system == fft ? "spectrum.txt" : "reopened.txt").toFile();
            var output = system.getFunction();
            ComplexIO.write(samples, output);
            var restored = (Function2D)ComplexIO.read(samples);
            assertEquals(w, restored.getDimensionX());
            assertEquals(h, restored.getDimensionY());
            assertTrue(restored.isZeroCentered());
            assertArrayEquals(output.getReal(), restored.getReal());
            assertArrayEquals(output.getImaginary(), restored.getImaginary());
            assertEquals(2 * Math.sqrt(w * h), restored.getReal()[bin], 1e-8);
        }
    }

    private static Point visiblePeak(Function2DOverviewPanel view, int index, int w, int h) {
        resize(view, 620, 510);
        DisplayCursorPanel[] plots = field(view, "plots");
        return brightPixel((ImageCursorPanel)plots[2], index, w, h, true);
    }

    @Test void onlyATerminalForwardFftUsesTheSpectrumMapping() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var raw = tone(95, 63, false, 3, 2);
            // A name alone must never select a different imaging convention.
            raw.setDescriptor("FFT [Divide by √5985](source)");
            var plot = new Toolbar(raw);
            try {
                press(plot, "Plot");
                DisplayCursorPanel[] plots = field(plot.visible(), "plots");
                assertNull(field(field(plots[0], "graphic"), "peaks"));
            } finally { plot.close(); }
            for (boolean outerFft : new boolean[]{true, false}) for (boolean inverse : new boolean[]{true, false}) {
                var fft = new FourierTransformOp(new ParameterBlock());
                fft.setInverse(inverse);
                var scale = new ScaleOp(new ParameterBlock());
                var operations = new ArrayList<Operation>(outerFft ? List.of(fft, scale) : List.of(scale, fft));
                int[] rule = {operations.getFirst().getPriority(), CombineOpsRule.LEFT_PAREN,
                        operations.getLast().getPriority(), CombineOpsRule.FUNCTION, CombineOpsRule.RIGHT_PAREN};
                var system = new OperatorSystem2D(new CombineOpsRule(rule, operations), new ArrayList<>(List.of(raw)), operations);
                var result = new ResultToolbar(system);
                try {
                    press(result, "Plot of Result");
                    DisplayCursorPanel[] panels = field(result.visible(), "plots");
                    for (var panel : panels) {
                        Object graphic = field(panel, "graphic");
                        assertEquals(outerFft && !inverse, field(graphic, "peaks") != null);
                    }
                } finally { result.close(); }
            }
        });
    }

    @Test void repeatedClicksRespectDistinctSourcesWithAMatchingRevision() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var first = tone(95, 63, true, 3, 2);
            var second = tone(95, 63, true, -3, 0);
            second.ID = first.getID();
            var bar = new Toolbar(first);
            try {
                press(bar, "FFT");
                Component old = bar.visible();
                bar.replace(second);
                press(bar, "FFT");
                assertNotSame(old, bar.visible());
                Function next = field(bar.visible(), "function");
                assertEquals(Math.sqrt(95*63), next.getReal()[index(-3, 0, 95, 63, true)], 1e-8);
                press(bar, "Plot");
                Component original = bar.visible();
                press(bar, "Plot");
                assertSame(original, bar.visible());
                assertSame(second, field(original, "function"));
                second.setZeroCentered(false);
                press(bar, "Plot");
                assertNotSame(original, bar.visible());
                assertFalse(((Function)field(bar.visible(), "function")).isZeroCentered());
            } finally { bar.close(); }
        });
    }

    @Test void seedChangesAndReplayReachTheFft() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var noise = (GaussianNoiseFunctionTerm2D)new GaussianNoiseFunctionTerm2D().getDefaultInstance();
            var other = (GaussianNoiseFunctionTerm2D)new GaussianNoiseFunctionTerm2D().getDefaultInstance();
            other.getFunctionTerm1D().setSeed(23);
            var input = new RealImagFunction2D(
                    new FunctionPart2D(new ArrayList<>(List.of(noise)), CombineTermsRule.getDefaultRule()),
                    new FunctionPart2D(new ArrayList<>(List.of(other)), CombineTermsRule.getDefaultRule()),
                    "noise", 95, 64, true);
            var bar = new Toolbar(input);
            try {
                double[] original = null;
                for (int seed : new int[]{31, 17, 31}) {
                    press(bar, "Edit Real Part");
                    var editor = find((Container)bar.visible(), EditNoiseFunctionTerm2DPanel.class);
                    var control = seedField(editor);
                    assertNotNull(control);
                    control.setText(Integer.toString(seed));
                    press(bar, "FFT");
                    var view = bar.visible();
                    press(bar, "FFT");
                    assertSame(view, bar.visible());
                    Function fft = field(view, "function");
                    assertEquals(Arrays.stream(input.getReal()).sum() / Math.sqrt(95 * 64), fft.getReal()[index(0, 0, 95, 64, true)], 1e-8);
                    if (original == null) original = fft.getMagnitude().clone();
                    else assertEquals(seed == 31, Arrays.equals(original, fft.getMagnitude()));
                }
            } finally { bar.close(); }
        });
    }

    private static ParameterEditor seedField(Container parent) {
        for (var child : parent.getComponents()) {
            if (child instanceof JLabel label && label.getText().startsWith("Seed")
                    && label.getLabelFor() instanceof ParameterEditor field) return field;
            if (child instanceof Container nested) {
                var found = seedField(nested);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static class ResultToolbar extends OperatorSystemToolBar2D {
        ResultToolbar(OperatorSystem system) { super(system); }
        @Override public void setContent(Component c, String tab) {
            if (content instanceof Deconstructable previous) previous.deconstruct();
            content = c; openTab = tab; setShowableState(tab);
        }
        Function2DOverviewPanel visible() { return (Function2DOverviewPanel)content; }
        void close() { if (content instanceof Deconstructable previous) previous.deconstruct(); deconstruct(); }
    }

    private static void press(Container toolbar,String text) {
        for(Component c:toolbar.getComponents()) if(c instanceof JToggleButton button && text.equals(button.getText())) {
            button.doClick(0); return;
        }
        fail("Missing toolbar button "+text);
    }

    private static <T> T find(Container parent,Class<T> type) {
        if(type.isInstance(parent)) return type.cast(parent);
        for(Component c:parent.getComponents()) if(c instanceof Container container) {
            T result=find(container,type); if(result!=null) return result;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object owner,String name) {
        for(Class<?> type=owner.getClass();type!=null;type=type.getSuperclass()) {
            try { Field field=type.getDeclaredField(name); field.setAccessible(true); return (T)field.get(owner); }
            catch(NoSuchFieldException missing) { /* Read superclass fields too. */ }
            catch(IllegalAccessException failure) { throw new AssertionError(failure); }
        }
        throw new AssertionError("Missing field "+name);
    }

    /** Only supplies the JFrame destination and library repaint; all math, events and views are real. */
    private static class SignalToolbar extends ReImFunction1DToolBar {
        SignalToolbar(Function source) { super(source); }
        @Override public void setContent(Component c,String tab) {
            if(content instanceof Deconstructable previous) previous.deconstruct();
            content=c; openTab=tab; setShowableState(tab);
        }
        Component visible() { return content; }
        void close() { if(content instanceof Deconstructable previous) previous.deconstruct(); deconstruct(); }
    }

    private static class Toolbar extends ReImFunction2DToolBar {
        int refreshes;
        Toolbar(Function source) { super(source); }
        void replace(Function source) { function = source; }
        @Override public void setContent(Component c,String tab) {
            if(content instanceof Deconstructable previous) previous.deconstruct();
            content=c; openTab=tab; setShowableState(tab);
        }
        @Override protected void refreshLibrary() { refreshes++; }
        Component visible() { return content; }
        void close() { if(content instanceof Deconstructable previous) previous.deconstruct(); deconstruct(); }
    }
}
