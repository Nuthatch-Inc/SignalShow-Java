package signals.core;

import java.awt.Dimension;
import java.util.Locale;
import javax.swing.*;
import javax.swing.text.DefaultFormatterFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import signals.gui.ParameterEditor;
import signals.gui.plot.ImageDisplayPanel;
import static org.junit.jupiter.api.Assertions.*;

class ImageScaleReadoutTest extends MathAuditSupport {
    private signals.gui.Borders saved;
    @org.junit.jupiter.api.BeforeEach void prepareBorders() { saved=Core.get().borders; Core.get().borders=new signals.gui.Borders(); }
    @org.junit.jupiter.api.AfterEach void restoreBorders() { Core.get().borders=saved; }

    static class Preview extends ImageDisplayPanel {
        Preview() {
            super(new Dimension(256,256));
            setIndices(4,2,true);
        }
        double minimum() { return imageMath.getMinValue(); }
        double maximum() { return imageMath.getMaxValue(); }
        ParameterEditor lower() { return minEditor; }
        ParameterEditor upper() { return maxEditor; }
    }

    @ParameterizedTest @ValueSource(strings={"en-US","de-DE"})
    void scaleKeepsTheExponentAndAnUneditedLimitSurvivesFocus(String language) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var old=Locale.getDefault(Locale.Category.FORMAT);
            Locale.setDefault(Locale.Category.FORMAT,Locale.forLanguageTag(language));
            var preview=new Preview();
            try {
                double small=-3.92582291612345e-17;
                double high=2.718281828459;
                preview.display(new double[]{0,small,0,high,0,0,0,0});
                assertEquals(small,preview.minimum());
                assertEquals(high,preview.maximum());
                var low=preview.lower();
                var field=((JSpinner.DefaultEditor)low.getEditor()).getTextField();
                assertTrue(field.getText().contains("E-17"),field.getText());
                assertTrue(field.getFontMetrics(field.getFont()).stringWidth(field.getText()) <=
                        field.getPreferredSize().width-field.getInsets().left-field.getInsets().right,field.getText());
                assertEquals("Grayscale minimum",field.getAccessibleContext().getAccessibleName());
                assertEquals("Grayscale maximum",preview.upper().getAccessibleContext().getAccessibleName());
                var formats=(DefaultFormatterFactory)field.getFormatterFactory();
                var editor=formats.getEditFormatter();
                try {
                    assertEquals(small,field.getFormatter().stringToValue(field.getText()));
                    assertEquals(small,editor.stringToValue(editor.valueToString(small)));
                    low.commitEdit();
                    assertEquals(small,low.getValue());
                    assertEquals(small,preview.minimum());
                    assertEquals(high,preview.maximum());
                    preview.upper().setNumber(2.5);
                    assertEquals(2.5,preview.maximum());
                } catch (java.text.ParseException ex) { throw new AssertionError(ex); }
            } finally {
                preview.deconstruct();
                Locale.setDefault(Locale.Category.FORMAT,old);
            }
        });
    }
}
