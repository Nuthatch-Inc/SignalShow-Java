package signals.core;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import signals.operation.Histogram;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.ParameterEditor;
import signals.gui.plot.HistogramCursorPanel;
import signals.gui.plot.PlotGraphic;

class HistogramViewWorkflowTest {
  private DisplayOptions display;
  private FunctionCreationOptions creation;
  private Colors colors;
  private Borders borders;
  @BeforeEach void setUp() {
    Core c=Core.get(); display=c.displayOptions; creation=c.functionCreationOptions; colors=c.colors; borders=c.borders;
    c.displayOptions=new DisplayOptions(); c.functionCreationOptions=new FunctionCreationOptions(); c.colors=new Colors(); c.borders=new Borders();
  }
  @AfterEach void tearDown() {
    Core c=Core.get(); c.displayOptions=display; c.functionCreationOptions=creation; c.colors=colors; c.borders=borders;
  }

  @Test void changingBinCountKeepsTheBaselineAndLastBarVisible() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      HistogramCursorPanel panel=new HistogramCursorPanel(new Dimension(800,450));
      panel.showToolBar();
      panel.setPlot(image(false));
      PlotGraphic plot=find(panel,PlotGraphic.class);
      plot.setSize(800,450);
      for (int bins : new int[] {30,16,40}) {
        find(panel,ParameterEditor.class).setText(Integer.toString(bins));
        var graphics=new BufferedImage(800,450,BufferedImage.TYPE_INT_RGB).createGraphics();
        try { plot.paint(graphics); } finally { graphics.dispose(); }
        assertTrue(plot.getYExtrema()[0] < 0, "Histogram baseline must be inside the plot");
        assertTrue(plot.getXExtrema()[1] >= 1 - 1e-12, "The entire final bin must fit: " + plot.getXExtrema()[1]);
        // Zero's position plus the 20-pixel tick label must fit in the actual component.
        double[] y=plot.getYExtrema();
        double baseline=20+409*y[1]/(y[1]-y[0]);
        assertTrue(baseline+20 < 450, "Leave room below zero for tick labels");
        assertEquals(2,panel.getNumberPlots());
        for (PlotGraphic.DataSequence sequence : plot.getDataSequences()) {
          assertEquals(bins,sequence.getYData().length);
          assertEquals(8192,Arrays.stream(sequence.getYData()).sum());
        }
      }
    });
  }

  @Test void nonnegativeImaginaryDataRetainsItsHistogram() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      HistogramCursorPanel panel=new HistogramCursorPanel(new Dimension(800,450));
      panel.setPlot(image(true));
      assertEquals(2,panel.getNumberPlots(),"A channel containing both zero and nonzero values is present");
    });
  }

  @Test void purelyRealDataStillShowsOneHistogram() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      Function function=image(false);
      Function real=FunctionFactory.createFunction2D(function.getReal(),new double[8192],true,"real image",128,64);
      HistogramCursorPanel panel=new HistogramCursorPanel(new Dimension(800,450));
      panel.setPlot(real);
      assertEquals(1,panel.getNumberPlots());
    });
  }

  @Test void usePopulationDeviationsIncludingSingleSamples() {
    var real = Histogram.statistics(new double[]{1,3});
    var imaginary = Histogram.statistics(new double[]{-2,2});
    assertEquals(2, real.mean());
    assertEquals(1, real.deviation());
    assertEquals(0, imaginary.mean());
    assertEquals(2, imaginary.deviation());
    assertEquals(0, Histogram.statistics(new double[]{-2}).deviation());
  }

  @Test void aRoundedMeanDoesNotIncreaseTheSpread() {
    double base = 0x1p53;
    assertEquals(1, Histogram.statistics(new double[]{base, base + 2}).deviation());
    assertEquals(1e-200, Histogram.statistics(new double[]{-1e-200,1e-200}).deviation(), 1e-215);
    assertEquals(1e200, Histogram.statistics(new double[]{-1e200,1e200}).deviation(), 1e185);
  }

  @Test void everyHistogramEdgeBelongsToTheBarOnItsRight() {
    double[] edges = Histogram.binIndices(10, 0, 1);
    assertArrayEquals(new double[]{0,.1,.2,.3,.4,.5,.6,.7,.8,.9}, edges);
    for (int i=1; i<edges.length; i++) {
      var input = new double[]{Math.nextDown(edges[i]), edges[i], Math.nextUp(edges[i])};
      var expected = new double[10];
      expected[i-1] = 1;
      expected[i] = 2;
      assertArrayEquals(new int[]{i-1,i,i}, Histogram.binTag(input, 10, 0, 1));
      assertArrayEquals(expected, Histogram.histogram(input, 10, 0, 1));
    }
  }

  @Test void aFiniteValueRangeCanExceedDoubleMax() {
    var samples = new double[]{-1e308,-5e307,0,5e307,1e308};
    assertArrayEquals(new double[]{-1e308,-5e307,0,5e307}, Histogram.binIndices(4, -1e308, 1e308));
    assertArrayEquals(new double[]{1,1,1,2}, Histogram.histogram(samples, 4, -1e308, 1e308));
    assertArrayEquals(new int[]{0,1,2,3,3}, Histogram.binTag(samples, 4, -1e308, 1e308));
  }

  private static Function image(boolean nonnegativeImaginary) {
    double[] real=new double[8192],imag=new double[8192];
    for(int i=0;i<real.length;i++) {
      real[i]=2.0*i/(real.length-1)-1;
      imag[i]=nonnegativeImaginary ? (i%17)/16.0 : 1-2.0*i/(imag.length-1);
    }
    return FunctionFactory.createFunction2D(real,imag,true,"histogram image",128,64);
  }

  private static <T> T find(Container root,Class<T> type) {
    for(Component child:root.getComponents()) {
      if(type.isInstance(child)) return type.cast(child);
      if(child instanceof Container) {
        T found=find((Container)child,type); if(found!=null) return found;
      }
    }
    return null;
  }
}
