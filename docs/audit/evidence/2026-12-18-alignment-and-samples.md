# Comparing different grids and keeping the result

December 18, 2026 · Local build after `626c149`. Checks used generated data.
The Java package passed 2,053 tests and the isolated Swing desktop check on
macOS with JDK 25. No user project or example file was necessary.

## When two inputs have different sizes

BUG-113 left an empty preview and no way to identify the problem. In either
editor the message now includes both sizes. With **Align coordinates** off,
Java pairs equal-sized arrays by position. Turn the option on to keep the
first grid and line up the second input by coordinate. Samples outside the
second grid contribute zero. This step preserves the sample spacing. It
can crop one end and fill the other with zeros. The six binary operations
share this choice. A line and an image still require separate calculations.

Try a centered 32-sample signal and convolve with a corner-origin unit impulse
at zero. The default pairs that impulse with the leftmost stored sample,
moving the answer by 16 places. Turning on alignment puts the impulse at the
first signal's zero. Every real and imaginary value stays in place.

- `CoordinateAlignmentTest` scans the second grid for a matching coordinate
  at each first-grid position. For products and quotients the reference uses
  component arithmetic. For filtering it explicitly sums the circular shifts.
  Nine input pairs × six operations gave 54 project saves and reopens. Both
  channels agreed within 10⁻⁹. Eight other pairs used impulse identities
  within 10⁻¹⁰ and checked that the source arrays still matched their copies.
- In a separate comparison with Chirplet `59edec890`,
  a Java sum with a zero left operand exposed the aligned right operand.
  The two Operation apps' `createInputDirectData` paths used coordinate
  alignment and Math orientation. The comparison reversed Java screen
  rows to obtain bottom-up arrays. For each of the four origin pairs there
  were four lines (32 ← 95, 95 ← 32, 1 ← 8, 7 ← 1) and five images
  (7 × 5 ← 4 × 11, 4 × 7 ← 13 × 3, 16 × 9 ← 9 × 9, 95 × 63 ← 64 × 31,
  1 × 9 ← 7 × 3). All 50,688 values agreed exactly.
- These image heights are odd. At even heights the two centered image
  conventions can place zero a row apart. Java counts the center row from
  the bottom and Chirplet uses the screen center from the top. The Java
  tests exercise even heights independently.

BUG-114 created a separate operation graph for a preview that the library
had already computed. Preview and library now use the same linked result.
BUG-120 labeled both convolution and correlation as multiplication. The
result names now identify the operation and indicate coordinate alignment.

## Filtering cost

Three fresh JVMs per build with a 512 MiB heap. Each process warmed up
15 batches, then measured 21 with a monotonic clock and the calling
thread's allocation counter. Each batch ran five calls for 95 × 63 or one
for 512 × 256. The table shows the median of the process medians per call.
Inputs used four seeded complex channel arrays (seed 1285). Measurements
covered operation creation of the result, excluding UI and file access.

| Image and operation | Earlier ms and bytes | Matching grids ms and bytes | Mixed origins with alignment ms and bytes |
| --- | ---: | ---: | ---: |
| 95 × 63 convolve | 0.844 / 430,912 | 0.836 / 239,400 | 0.844 / 335,288 |
| 95 × 63 correlate | 0.838 / 430,912 | 0.814 / 239,400 | 0.830 / 335,288 |
| 512 × 256 convolve | 7.017 / 8,428,288 | 6.680 / 4,233,992 | 6.742 / 6,331,272 |
| 512 × 256 correlate | 6.990 / 8,428,288 | 6.568 / 4,233,992 | 6.653 / 6,331,272 |

Reusing the private transform buffers saves about 4 MiB per call at
512 × 256. Matching different origins needs another copy of the second
input. The small time differences are specific to this machine and run.

## Changing the spacing of readings

BUG-121 opened a generic plot on the first choice of Data. The load controls
now appear immediately. **Scale by factor** offers a spacing in grid units.
A factor of 2 leaves one interpolated sample between adjacent readings.
**On grid** includes zeros and interpolated edges and excludes clipped
positions. The absolute width stays available when changing modes.
[Text import](2026-12-18-sample-import.md) can pad a short sequence.
Compare the stored samples after padding across applications.

BUG-122 could turn a finite sample into NaN because the following value
was missing. A difference of two extreme values could also overflow on
the way to a finite result. Exact samples now read only their own value.
Tests check a midpoint of zero between −10³⁰⁸ and 10³⁰⁸
through two paths in the sampler.

`ProfileWidthWorkflowTest` uses independently weighted triangle functions.
For the cross-application check, Java and Chirplet used identical stored
arrays and linear interpolation with fitting off. Stored lengths
1, 4, 5, 16 and 31, output lengths 9, 16 and 35, offsets 0, 1.5 and −2,
spacing 0.25, 0.5, 1, 1.5, 2 and 3 and both origins gave 540 cases.
Maximum error across 10,800 values was 1.11 × 10⁻¹⁶, rounded.

## Keeping or removing a result

- BUG-115 gave the export button a file-like name even though it added to
  the library. It could add the same mutable signal in a one-input system.
  **Copy Result to Library** takes an independent copy of both channels.
  Select the original system to save an editable project.
- BUG-123 missed direct additions in separate counters. A fresh desktop
  failed to enable its mathematical system menu after a direct addition.
  Both menus now observe the actual library. A count inspects source types
  without asking the systems to recompute. One additional insertion uses
  the last eligible input without measuring another list of thumbnails.
- BUG-124 offered input insertion after the last usable signal was removed.
  A remaining calculation keeps its source link. After clearing it, the
  editor directs the user to create a signal in the appropriate menu.
  Tests keep a downstream system and an opposite-dimension input in the
  library to check the exclusion. Adding a suitable signal and returning
  to the empty calculation restores insertion.

`OperationEditingWorkflowTest`, `OperationInsertionWorkflowTest`,
`OperationReopenWorkflowTest`, `EditorLifecycleWorkflowTest` and
`LibraryNavigationWorkflowTest` passed all 83 focused checks. The first
full build caught a dependency on a running desktop at editor construction.
Using the input picker for initial availability let the same editor work
independently. The full package then passed with no skips.

`scripts/ProjectDesktopCheck.java` used a temporary home and a real frame.
It checked direct additions, last-item removal, saved projects, damaged
file recovery, shared inputs, copying a computed result, removing the
copy and returning to the linked calculation. The process closed.
The new version 3 reader separately opened five earlier projects from
versions 1 and 2. None acquired alignment or pivot changes. A physical
keyboard, VoiceOver and Windows require their own checks.
