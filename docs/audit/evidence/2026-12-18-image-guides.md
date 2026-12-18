# Reading image coordinates and moving an aperture

December 18, 2026. SignalShow-Java after `57c39b2`. Generated test images
only. The packaged checks used one disposable Mac window at a time.

## What a student saw

On a centered 16 × 8 image the only lit sample occupied pixels 96
through 111 in each direction. Its guides crossed at (96, 111).
On an 8 × 17 grid the horizontal coordinate was 90 instead of 105.
In the overview of a centered 2 × 2 image, the zero tick was at
255 instead of the center of the lit column at 191.5. On an 8 × 17
image the cursor and label could miss the sample by 7.5 pixels.

The [sample grid](../../../src/main/java/signals/gui/plot/ImageSampleGrid.java)
now accounts for the actual width and height of the fitted image.
The image guides, indexed ticks and cursor use the same cell centers.
The empty margin around a rectangular source has no sample ticks.
The keyboard still advances through the underlying rows and columns.

## Moving a guide

A secondary drag could move the center from −2 to −1. Dragging down
one row and releasing two rows down left a value of 0 instead of −1.
A width handle close to the center could move the center five samples.
An old gesture could move the new origin after a grid change.

The closest guide responds to primary input and keeps the original grab
offset. The release position counts, even when Swing delivers no intervening
motion event. Replacing the term or changing the grid or preview size
ends the gesture. Popup presses, clicks and repeated positions caused
no additional image evaluations. Radii and analytic half-widths retain
fractional values. Sampled images keep integer dimensions and pixel
positions. With an even dimension the center guide bisects the footprint.

The [22 guide regressions](../../../src/test/java/signals/core/AnalyticImageHandlesTest.java)
all failed against the earlier code. The rendered pixels, text fields,
weighted rectangle, circular and annular apertures, imported 5 × 3 and
6 × 4 images and their values now agree. Six of eight [grid checks](../../../src/test/java/signals/core/ImageSampleGridTest.java)
failed before the coordinate and cursor repair. The revised checks compare
the highlighted sample to the ticks and cursor across seven image cases.
Five extra [keyboard cases](../../../src/test/java/signals/core/CursorReadingWorkflowTest.java)
exercise rectangles with one odd and one even extent.

## Compact windows and files

At 800 × 600 Help pushed the entire aperture out of view. At 1024 pixels
only part of the rectangle and one parameter column could be seen.
The aperture and Image editors now stack Help, keep two labeled fields
per row and resize the preview without changing sample data. The
[desktop check](../../../scripts/HandleDesktopCheck.java) verified the
visible bounds, help and movement at 800, 1024 and 1280 pixels wide,
including the 195-pixel compact and 256-pixel full previews.

Move the rectangular aperture on a 32 × 16 grid from (−4, 2) to (−2, −1).
The check compared all 512 complex values through Plot, Save Project and
Open Project. The [TIFF check](../../../scripts/ImageDesktopCheck.java)
also exercised Load Image in the 800 × 600 window. The linked threshold
matched 16384 expected values and the independent export reader checked
both channels. No signal definition or grid arithmetic changed.

All 2255 tests passed in the offline package. Handle, image, noise and
cursor desktop checks passed in the resulting build. Native checks use
local component events. Physical pointing devices, speech and Windows
remain unverified. Next compare the controls of continuous noise
distributions with the displayed equations and their saved samples.
