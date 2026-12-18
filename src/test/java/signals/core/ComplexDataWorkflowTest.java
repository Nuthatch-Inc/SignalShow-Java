package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.renderable.ParameterBlock;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.swing.Action;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import signals.action.LoadComplexAction;
import signals.gui.Colors;
import signals.io.ComplexIO;
import signals.operation.RealOp;
import signals.operation.SquaredMagnitudeOp;
import signals.operation.ThresholdOp;
import signals.operation.TimesOp;

/** Save/reopen ordinary complex data and reuse it in real operations. */
class ComplexDataWorkflowTest {
  private FunctionCreationOptions previousCreation;
  private DisplayOptions previousDisplay;
  private Colors previousColors;
  private IOOptions previousIO;

  @BeforeEach
  void setUp() {
    Core core = Core.get();
    previousCreation = core.functionCreationOptions;
    previousDisplay = core.displayOptions;
    previousColors = core.colors;
    previousIO = core.ioOptions;
    core.ioOptions = new IOOptions();
    core.functionCreationOptions = new FunctionCreationOptions();
    core.displayOptions = new DisplayOptions();
    core.colors = new Colors();
  }

  @AfterEach
  void tearDown() {
    Core core = Core.get();
    core.functionCreationOptions = previousCreation;
    core.displayOptions = previousDisplay;
    core.colors = previousColors;
    core.ioOptions = previousIO;
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void rectangularComplexImageCanBeSavedReopenedAndUsed(boolean zeroCentered, @TempDir Path directory) {
    int width = 32, height = 16;
    double[] real = new double[width * height];
    double[] imaginary = new double[real.length];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int i = y * width + x;
        real[i] = (x - 12.0) / 8.0 + y / 16.0;
        imaginary[i] = (y - 5.0) / 4.0 - x / 32.0;
      }
    }
    Function2D source = (Function2D) FunctionFactory.createFunction2D(
        real, imaginary, zeroCentered, "Roger target 45 degrees", width, height);
    source.setDescriptor("Roger target 45 degrees");
    Path file = directory.resolve("Roger complex image.txt");
    assertDoesNotThrow(() -> ComplexIO.write2D(file.toFile(), source));
    Function2D reopened = assertInstanceOf(Function2D.class,
        assertDoesNotThrow(() -> ComplexIO.read(file.toFile())));
    assertEquals(width, reopened.getDimensionX());
    assertEquals(height, reopened.getDimensionY());
    assertSameSamples(source, reopened);

    ThresholdOp threshold = (ThresholdOp) new ThresholdOp().getDefaultInstance();
    Function thresholded = threshold.create(reopened);
    Function nonnegative = new RealOp(new ParameterBlock()).create(thresholded);
    double[] expected = Arrays.stream(real).map(v -> v < 0.5 ? 0 : 1).toArray();
    assertArrayEquals(expected, nonnegative.getReal(), 0);
    assertArrayEquals(new double[real.length], nonnegative.getImaginary(), 0);
    Function product = new TimesOp(new ParameterBlock()).create(nonnegative, source);
    for (int i = 0; i < expected.length; i++) {
      assertEquals(expected[i] * real[i], product.getReal()[i], 0);
      assertEquals(expected[i] * imaginary[i], product.getImaginary()[i], 0);
    }
    assertSameSamples(source, reopened);
    // Operation results carry their display name in a custom equation, not a descriptor.
    Path resultFile = directory.resolve("operated result.txt");
    assertDoesNotThrow(() -> ComplexIO.write(resultFile.toFile(), product));
    Function loadedResult = assertDoesNotThrow(() -> ComplexIO.read(resultFile.toFile()));
    assertSameSamples(product, loadedResult);
    assertDoesNotThrow(() -> ComplexIO.write(resultFile.toFile(), loadedResult));
    assertSameSamples(product, ComplexIO.read(resultFile.toFile()));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void namedComplexSignalCanBeSavedAndReopened(boolean zeroCentered, @TempDir Path directory) {
    double[] real = new double[64];
    double[] imaginary = new double[64];
    for (int i = 0; i < real.length; i++) {
      real[i] = Math.cos(2 * Math.PI * i / 16);
      imaginary[i] = Math.sin(2 * Math.PI * i / 16);
    }
    Function1D source = (Function1D) FunctionFactory.createFunction1D(
        real, imaginary, zeroCentered, "complex exponential");
    source.setDescriptor("complex exponential");
    Path file = directory.resolve("complex signal.txt");
    assertDoesNotThrow(() -> ComplexIO.write1D(file.toFile(), source));
    Function1D reopened = assertInstanceOf(Function1D.class,
        assertDoesNotThrow(() -> ComplexIO.read(file.toFile())));
    assertEquals(64, reopened.getDimension());
    assertSameSamples(source, reopened);
  }

  @ParameterizedTest @CsvSource({"true,true,de","true,false,fr","false,true,fr","false,false,de"})
  void complexFilesRoundTripAcrossRegionalSettings(boolean image,boolean centered,String language,
          @TempDir Path directory) throws IOException {
    int w=32,h=image?16:1;
    double[] real=new double[w*h],imag=new double[w*h];
    for(int k=0;k<real.length;k++){real[k]=(k%7-3)*.125;imag[k]=1.234+(k%5)*.25;}
    String name="Étude 30°";
    Function source=image?FunctionFactory.createFunction2D(real,imag,centered,name,w,h)
                         :FunctionFactory.createFunction1D(real,imag,centered,name);
    source.setDescriptor(name);
    Path file=directory.resolve("complex.txt");
    Locale prior=Locale.getDefault(Locale.Category.FORMAT);
    try {
      Locale.setDefault(Locale.Category.FORMAT,Locale.US);
      ComplexIO.write(file.toFile(),source);
      Locale.setDefault(Locale.Category.FORMAT,Locale.forLanguageTag(language));
      Function loaded=ComplexIO.read(file.toFile());
      assertSameSamples(source,loaded);
      Function intensity=new SquaredMagnitudeOp(new ParameterBlock()).create(loaded);
      for(int k=0;k<real.length;k++)assertEquals(real[k]*real[k]+imag[k]*imag[k],intensity.getReal()[k],1e-12);
      ComplexIO.write(file.toFile(),loaded);
      Locale.setDefault(Locale.Category.FORMAT,Locale.US);
      assertSameSamples(source,ComplexIO.read(file.toFile()));
    } finally {
      Locale.setDefault(Locale.Category.FORMAT,prior);
    }
  }

  @Test
  void existingSingleWordNamesStillLoad(@TempDir Path directory) {
    Function1D source = (Function1D) FunctionFactory.createFunction1D(
        new double[] {1, 2, 3, 4}, new double[] {4, 3, 2, 1}, true, "f0");
    source.setDescriptor("f0");
    Path file = directory.resolve("old-format.txt");
    assertDoesNotThrow(() -> ComplexIO.write1D(file.toFile(), source));
    assertSameSamples(source, ComplexIO.read(file.toFile()));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void failedSaveCanBeRetriedWithoutChangingTheSource(boolean image, @TempDir Path directory) {
    double[] real = new double[64];
    double[] imaginary = new double[64];
    for (int i = 0; i < real.length; i++) {
      real[i] = i / 8.0 - 2;
      imaginary[i] = 3 - i / 16.0;
    }
    Function source = image
        ? FunctionFactory.createFunction2D(real, imaginary, true, "retry image", 8, 8)
        : FunctionFactory.createFunction1D(real, imaginary, true, "retry signal");
    source.setDescriptor(image ? "retry image" : "retry signal");
    double[] expectedReal = source.getReal().clone();
    double[] expectedImaginary = source.getImaginary().clone();
    Path missingDirectory = directory.resolve("missing folder");
    assertThrows(IOException.class,
        () -> ComplexIO.write(missingDirectory.resolve("result.txt").toFile(), source));
    assertFalse(Files.exists(missingDirectory));
    assertArrayEquals(expectedReal, source.getReal(), 0);
    assertArrayEquals(expectedImaginary, source.getImaginary(), 0);
    Path retry = directory.resolve("corrected result.txt");
    assertDoesNotThrow(() -> ComplexIO.write(retry.toFile(), source));
    assertSameSamples(source, ComplexIO.read(retry.toFile()));
  }


  @ParameterizedTest
  @ValueSource(strings = {
    "3D 2 2\ntrue\nMarker\n1 2 3 4\n5 6 7 8",
    "1D 0\nfalse\nEmpty\n", "1D -1\nfalse\nNegative\n",
    "2D 65536 65536\ntrue\nWrapped\n", "2D 2\nfalse\nMissing height\n",
    "1D 2\nmaybe\nOrigin\n1 2 3 4", "1D 2\nfalse\n",
    "2D 2 2\ntrue\nShort image\n1 2 3 4\n5 6 7",
    "1D 2\nfalse\nMalformed\n1 2 x 4", "1D 2\nfalse\nExtra\n1 2 3 4 5"
  })
  void invalidComplexDataCanBeCorrectedAndRetried(String contents, @TempDir Path directory) throws IOException {
    Path file = directory.resolve("damaged.txt");
    Files.writeString(file, contents);
    var failure = assertThrows(UncheckedIOException.class, () -> ComplexIO.read(file.toFile()));
    assertFalse(failure.getMessage().isBlank());

    Files.writeString(file, "1D 2\r\nTRUE\r\nÉcho 1\r\n\t-2.5e-5 3\r\n\r\n0 +4.5E1\r\n");
    Function restored = ComplexIO.read(file.toFile());
    assertEquals("Écho 1", restored.getDescriptor());
    assertTrue(restored.isZeroCentered());
    assertArrayEquals(new double[] {-2.5e-5, 3}, restored.getReal(), 0);
    assertArrayEquals(new double[] {0, 45}, restored.getImaginary(), 0);
  }

  @Test
  void missingFileRaisesAnActionableFailure(@TempDir Path directory) {
    Path file = directory.resolve("removed.txt");
    var failure = assertThrows(UncheckedIOException.class, () -> ComplexIO.read(file.toFile()));
    assertTrue(failure.getMessage().contains("removed.txt"));
  }


  @ParameterizedTest
  @CsvSource({"true,true,1", "false,true,1", "true,false,1", "false,false,1",
              "true,true,3", "false,true,3", "true,false,3", "false,false,3"})
  void readsSingleChannelSamplesAndOddRectangles(boolean centered, boolean imaginaryOnly, int height,
                                                   @TempDir Path directory) throws IOException {
    double[] values = new double[5 * height];
    Arrays.setAll(values, i -> (i - 2) * .125);
    double[] zero = new double[values.length];
    double[] real = imaginaryOnly ? zero : values;
    double[] imaginary = imaginaryOnly ? values : zero;
    var text = new StringBuilder(height == 1 ? "1D 5" : "2D 5 3");
    text.append("\n").append(centered).append("\nSaved samples\n");
    for (double[] part : new double[][] {real, imaginary}) {
      for (double sample : part) text.append(sample).append(' ');
      text.append('\n');
    }
    Path file = Files.writeString(directory.resolve("original.txt"), text);
    Function restored = ComplexIO.read(file.toFile());
    assertEquals(centered, restored.isZeroCentered());
    assertArrayEquals(real, restored.getReal(), 0);
    assertArrayEquals(imaginary, restored.getImaginary(), 0);
    ComplexIO.write(file.toFile(), restored);
    assertSameSamples(restored, ComplexIO.read(file.toFile()));
  }

  @Test
  void failedReplacementLeavesPreviousSamplesIntact(@TempDir Path directory) throws IOException {
    Path file = Files.writeString(directory.resolve("sample.txt"), "1D 2\ntrue\noriginal\n1 2 3 4");
    Function source = ComplexIO.read(file.toFile());
    source.setEquation("two\nlines");
    assertThrows(IOException.class, () -> ComplexIO.write(file.toFile(), source));
    assertEquals("original", ComplexIO.read(file.toFile()).getDescriptor());
    source.setEquation("retry");
    ComplexIO.write(file.toFile(), source);
    assertSameSamples(source, ComplexIO.read(file.toFile()));
  }


  @ParameterizedTest @ValueSource(strings = {"", "1e-399", "Infinity"})
  void importActionCancelsReportsFailureAndRetriesOnTheEventThread(String last, @TempDir Path directory) throws Exception {
    class ImportAction extends LoadComplexAction {
      File choice;
      int additions;
      boolean respondedOnEdt;
      CompletableFuture<Object> response = new CompletableFuture<>();
      @Override protected File chooseFile() { return choice; }
      @Override protected void add(Function function) {
        additions++;
        respondedOnEdt = SwingUtilities.isEventDispatchThread();
        response.complete(function);
      }
      @Override protected void showError(String error) {
        respondedOnEdt = SwingUtilities.isEventDispatchThread();
        response.complete(error);
      }
    }
    var action = new ImportAction();
    Object originalLabel = action.getValue(Action.NAME);
    SwingUtilities.invokeAndWait(() -> {
      action.actionPerformed(null);
      assertTrue(action.isEnabled());
      assertFalse(action.response.isDone());
    });
    assertNull(Core.getIOOptions().getCurrentDirectory());

    Path file = Files.writeString(directory.resolve("samples.txt"), "1D 2\ntrue\nIncomplete\n1 2 3 " + last);
    action.choice = file.toFile();
    SwingUtilities.invokeAndWait(() -> {
      action.actionPerformed(null);
      assertFalse(action.isEnabled());
      action.actionPerformed(null); // A second command during loading cannot enqueue another import.
    });
    String error = assertInstanceOf(String.class, action.response.get(5, TimeUnit.SECONDS));
    assertTrue(error.contains("samples.txt"));
    assertTrue(error.contains("imaginary sample 2"));
    assertTrue(action.respondedOnEdt);
    assertEquals(0, action.additions);
    assertNull(Core.getIOOptions().getCurrentDirectory());

    Files.writeString(file, "1D 2\ntrue\nFixed\n1 2 3 4");
    action.response = new CompletableFuture<>();
    SwingUtilities.invokeAndWait(() -> {
      assertTrue(action.isEnabled());
      assertEquals(originalLabel, action.getValue(Action.NAME));
      action.actionPerformed(null);
    });
    Function result = assertInstanceOf(Function1D.class, action.response.get(5, TimeUnit.SECONDS));
    SwingUtilities.invokeAndWait(() -> {
      assertTrue(action.respondedOnEdt);
      assertEquals(1, action.additions);
      assertTrue(action.isEnabled());
      assertEquals(originalLabel, action.getValue(Action.NAME));
      assertEquals(directory.toFile(), Core.getIOOptions().getCurrentDirectory());
      assertArrayEquals(new double[] {1, 2}, result.getReal());
      assertArrayEquals(new double[] {3, 4}, result.getImaginary());
    });
  }

  private static void assertSameSamples(Function source, Function reopened) {
    assertEquals(source.getCompactDescriptor(), reopened.getDescriptor());
    assertEquals(source.getCompactDescriptor(), reopened.getCompactDescriptor());
    assertEquals(source.isZeroCentered(), reopened.isZeroCentered());
    assertArrayEquals(source.getReal(), reopened.getReal(), 0);
    assertArrayEquals(source.getImaginary(), reopened.getImaginary(), 0);
  }

  @ParameterizedTest @ValueSource(strings = {"NaN", "+Infinity", "-Infinity", "1e400", "1e-399", "1D", "1f", "0x1p2"})
  void reportTheOffendingPartAndPositionBeforeCreatingAFunction(String token, @TempDir Path directory)
          throws IOException {
    var input = directory.resolve("invalid.txt");
    Files.writeString(input, "2D 2 2\nfalse\nExample\n\n1 2 3 4\n\n\n-1 -2 " + token + " -4");
    IOException failure = assertThrows(IOException.class, () -> ComplexIO.readSamples(input.toFile()));
    assertTrue(failure.getMessage().contains("imaginary sample 3 of 4"));
    Files.writeString(input, "1D 4\ntrue\nExample\n\n" + token + " 2 3 4\n\n\n-1 -2 -3 -4");
    failure = assertThrows(IOException.class, () -> ComplexIO.readSamples(input.toFile()));
    assertTrue(failure.getMessage().contains("real sample 1 of 4"));
  }

  @Test void keepZerosAndSubnormalComplexDataOnReopen(@TempDir Path directory) throws IOException {
    var input = Files.writeString(directory.resolve("limits.txt"),
            "1D 2\ntrue\nLimits\n\n-0.000e-999 5e-324\n\n\n0e100 -4.9e-324").toFile();
    var function = ComplexIO.read(input);
    assertArrayEquals(new double[]{-0.0, Double.MIN_VALUE}, function.getReal());
    assertArrayEquals(new double[]{0, -Double.MIN_VALUE}, function.getImaginary());
    ComplexIO.write(input, function);
    assertSameSamples(function, ComplexIO.read(input));
  }

  @ParameterizedTest @ValueSource(booleans = {true, false})
  void exportingANonfiniteResultProtectsBothPartsOfAPreviousSave(boolean real, @TempDir Path directory)
          throws IOException {
    var file = directory.resolve("trial.txt");
    String good = "1D 2\ntrue\nTrial\n\n1 2\n\n\n3 4";
    Files.writeString(file, good);
    var source = ComplexIO.read(file.toFile());
    var channel = real ? source.getReal() : source.getImaginary();
    channel[1] = real ? Double.NaN : Double.NEGATIVE_INFINITY;
    var error = assertThrows(IOException.class, () -> ComplexIO.write(file.toFile(), source));
    assertTrue(error.getMessage().contains((real ? "real" : "imaginary") + " sample 2"));
    assertEquals(good, Files.readString(file));
    channel[1] = -0.125;
    ComplexIO.write(file.toFile(), source);
    assertSameSamples(source, ComplexIO.read(file.toFile()));
  }
}
