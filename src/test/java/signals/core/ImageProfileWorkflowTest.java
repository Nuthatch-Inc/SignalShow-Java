package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.ParameterEditor;
import signals.gui.plot.ImageCursorPanel;
import signals.gui.plot.ImageProfileCutGraphic;
import signals.gui.plot.PlotCursorPanel;
import signals.gui.plot.PlotGraphic;
import signals.gui.plot.ProfilePlot;

/** Ordinary rectangular image profiles, including the actual view and its controls. */
class ImageProfileWorkflowTest {
  private DisplayOptions previousDisplay;
  private FunctionCreationOptions previousCreation;
  private Colors previousColors;
  private Borders previousBorders;

  @BeforeEach void setUp() {
    Core core = Core.get();
    previousDisplay = core.displayOptions;
    previousCreation = core.functionCreationOptions;
    core.functionCreationOptions = new FunctionCreationOptions();
    previousColors = core.colors;
    previousBorders = core.borders;
    core.displayOptions = new DisplayOptions();
    core.colors = new Colors();
    core.borders = new Borders();
  }

  @AfterEach void tearDown() {
    Core core = Core.get();
    core.displayOptions = previousDisplay;
    core.functionCreationOptions = previousCreation;
    core.colors = previousColors;
    core.borders = previousBorders;
  }

  @ParameterizedTest @CsvSource({"128,64,true", "64,128,true", "128,64,false", "64,128,false"})
  void rectangularProfilesSampleTheRequestedLine(int width, int height, boolean centered) {
    Function2D image = image(width, height, centered);
    for (int slope : new int[] {0, 1, -1}) {
      for (int offset : new int[] {0, 3}) {
        check(image, true, slope, offset);
        check(image, false, slope, offset);
      }
    }
  }

  @ParameterizedTest @CsvSource({"128,64,true", "64,128,true", "128,64,false", "64,128,false"})
  void profileViewDisplaysTheSelectedChannelAndEditedLine(int width, int height, boolean centered) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      ProfilePlot panel = new ProfilePlot(image(width, height, centered));
      ImageProfileCutGraphic graphic = field(panel, "graphic");
      try {
        String[] channels = {"Real Part", "Imaginary Part", "Magnitude", "Phase"};
        for (int channel = 0; channel < channels.length; channel++) {
          button(panel, channels[channel]).doClick(0);
          double[] displayed = field(graphic, "data");
          for (int row = 0; row < height; row++) for (int col = 0; col < width; col++) {
            int x = col - (centered ? width / 2 : 0);
            int y = height - 1 - row - (centered ? height / 2 : 0);
            assertEquals(component(channel, 1000 * y + x, 2 * x - 3 * y + 7),
                displayed[row * width + col], 1e-8, "image channel at " + x + "," + y);
          }
          for (boolean horizontal : new boolean[]{true, false}) {
            for (int slope : new int[]{0, 1, -1}) for (int offset : new int[]{0, 3}) {
              editLine(panel, horizontal, slope, offset);
              PlotCursorPanel plot = field(panel, "plotPanel");
              assertEquals(1, plot.getNumberPlots());
              PlotGraphic.DataSequence sequence = plot.getGraphic().getDataSequences().get(0);
              int xmin = centered ? -width / 2 : 0, ymin = centered ? -height / 2 : 0;
              int length = horizontal ? width : height;
              assertEquals(length, sequence.getYData().length);
              for (int i = 0; i < length; i++) {
                int independent = i + (horizontal ? xmin : ymin);
                int x = horizontal ? independent : slope * independent + offset;
                int y = horizontal ? slope * independent + offset : independent;
                boolean inside = x >= xmin && x < xmin + width && y >= ymin && y < ymin + height;
                double expected = inside ? component(channel, 1000 * y + x, 2 * x - 3 * y + 7) : 0;
                assertEquals(independent, sequence.getXData()[i], 0, "profile coordinate");
                assertEquals(expected, sequence.getYData()[i], 1e-8, "profile channel sample " + i);
              }
            }
          }
        }
      } finally { graphic.deconstruct(); }
    });
  }

  @ParameterizedTest @CsvSource({"128,64,true", "64,128,true", "128,64,false", "64,128,false",
      "16,8,true", "8,17,true", "33,19,true", "95,64,true", "16,8,false", "8,17,false", "33,19,false", "95,64,false"})
  void profileCutOverlayPassesThroughTheSelectedImagePixels(int width, int height, boolean centered) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      ProfilePlot panel = new ProfilePlot(image(width, height, centered));
      ImageProfileCutGraphic graphic = field(panel, "graphic");
      try {
        for (boolean horizontal : new boolean[]{true, false}) {
          for (int slope : new int[]{0, 1, -1, 2, -2, 4, -4}) for (int offset : new int[]{0, 3}) {
            editLine(panel, horizontal, slope, offset);
            Line2D line = field(graphic, "line");
            RenderedImage rendered = field(graphic, "image");
            int xmin = centered ? -width / 2 : 0, ymin = centered ? -height / 2 : 0;
            int length = horizontal ? width : height;
            int checked = 0;
            for (int i = 0; i < length; i++) {
              int independent = i + (horizontal ? xmin : ymin);
              int x = horizontal ? independent : slope * independent + offset;
              int y = horizontal ? slope * independent + offset : independent;
              if (x < xmin || x >= xmin + width || y < ymin || y >= ymin + height) continue;
              // The image can round a fitted half-pixel margin to an integer raster origin.
              double px = rendered.getMinX() + (x - xmin + .5) * rendered.getWidth() / width - .5;
              double py = rendered.getMinY() + (height - 1 - (y - ymin) + .5) * rendered.getHeight() / height - .5;
              assertTrue(line.ptSegDist(px, py) <= .75,
                  "cut misses selected pixel " + x + "," + y + " by " + line.ptSegDist(px, py)
                  + " display pixels; horizontal=" + horizontal + ", slope=" + slope + ", offset=" + offset);
              checked++;
            }
            assertTrue(checked > 0);
          }
        }
      } finally { graphic.deconstruct(); }
    });
  }


  @ParameterizedTest @CsvSource({"128,64,true", "8,17,true", "33,19,false", "16,8,false", "1,7,true", "7,1,false"})
  void movingOutsideTheImageAndBackLeavesAUsablePlot(int width, int height, boolean centered) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      Function2D image = image(width, height, centered);
      ProfilePlot panel = new ProfilePlot(image);
      ImageProfileCutGraphic graphic = field(panel, "graphic");
      PlotCursorPanel plot = field(panel, "plotPanel");
      try {
        for (boolean horizontal : new boolean[]{true, false}) {
          int span = horizontal ? height : width;
          int lower = centered ? -span / 2 : 0;
          int length = horizontal ? width : height;
          for (int offset : new int[]{lower - 1, lower + span, -10_000, 10_000}) {
            editLine(panel, horizontal, 0, offset);
            assertEquals(1, plot.getNumberPlots());
            assertArrayEquals(new double[length], plot.getGraphic().getDataSequences().getFirst().getYData());
            assertNull(field(graphic, "line"));
            check(image, horizontal, 0, offset);
            // Changing just the slope can bring part of the cut back into view.
            for (int slope : new int[]{1, -2, 10_000}) {
              editLine(panel, horizontal, slope, offset);
              check(image, horizontal, slope, offset);
              boolean hit = false;
              for (int i = 0; i < length; i++) {
                int value = slope * (i - (centered ? length / 2 : 0)) + offset;
                if (value >= lower && value < lower + span) hit = true;
              }
              assertEquals(hit, field(graphic, "line") != null);
            }
          }
          editLine(panel, horizontal, 0, lower);
          assertNotNull(field(graphic, "line"));
          assertEquals(1, plot.getNumberPlots());
          Function cut = horizontal ? image.getYProfile(0, lower) : image.getXProfile(0, lower);
          assertArrayEquals(cut.getReal(), plot.getGraphic().getDataSequences().getFirst().getYData());
        }
      } finally { panel.deconstruct(); }
    });
  }

  @Test void displayChoicesLeaveTheComplexSamplesIntactAcrossReopening(@TempDir Path dir) throws Exception {
    var sampled = new Function[1];
    SwingUtilities.invokeAndWait(() -> {
      ProfilePlot panel = new ProfilePlot(image(17, 8, true));
      PlotCursorPanel plot = field(panel, "plotPanel");
      ImageCursorPanel picture = field(panel, "imagePanel");
      try {
        button(panel, "Magnitude").doClick(0);
        plot.setSquaredMagnitude(true);
        plot.setLogMagnitude(true);
        picture.setSquaredMagnitude(true);
        var previous = plot.getGraphic().getDataSequences().getFirst();
        button(panel, " y = ").doClick(0);
        assertSame(previous, plot.getGraphic().getDataSequences().getFirst());
        button(panel, "Magnitude").doClick(0);
        assertTrue(picture.isSquaredMagnitude());
        assertFalse(picture.isLogMagnitude());
        editLine(panel, true, 0, -2);
        assertTrue(plot.isLogMagnitude());
        assertTrue(plot.isSquaredMagnitude());
        double[] values = plot.getGraphic().getDataSequences().getFirst().getYData();
        for (int i = 0; i < values.length; i++) {
          int x = i - 8;
          double a = -2000 + x, b = 2 * x + 13;
          assertEquals(Math.log10(a * a + b * b), values[i], 1e-12);
        }
        button(panel, "Phase").doClick(0);
        plot.setPhaseUnwrapped(true);
        editLine(panel, false, 1, -2);
        assertTrue(plot.isPhaseUnwrapped());
        assertFalse(picture.isPhaseUnwrapped());
        List<SourceData1D> data = field(plot, "sourceData");
        sampled[0] = data.getFirst().getFunction();
      } finally { panel.deconstruct(); }
    });
    var file = dir.resolve("profile.ssproj").toFile();
    ProjectIO.output(file, sampled[0]).save();
    Function reopened = (Function)ProjectIO.open(file).getFirst();
    for (Function cut : new Function[]{sampled[0], reopened}) {
      assertTrue(cut.isZeroCentered());
      assertTrue(cut.getCompactDescriptor().endsWith(" [x = 1y-2]"));
      assertEquals(8, cut.getReal().length);
      for (int i = 0; i < 8; i++) {
        int y = i - 4, x = y - 2;
        assertEquals(1000 * y + x, cut.getReal()[i]);
        assertEquals(2 * x - 3 * y + 7, cut.getImaginary()[i]);
      }
    }
  }


  @Test void resizingKeepsTheKeyAndGuideVisible() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      ProfilePlot panel = new ProfilePlot(image(8, 17, true));
      ImageProfileCutGraphic graphic = field(panel, "graphic");
      JPanel axes = field(graphic, "imageAxesPanel");
      JComponent key = field(graphic, "key");
      try {
        button(panel, "Magnitude").doClick(0);
        editLine(panel, true, 0, 3);
        for (int[] size : new int[][]{{620, 510}, {575, 485}, {800, 600}}) {
          panel.setSize(size[0], size[1]);
          layout(panel);
          fullyVisible(key);
          fullyVisible(axes);
          for (String name : new String[]{"x0Editor", "y0Editor", "runEditor", "riseEditor"}) {
            ParameterEditor editor = field(panel, name);
            fullyVisible(editor);
            String title = editor.getAccessibleContext().getAccessibleName();
            assertNotNull(title);
            assertEquals(title, ((JSpinner.NumberEditor)editor.getEditor()).getTextField()
                .getAccessibleContext().getAccessibleName());
          }

          // The middle of the selected row should be painted cyan even after a resize.
          int side = axes.getWidth() - ImageProfileCutGraphic.AXIS_BAR_WIDTH;
          int row = (int)Math.round((8 - 3 + .5) * side / 17 - .5);
          var pixels = new BufferedImage(axes.getWidth(), axes.getHeight(), BufferedImage.TYPE_INT_RGB);
          var g = pixels.createGraphics();
          try { axes.paint(g); } finally { g.dispose(); }
          assertEquals(new java.awt.Color(0, 187, 255).getRGB(), pixels.getRGB(side / 2, row));
          JButton export = button(panel, JButton.class, "Export as 1D");
          fullyVisible(export);
          assertEquals(export.getText(), export.getAccessibleContext().getAccessibleName());
        }
      } finally { panel.deconstruct(); }
    });
  }

  private static void fullyVisible(JComponent component) {
    assertTrue(component.getWidth() > 0 && component.getHeight() > 0);
    assertEquals(component.getSize(), component.getVisibleRect().getSize());
  }

  private static void layout(Container parent) {
    parent.doLayout();
    for (Component child : parent.getComponents()) if (child instanceof Container nested) layout(nested);
  }

  @Test void unwrappedLineSurvivesChangingDirectionAndIntercept() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      double[] real = new double[17 * 8];
      double[] imaginary = new double[real.length];
      for (int i = 0; i < real.length; i++) {
        double angle = .65 * Math.PI * (3 - i / 17) + .03 * (i % 17 - 8);
        real[i] = Math.cos(angle);
        imaginary[i] = Math.sin(angle);
      }
      ProfilePlot panel = new ProfilePlot(FunctionFactory.createFunction2D(real, imaginary, true, "ramp", 17, 8));
      PlotCursorPanel plot = field(panel, "plotPanel");
      try {
        button(panel, "Phase").doClick(0);
        plot.setPhaseUnwrapped(true);
        editLine(panel, false, 1, -2);
        double[] displayed = plot.getGraphic().getDataSequences().getFirst().getYData();
        for (int y = -4; y < 4; y++) {
          assertEquals(.65 * Math.PI * y + .03 * (y - 2), displayed[y + 4], 1e-12);
        }
      } finally { panel.deconstruct(); }
    });
  }

  private static void editLine(ProfilePlot panel, boolean horizontal, int slope, int offset) {
    button(panel, horizontal ? " y = " : " x = ").doClick(0);
    ParameterEditor slopeEditor = field(panel, horizontal ? "riseEditor" : "runEditor");
    ParameterEditor offsetEditor = field(panel, horizontal ? "y0Editor" : "x0Editor");
    assertTrue(slopeEditor.isEnabled()); assertTrue(offsetEditor.isEnabled());
    slopeEditor.setText(Integer.toString(slope));
    offsetEditor.setText(Integer.toString(offset));
  }

  private static double component(int channel, double real, double imaginary) {
    if (channel == 0) return real;
    if (channel == 1) return imaginary;
    if (channel == 2) return Math.hypot(real, imaginary);
    double phase = Math.atan2(imaginary, real);
    return phase == Math.PI ? -Math.PI : phase; // Existing Java negative-axis convention.
  }

  @SuppressWarnings("unchecked")
  private static <T> T field(Object owner, String name) {
    for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
      try {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(owner);
      } catch (NoSuchFieldException missing) {
        // Inspect the component's superclass fields too.
      } catch (IllegalAccessException failure) { throw new AssertionError(failure); }
    }
    throw new AssertionError("Missing field " + name);
  }

  private static Function2D image(int width, int height, boolean centered) {
    double[] real = new double[width * height];
    double[] imag = new double[real.length];
    for (int row = 0; row < height; row++) {
      for (int col = 0; col < width; col++) {
        int x = col - (centered ? width / 2 : 0);
        int y = height - 1 - row - (centered ? height / 2 : 0);
        real[row * width + col] = 1000 * y + x;
        imag[row * width + col] = 2 * x - 3 * y + 7;
      }
    }
    return (Function2D) FunctionFactory.createFunction2D(real, imag, centered, "asymmetric image", width, height);
  }

  private static void check(Function2D image, boolean horizontal, int slope, int offset) {
    Function profile = horizontal ? image.getYProfile(slope, offset) : image.getXProfile(slope, offset);
    int width = image.getDimensionX(), height = image.getDimensionY();
    int xmin = image.isZeroCentered() ? -width / 2 : 0;
    int ymin = image.isZeroCentered() ? -height / 2 : 0;
    int length = horizontal ? width : height;
    assertEquals(length, profile.getReal().length);
    assertEquals(length, profile.getImaginary().length);
    for (int i = 0; i < length; i++) {
      int independent = i + (horizontal ? xmin : ymin);
      int x = horizontal ? independent : slope * independent + offset;
      int y = horizontal ? slope * independent + offset : independent;
      boolean inside = x >= xmin && x < xmin + width && y >= ymin && y < ymin + height;
      assertEquals(inside ? 1000 * y + x : 0, profile.getReal()[i], "real sample " + i);
      assertEquals(inside ? 2 * x - 3 * y + 7 : 0, profile.getImaginary()[i], "imaginary sample " + i);
    }
    assertTrue(profile.getCompactDescriptor().contains((horizontal ? "y = " : "x = ")
        + slope + (horizontal ? "x" : "y") + (offset < 0 ? "" : "+") + offset + "]"),
        "The profile label must retain the user's mathematical intercept");
  }

  private static JRadioButton button(Container root, String label) {
    return button(root, JRadioButton.class, label);
  }

  private static <T extends AbstractButton> T button(Container root, Class<T> type, String label) {
    for (Component child : root.getComponents()) {
      if (type.isInstance(child) && label.equals(type.cast(child).getText())) return type.cast(child);
      if (child instanceof Container) {
        T found = button((Container) child, type, label);
        if (found != null) return found;
      }
    }
    return null;
  }
}
