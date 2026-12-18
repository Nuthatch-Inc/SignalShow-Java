# Repair an unfinished signal in 1D or 2D

December 18, 2026. Apple silicon Mac, JDK 25, baseline `9cadb8b`.
Both source editors now preserve unfinished groups and identify the
affected channel. The editor stays available while result views, new
operation inputs and exports wait for complete expressions.

## BUG-127. An unclosed signal could still supply samples

Start with a signal whose values are 3 + 4i. Create a squared magnitude
calculation. In the original signal put an opening parenthesis before
the only term and leave it unclosed. The previous version rejected the
project file but still offered the signal as an input. It still returned
an intensity of 25. A missing operand could instead produce a zero part.

The [signal](../../../src/main/java/signals/core/Function.java) checks
both channel expressions before offering samples to a calculation or
export. The operation cache, input menu, picker, editor views, library
thumbnail and accessible label follow the same availability. An empty
channel still contributes zero. The edit tabs stay enabled. Closing the
group restores the existing links, including copies of the same input.

## BUG-128. An opening parenthesis disappeared after switching parts

Delete the sole image term and insert an opening parenthesis. Switching
to the other channel and back could replace that parenthesis with a zero
term. The [2D editor](../../../src/main/java/signals/gui/datagenerator/CreateFunctionPart2DPanel.java)
now inserts the standard zero term only when the whole strip is empty.

## Verification

- Six checks failed before BUG-127 was repaired. All nine [source tests](../../../src/test/java/signals/core/SourceExpressionWorkflowTest.java)
  passed, including both part choices, both dimensions, blocked downstream
  use, the accessible explanation, duplicate state, no change to a previous
  project, the lone parenthesis and the deliberate empty part.
- All 2,095 tests passed in the full Maven package build. Both packaged
  Swing checks passed in separate temporary homes and exited. In the
  [image exercise](../../../scripts/ImageDesktopCheck.java) the only
  signal became incomplete. The corresponding New Mathematical System menu
  stopped offering it. Both export commands explained the problem. Repair
  restored the menu, the FFT view and every sample, 128 for the curve and
  8,192 for the image. The earlier project, TIFF and plot exercises still
  passed. This checks Swing actions on the Mac. Native input, speech and
  Windows need separate verification.
