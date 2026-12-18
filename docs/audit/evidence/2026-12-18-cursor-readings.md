# Reading the selected sample

December 18, 2026. Mac, M4 Pro, JDK 25. The offline package passed
2,161 tests. [Cursor tests](../../../src/test/java/signals/core/CursorReadingWorkflowTest.java)
and [desktop actions](../../../scripts/CursorDesktopCheck.java) use generated
values. The existing ImageDesktopCheck also passed on this package.

## Four plots by keyboard

In Plot, tab to Real Part, Imaginary Part, Magnitude or Phase. Enter or
Space expands the selected plot. Activate Show cursor. Use the arrows
while focus is on the cursor toolbar. Escape or Return to four plots
restores the overview. The toolbar now names the icon buttons. The
selected panel has a focus outline and requests focus when you return.

Compile CursorDesktopCheck, ImageDesktopCheck and ProjectDesktopCheck
against the jar. Run CursorDesktopCheck in a disposable home with those
classes and the jar on the classpath. All four panels expanded and
returned for curves and images with both origins. This checks Swing
bindings, local events, visibility, accessible names and readings in one
test window. Physical key presses, platform focus policy and spoken
feedback remain unverified.

## Where the sample comes from

- Number the pixels of a 16 × 32 image from 1 to 512 in row order.
  A centered image in a square view has eight empty columns on each
  side. At y = 0 a cursor moved one column too far left used to show
  240, the end of the preceding row. It now stays at x = −8 with value
  241. The other edge gives 256. The readout and guides use the same
  clamped sample, including after dragging through a margin.
- All 2,048 coordinates matched their expected values across 16 × 32
  and 32 × 16 images with both origins. A fresh cursor opens halfway
  across the actual image. Arrow steps stop at each edge.
- A 1D reading of 0.0004007168458781362 formerly appeared as 0. The
  compact label shows 4.007E-4 and the tooltip and accessible description
  preserve the digits. Overlaid curves with different origins use the
  same physical coordinate. Phase readings retain their π unit. Eight
  pre-existing assertions expected a stray closing parenthesis. Their
  punctuation was corrected with the numerical checks intact.
- A histogram of 0 through 30 with a second 30 used to fail at 30.
  The cursor now selects the last bin, with count 3. Changing from 30
  bins to 3 keeps the cursor on the last interval, with count 12.
  Histogram bars for constant data now have nonzero width. Zero, −1
  and 0.00004 each showed all 32 samples in one bin.

The remaining overview checks concern long equations, memory during
repeated view changes and physical access on other platforms.
