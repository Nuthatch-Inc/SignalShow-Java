# Revisit a calculation without rebuilding it

December 18. In a Swing window, a 512 × 256 FFT changed identity on
all 40 selections of an unchanged expression. Entering Plot of Result
and returning to Edit System each replaced it again. The cursor moved
to the closing parenthesis, leaving a blank area where the options
had been. These were changes to the selected view, with identical data.

## What changed

An editor compares input objects, operations and infix tokens before
publishing a new expression. A parameter change invalidates the cached
output explicitly. The existing checks of linked input revisions and
reclaimed results still run. The preview skips a redraw if it already
shows that output ID. No extra image is held.

Returning to the open editor restores the selected column. For example,
the inverse checkbox stays available after looking at the spectrum.
A newly opened project still places the insertion point at the end.
Choose **Edit operation** on either parenthesis around a unary group
to move to the matching operation. The button uses the existing chooser
area. The 800 × 600 check reaches the saved sharper bicubic setting.

## Local comparison

Use a 1024 × 800 window and a zero-centered complex image with real
samples (k mod 17) − 8 and imaginary samples (k mod 7) − 3 in flat index
order. Create a 2D mathematical system, starting with FFT. On the
event dispatch thread, repeat the selection sequence 2, 3, 4, 1 in
the horizontal expression. These are the left parenthesis, image, right
parenthesis and FFT. Call getFunction after each selection. Compare
the object with the previous result. After 12 warm selections, time
40 and count thread allocation with ThreadMXBean.

| Selection, M4 Pro and JDK 25 | Earlier package, 69f2fd1 | Revised |
| --- | ---: | ---: |
| New results | 40 | 0 |
| Median duration | 7.375 ms | 0.065 ms |
| Median allocated | 6,426,104 bytes | 2,872 bytes |

Both view changes also kept the output. These timings cover synchronous
selection and result access. They exclude subsequent drawing. The
revised package reproduced the staged result of 0.071 ms per selection
and the same median allocation.

## Regression checks

[OperationEditingWorkflowTest](../../../src/test/java/signals/gui/datagenerator/OperationEditingWorkflowTest.java)
failed the four new checks on the earlier code. Both dimensions now
preserve the result when browsing, refresh after source and parameter
changes, select nested operators correctly and clear incomplete results.
[RotationDesktopCheck](../../../scripts/RotationDesktopCheck.java) and
[CircularDesktopCheck](../../../scripts/CircularDesktopCheck.java) cover
the two entry paths in Swing, including [different grids](2026-12-18-circular-products.md).
The combined build passed 2,346 tests and thirteen desktop checks on
macOS. The runs used disposable settings and in-process Swing actions.
Physical keys, VoiceOver and Windows remain separate.

```sh
mvn -o -B -ntp -Djava.awt.headless=true package
python3 scripts/check_desktop.py Circular Rotation Fourier Translate Project Cursor Overview Image Handle Noise Wave Impulse Peak
```
