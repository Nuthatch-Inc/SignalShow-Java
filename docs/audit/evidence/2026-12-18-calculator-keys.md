# Keyboard edits in SignalShow expressions

December 18. In both signal editors, typing minus did nothing in the expression
row. On keyboards with Backspace as the main deletion key, removing a term
required the toolbar or a forward Delete key. The buttons for removing a
library item and an expression item also needed distinct names.

## What changed

The signal calculators share their button actions with the existing expression
key map. Minus subtracts. The numeric keypad adds, subtracts and multiplies.
Both deletion keys activate **Delete from expression** in editable signal and
operation rows. The equals marker keeps this action disabled. The accessible
description gives the arrow and deletion keys. **Remove from library** still
acts on the whole item.

## Repeat the check

1. In 1D, enter a constant of four. Select it in the expression row, press
   minus and enter another constant of two. Check the result of two.
2. Press Backspace to remove the second term, then forward Delete to remove
   the operator. The remaining signal returns to four.
3. Repeat with a 2D XY term. Choose XY for the new term when prompted. Try
   the numeric keypad. Enter a negative amplitude and use Backspace inside
   its field. Check that the expression is intact.

Run `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=CalculatorKeyWorkflowTest test`.
Sixteen of the 20 new checks failed on the old controls. All 20 passed
after repair. They include modified keys, disabled and read-only controls,
negative numbers with unfinished exponents, and simulated text
composition. The package passed 2,548 tests.

The [desktop script](../../../scripts/CompoundDesktopCheck.java) reopens
saved 1D and 2D expressions, removes a term by button, adds a minus by
key and repairs the expression using Backspace. The center returns to
10.25. Selecting the equals marker disables the expression button. The
library removal still selects the original signal with center 19.25.
Run `python3 scripts/check_desktop.py Compound` after packaging.
These are Swing events in a disposable app window. Physical keyboard layouts,
input methods, and spoken feedback remain separate checks.
