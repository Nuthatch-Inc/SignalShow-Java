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
            decimal.setValue(-12345.625);
            assertEquals(-12345.625, value.get());
            decimal.setText(decimalFormat.format(.125));
            assertEquals(.125, value.get());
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
