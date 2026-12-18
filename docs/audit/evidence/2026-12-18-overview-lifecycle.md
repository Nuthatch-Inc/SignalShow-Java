# Reading equations and changing views

December 18, 2026. M4 Pro, JDK 25. The offline build passed 2,164 tests.
The packaged overview, cursor and image checks each passed separately
in one Swing window with a temporary home directory.

## Reach the last term

At 800 × 600 a signed mixture of 16 Gaussians produced 481 characters.
The last line began at 141 px in a field only 32 px high. At 1280 × 800
it began at 56 px. There was no scroll bar and the field could not
receive focus.

The read-only Equation field now wraps, scrolls and allows selection.
The keyboard action for the document end brought the whole final line
into view at both sizes, including its last 17 pixels. All 481 characters
were selectable. A single Gaussian still used just one line. Updating
the source resets the reading position. Tab and Shift+Tab leave the field.

## Return to the same signal

The check deliberately kept the former view and its children reachable
after expanding Magnitude and choosing Histogram. The old view still
pointed to the function. Four thumbnails and the enlarged view still
had data. For a 1024 × 512 complex image they referenced four distinct
sample arrays totaling 16 MiB. For the 256-sample mixture they referenced
8 KiB.

After the fix the old view had no source or child components, and none of
those five plots referenced sample arrays. Switching away from Histogram
also clears both input arrays and the counts. Leaving Profiles releases
its source, image and line. Returning to Plot reopened the same library
object with both channels unchanged in all five cases.

These counts describe references held by detached panels. The library
may still need those arrays. This check does not measure heap reclaimed
by the garbage collector.

## Repeat

Run [the component tests](../../../src/test/java/signals/core/OverviewLifecycleWorkflowTest.java)
with Maven. Compile [OverviewDesktopCheck](../../../scripts/OverviewDesktopCheck.java)
with ImageDesktopCheck and ProjectDesktopCheck against the packaged JAR.
Run OverviewDesktopCheck in a disposable home with the compiled checks
and JAR on the classpath. It uses registered Swing actions, mouse events
and component bounds. Physical keystrokes, spoken feedback and Windows
remain untested.
