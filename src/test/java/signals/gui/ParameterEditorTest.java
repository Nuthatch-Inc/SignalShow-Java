package signals.gui;

import static org.junit.jupiter.api.Assertions.*;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ParameterEditorTest {
    @ParameterizedTest @ValueSource(strings = {"en-US", "de-DE", "fr-FR"})
    void formattedSpinnerChangesReachIntegerAndDecimalModels(String tag) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(tag));
            var seed = new AtomicInteger(1);
            var integer = new ParameterEditor(6, new SpinnerNumberModel(1, 0, 100000, 1), 1,
                    (index,text) -> seed.set(Integer.parseInt(text)));
            var integerFormat = ((JSpinner.NumberEditor) integer.getEditor()).getFormat();
            integerFormat.setDecimalFormatSymbols(symbols);
            for (int n : new int[]{999,1000,1001,12345,100000}) {
                integer.setValue(n);
                assertEquals(n, seed.get());
            }
            integer.setText(integerFormat.format(76543));
            assertEquals(76543, seed.get());

            var value = new AtomicReference<Double>();
            var decimal = new ParameterEditor(6, new SpinnerNumberModel(.1, -100000., 100000., .01), 0,
                    (index,text) -> value.set(Double.parseDouble(text)));
            var decimalFormat = ((JSpinner.NumberEditor) decimal.getEditor()).getFormat();
            decimalFormat.setDecimalFormatSymbols(symbols);
            decimal.setText("0.125");
            assertEquals(.125, value.get());
            decimal.setText("-0.625");
            assertEquals(-.625, value.get());
            decimal.setValue(-12345.625);
            assertEquals(-12345.625, value.get());
            decimal.setText(decimalFormat.format(.125));
            assertEquals(.125, value.get());
        });
    }

    @ParameterizedTest @ValueSource(strings={"en-US","de-DE","fr-FR"})
    void decimalCommitKeepsTheLiveNumberAndCanBeReadAgain(String tag) throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var locale=Locale.forLanguageTag(tag);
            var value=new AtomicReference<Double>();
            var spinner=new ParameterEditor(6,new SpinnerNumberModel(1.,-100000.,100000.,.01),0,
                    (index,text)->value.set(Double.parseDouble(text)));
            var editor=(JSpinner.NumberEditor)spinner.getEditor();
            var symbols=DecimalFormatSymbols.getInstance(locale);
            editor.getFormat().setDecimalFormatSymbols(symbols);
            var field=editor.getTextField();
            for(double number:new double[]{0.927295218,2.214297436,Math.PI/2,Math.nextDown(1.),Math.nextUp(1e-6),1e-5,
                    -0.000125,Double.MIN_VALUE,0.06250000000000001,-12345.123456789, -0.0}) {
                String input=Double.toString(number).replace('.',symbols.getDecimalSeparator());
                spinner.setText(input);
                assertEquals(number,value.get(),input);
                assertDoesNotThrow(spinner::commitEdit);
                assertEquals(number,value.get(),"committed calculation");
                assertEquals(number,spinner.getValue(),"spinner after commit");
                String shown=field.getText();
                assertTrue(shown.length()<=25,shown);
                assertEquals(number,assertDoesNotThrow(()->field.getFormatter().stringToValue(shown)),shown);
                assertDoesNotThrow(spinner::commitEdit);
                assertEquals(number,value.get(),"repeat commit");
            }
        });
    }

    @Test void steppingByTenthsReachesBothBoundsWithoutLongDecimalTails() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var value = new AtomicReference<Double>();
            var spinner = new ParameterEditor(5, new SpinnerNumberModel(0., 0., .3, .1), 0,
                    (index, text) -> value.set(Double.parseDouble(text)));
            var field = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
            for (double expected : new double[]{.1, .2, .3}) {
                assertNotNull(spinner.getNextValue());
                spinner.setValue(spinner.getNextValue());
                assertEquals(expected, value.get());
                assertTrue(field.getText().length() <= 4, field.getText());
            }
            assertNull(spinner.getNextValue());
            for (double expected : new double[]{.2, .1, 0}) {
                spinner.setValue(spinner.getPreviousValue());
                assertEquals(expected, value.get());
            }
            assertNull(spinner.getPreviousValue());
        });
    }

    @Test void invalidPartialEditsDoNotReplaceTheLastValidValue() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var value = new AtomicInteger(2);
            var spinner = new ParameterEditor(6, new SpinnerNumberModel(2, 0, 100000, 1), 1,
                    (index,text) -> value.set(Integer.parseInt(text)));
            ((JSpinner.NumberEditor) spinner.getEditor()).getFormat().setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.US));
            for (String invalid : new String[]{"", ".", "-", "-1", "3.5", "100001", "NaN", "11x", "1,2"}) {
                spinner.setText(invalid);
                assertEquals(2, value.get(), invalid);
            }
            spinner.setText("3.5");
            assertThrows(ParseException.class, spinner::commitEdit);
            assertEquals(2, value.get());
            spinner.setText("0");
            assertEquals(0, value.get());
        });
    }
}
