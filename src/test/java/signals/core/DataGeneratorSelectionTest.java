package signals.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.renderable.ParameterBlock;

import javax.swing.JTextField;
import javax.swing.KeyStroke;
import signals.gui.datagenerator.CreateUnaryOperation1DPanel;
import signals.operation.ScaleOp;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import signals.gui.Borders;
import signals.gui.Colors;
import signals.gui.datagenerator.CreateBinaryOperation2DPanel;
import signals.gui.datagenerator.DataGeneratorSelectorPanel;
import signals.gui.datagenerator.GUIEventBroadcaster;
import signals.operation.MinusOp;
import signals.operation.PlusOp;

/** Exercises the same search field, selection events and owning editor as the UI. */
class DataGeneratorSelectionTest {
  private Colors previousColors;
  private Borders previousBorders;
  private DataGeneratorCollections previousCollections;

  @BeforeEach
  void initializeSelectorServices() {
    Core core = Core.get();
    previousColors = core.colors;
    previousBorders = core.borders;
    previousCollections = core.dataGeneratorCollections;
    core.colors = new Colors();
    core.borders = new Borders();
    core.dataGeneratorCollections = new DataGeneratorCollections();
  }

  @AfterEach
  void restoreSelectorServices() {
    Core core = Core.get();
    core.colors = previousColors;
    core.borders = previousBorders;
    core.dataGeneratorCollections = previousCollections;
  }

  @ParameterizedTest
  @CsvSource({"plus,PlusOp", "minus,MinusOp", "times,TimesOp", "divide,DivideOp",
      "convolve,ConvolveOp", "correlate,CorrelateOp", "PL,PlusOp"})
  void typedSearchSelectsMatching2DOperation(String query, String operationClass) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      CreateBinaryOperation2DPanel panel = panel();
      DataGeneratorSelectorPanel selector = find(panel, DataGeneratorSelectorPanel.class);
      // setText on the real input document invokes the production search listener.
      find(selector, JTextField.class).setText(query);
      assertEquals(1, selector.getList().getModel().getSize());
      assertEquals(operationClass, selector.getSelectedItem().getClass().getSimpleName());
      assertEquals(operationClass, panel.getDataGenerator().getClass().getSimpleName());
    });
  }

  @Test
  void unmatchedSearchCanBeClearedAndAnotherOperationSelected() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      CreateBinaryOperation2DPanel panel = panel();
      DataGeneratorSelectorPanel selector = find(panel, DataGeneratorSelectorPanel.class);
      JTextField search = find(selector, JTextField.class);
      search.setText("not an operation");
      assertEquals(0, selector.getList().getModel().getSize());
      assertInstanceOf(PlusOp.class, panel.getDataGenerator());
      search.setText("");
      assertEquals(6, selector.getList().getModel().getSize());
      search.setText("minus");
      assertEquals(1, selector.getList().getModel().getSize());
      assertInstanceOf(MinusOp.class, panel.getDataGenerator());
    });
  }

  @Test
  void changingOrClearingAFilterCannotSilentlyChangeTheActiveOperation() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var panel = panel();
      var selector = find(panel, DataGeneratorSelectorPanel.class);
      var search = find(selector, JTextField.class);
      assertEquals("Find an operation", search.getAccessibleContext().getAccessibleName());
      assertEquals("Available operations", selector.getList().getAccessibleContext().getAccessibleName());
      search.setText("  minus  ");
      var original = assertInstanceOf(MinusOp.class, panel.getDataGenerator());
      search.setText("missing");
      assertNull(selector.getSelectedItem());
      assertSame(original, panel.getDataGenerator());
      assertEquals("No matches", selector.getList().getAccessibleContext().getAccessibleDescription());
      var clear = search.getActionMap().get(search.getInputMap().get(KeyStroke.getKeyStroke("ESCAPE")));
      clear.actionPerformed(null);
      assertEquals("", search.getText());
      assertSame(original, panel.getDataGenerator());
      assertInstanceOf(MinusOp.class, selector.getSelectedItem());
      selector.getList().clearSelection();
      assertSame(original, panel.getDataGenerator());
      search.setText("divide");
      var divide = panel.getDataGenerator();
      search.setText("");
      assertSame(divide, panel.getDataGenerator());
      assertEquals("Divide", selector.getList().getSelectedValue().toString());
    });
  }

  @Test
  void findingTheCurrentOperationKeepsItsExistingParameters() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var panel = new CreateUnaryOperation1DPanel(new GUIEventBroadcaster());
      var original = (ScaleOp) new ScaleOp().getDefaultInstance();
      original.setValue(0, 3.5);
      original.setValue(1, -2);
      panel.setListExisting(original);
      var selector = find(panel, DataGeneratorSelectorPanel.class);
      var search = find(selector, JTextField.class);
      for (String text : new String[]{"s", "scale", "no match", ""}) {
        search.setText(text);
        assertSame(original, panel.getDataGenerator());
        assertEquals(3.5, original.getValue(0));
        assertEquals(-2, original.getValue(1));
      }
    });
  }

  @Test
  void allDisplayedNamesRemainFindableWhileTyping() throws Exception {
    var menus = Core.getDataGeneratorCollections();
    var missing = new java.util.ArrayList<String>();
    for (var index : java.util.List.of(menus.getUnary1DMap(), menus.getUnary2DMap(),
        menus.getBinary1DMap(), menus.getBinary2DMap(), menus.getFunctionTerm1DMap(),
        menus.getAnalytic2DMap(), menus.getNoise2DMap(), menus.getImage2DMap())) {
      for (var type : index.get("")) {
        var item = type.getConstructor().newInstance();
        var label = item.getTypeModel().getName().toLowerCase(java.util.Locale.ROOT);
        for (int n = 1; n <= label.length(); ++n) {
          var query = label.substring(0, n).strip();
          var matches = index.get(query);
          if (matches == null || !matches.contains(type)) {
            missing.add(label + " at “" + query + "”");
            break;
          }
          assertEquals(matches.size(), new java.util.HashSet<>(matches).size(), query);
        }
      }
    }
    assertTrue(missing.isEmpty(), missing::toString);
  }

  @Test
  void sineAndCosineKeepDistinctNamesWithTheirSharedHelp() {
    var sine = (signals.functionterm.SineFunctionTerm1D)
        new signals.functionterm.SineFunctionTerm1D().getDefaultInstance();
    var cosine = (signals.functionterm.CosineFunctionTerm1D)
        new signals.functionterm.CosineFunctionTerm1D().getDefaultInstance();
    assertEquals("Sine", sine.getTypeModel().getName());
    assertEquals("Cosine", cosine.getTypeModel().getName());
    assertEquals(sine.getTypeModel().getDocPath(), cosine.getTypeModel().getDocPath());
    assertEquals(0, sine.create(new double[]{0})[0]);
    assertEquals(1, cosine.create(new double[]{0})[0]);
  }

  @Test
  @org.junit.jupiter.api.parallel.ResourceLock(org.junit.jupiter.api.parallel.Resources.LOCALE)
  void lookupAndTextEntryUseTheSameCaseRules() {
    var previous = java.util.Locale.getDefault();
    try {
      java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
      var menus = new DataGeneratorCollections();
      assertTrue(menus.getUnary1DMap().containsKey("imaginary"));
      assertTrue(menus.getUnary2DMap().containsKey("invert"));
    } finally {
      java.util.Locale.setDefault(previous);
    }
  }

  @ParameterizedTest
  @CsvSource({"Sum +,PlusOp", "Difference -,MinusOp", "Multiply x,TimesOp", "Divide /,DivideOp",
      "−,MinusOp", "×,TimesOp", "÷,DivideOp", "SUBTRACT,MinusOp", "add,PlusOp",
      "correlation,CorrelateOp", "convolution,ConvolveOp"})
  void linkedNamesAndChirpletOperatorsSelectTheIntendedBinaryOperation(String text, String type)
      throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      for (var view : java.util.List.of(
          new signals.gui.datagenerator.CreateBinaryOperation1DPanel(new GUIEventBroadcaster()),
          new CreateBinaryOperation2DPanel(new GUIEventBroadcaster()))) {
        view.setListNew(new PlusOp(new ParameterBlock()));
        var selector = find(view, DataGeneratorSelectorPanel.class);
        var field = find(selector, JTextField.class);
        for (int i = 1; i <= text.length(); i++) field.setText(text.substring(0, i));
        assertEquals(1, selector.getList().getModel().getSize(), text);
        assertEquals(type, view.getDataGenerator().getClass().getSimpleName());
        var selected = view.getDataGenerator();
        field.setText("");
        assertSame(selected, view.getDataGenerator());
      }
    });
  }

  @ParameterizedTest
  @CsvSource({"FFT,FourierTransformOp", "AutoCorrelate,AutoCorrelateOp", "autocorrelation,AutoCorrelateOp"})
  void findUnaryByPlotNameInBothDimensions(String text, String type) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      for (var view : java.util.List.of(new CreateUnaryOperation1DPanel(new GUIEventBroadcaster()),
          new signals.gui.datagenerator.CreateUnaryOperation2DPanel(new GUIEventBroadcaster()))) {
        view.setListExisting(new ScaleOp().getDefaultInstance());
        var selector = find(view, DataGeneratorSelectorPanel.class);
        find(selector, JTextField.class).setText(text);
        assertEquals(1, selector.getList().getModel().getSize(), text);
        assertEquals(type, view.getDataGenerator().getClass().getSimpleName());
      }
    });
  }

  private CreateBinaryOperation2DPanel panel() {
    CreateBinaryOperation2DPanel panel = new CreateBinaryOperation2DPanel(new GUIEventBroadcaster());
    panel.setListNew(new PlusOp(new ParameterBlock()));
    return panel;
  }

  private static <T extends Component> T find(Container root, Class<T> type) {
    for (Component child : root.getComponents()) {
      if (type.isInstance(child)) return type.cast(child);
      if (child instanceof Container) {
        T match = find((Container) child, type);
        if (match != null) return match;
      }
    }
    return null;
  }
}
