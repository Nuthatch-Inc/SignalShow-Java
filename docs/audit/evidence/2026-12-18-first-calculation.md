# From a new signal to a first calculation

A fresh headless Swing build on macOS arm64 with JDK 25.0.1 and offline
Maven 3.9.11 passed 117 focused cases in 13.672 seconds on December 18.
The build included the matching version 3 project reader and writer.
An earlier assembly that paired new grid controls with the preceding
project format failed seven grid reopening cases. All nine grid workflows
passed together after a fresh compilation of the matching sources.

## BUG-108. Starting and choosing an input

New mathematical systems had a blank work area and icon-only actions.
Input thumbnails were unnamed panels. They had neither a keyboard
activation nor an accessible action.

An empty system now offers **Choose an input** and **Choose a unary
operation**. Both use the same calculator actions as the icons. The second
starts with FFT. Clear returns to these choices and hides the previous
operation's settings. Each input has a numbered, named toggle button with
a selected state. Keyboard focus scrolls its thumbnail into view.

For curves and images in 640 × 480 and 960 × 620 editor areas the tests
found both starting controls fully visible. With five source signals,
Enter, Space and an accessible action selected different inputs in turn.
Each result matched both channels of the selected source. A synthetic
mouse press and release still select the intended source in the existing
operation tests.

## BUG-109. Searching without losing an edit

Clearing the Divide filter selected Plus. Replacing Minus with an
unmatched search also selected Plus when the search document cleared its
previous text. Clearing the list selection then raised a null pointer
exception. Searching for the current operation could recreate its default
parameters.

The search now keeps the active object when that type is still available.
A different matching type can still be selected as the student types.
No matches shows an empty list and leaves the current signal or operation
intact. Escape clears the filter. Tests preserve Scale values 3.5 and −2,
exercise both present and missing matches, clear the selection, and
recover a Conjugate operation in a working calculation. Both Bessel names
and their aliases remain covered.

## BUG-110. Keyboard traversal and expression labels

The expression table reserved Tab for cell movement. Moving out required
Control-Tab. The table, formula cells, search controls, library rows and
icon buttons had missing or empty accessible names. Tab and Shift-Tab now
use normal focus traversal. Arrow keys remain available for the formula.

Both signal editors expose names for seven icon buttons, including the
parentheses and arithmetic operators. The expression width follows its
terms. A single 1D Zero term and the equals sign occupied 205 pixels in
the local check. The former 5,000-pixel strip left empty scroll space for
that expression and clipped longer ones. A 37-term sum now exposes its
last cell in a 300-pixel viewport.

## BUG-111. Reaching the bottom of the library

A 500-pixel workspace gave the library a fixed height of 2,500 pixels.
At 128 pixels wide, 32 curves needed 3,200 pixels. The last seven were
beyond the scrolling extent. The list now sizes itself to the rows and
recalculates their heights when its width changes. Tests reach the last
row at widths of 96, 128 and 160 pixels.

Dispatching 100 move events in the 32-row library used to emit 3,200
spurious model updates. It now emits zero. Building a list of 64 eligible
inputs previously marked thumbnails for redraw 2,080 times. Selecting
the last eligible item once after filling the list reduced this to 64.
On a local 160 MiB test heap, 12 warmups followed by 21 measurements gave
medians of 0.714 ms before and 0.072 ms after. The fixture used 64 named
32-sample curves. These timings measure candidate collection, excluding
painting and interaction.

## Repeat the focused run

`mvn -o -Djava.awt.headless=true -Dtest=GridOptionsWorkflowTest,LibraryNavigationWorkflowTest,DataGeneratorSelectionTest,OperationEditingWorkflowTest,MathBesselControlsTest,OperationInsertionWorkflowTest,ThumbnailLifecycleWorkflowTest,OperationReopenWorkflowTest,EditorLifecycleWorkflowTest,SeededSignalWorkflowTest test`

The controls, event listeners, action maps and accessible actions ran
without a native frame. Editor dimensions exclude the library and window
chrome. Physical keyboard delivery, VoiceOver output, operating-system
focus settings and native pixel placement remain separate checks.
