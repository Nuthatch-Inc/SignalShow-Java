# Rectangular image profiles • 18 December 2026

## Reproduction and correction

* In Profiles on a centered 128×64 complex image, changing the horizontal intercept from 31 to 32 threw `ArrayIndexOutOfBoundsException` and left no curve. The same failure occurred at both edges of both axes on wide and tall images. One signed sample lookup per output coordinate now extends the image by zero, as diagonal profiles already did. An axis outside the image, or a steep line passing between every sample, leaves one zero-valued curve and no cyan marker. Moving back recovers immediately. Negative intercepts now read `x = 1y-2`. Existing saved labels stay intact.
* The old marker followed square padding and edges of pixels. Across 5,861 selected centers on 16×8, 8×17, 33×19, 95×64 and 128×64 images with both origins and slopes 0, ±1, ±2 and ±4, 1,470 missed by over 1.5 display pixels. The worst miss was 12.529 pixels. Clipping the equation to the fitted sample grid reduced this to zero misses and a maximum of 0.5 pixel, including rounded raster origins.
* Repeating a direction or channel click rebuilt the curve or image. Edits also reset the curve’s Squared, Logarithm and Unwrap choices. A synthetic phase ramp should read −8.34814 rad at the first sample of a new vertical cut after unwrapping. It silently returned wrapped −2.06496 rad. The curve now retains its own choices while moving the line, independent of the image. The unmodified complex samples remain available to export.
* At 620×510 content size the grayscale key had zero visible height and 45 px of the image panel were clipped. The image can now shrink with the existing preview layout and the lower graph takes remaining height. **Export as 1D** keeps its visible text as its accessible name. Each spinner and numeric field identifies its coordinate and role. The permanent test checks the key, controls and cyan paint at 620×510, 575×485 and 800×600. A separate headless layout probe also found the key and axes fully visible at 540×455.

## Checks and limits

Seventeen of the 29 ImageProfileWorkflowTest cases failed on the earlier code. All 29 passed after the change. They cover both origins, steep lines, single-pixel strips, four channels, editing, resize and ProjectIO. The focused profile run passed 94 tests. The package passed 2,627 tests.

A fresh patch against local Java main `1fc7fa0` passed 480 focused tests in 20 suites with no skips.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ImageProfileWorkflowTest,ImageSampleGridTest,ImageScaleReadoutTest,ImageInspectionWorkflowTest,CursorReadingWorkflowTest,MathPhaseUnwrapWorkflowTest,OverviewLifecycleWorkflowTest,PendingSourceViewWorkflowTest,FourierViewWorkflowTest,ImageEditingWorkflowTest,ImageImportWorkflowTest,ImageExportWorkflowTest,SampledImageOpeningWorkflowTest,MathSampledImagesTest,ProjectIOTest,ComplexDataWorkflowTest,NegativeImageDisplayWorkflowTest,ProfileWidthWorkflowTest,PolarImageWorkflowTest,AnalyticImageHandlesTest test
```

In an isolated headless 512 MiB JVM, after nine warm-ups the median of 41 Swing **Real Part** re-clicks on a 1024×512 image changed from 6.578 ms and 8,484,576 bytes to 0.002 ms and 192 bytes. These are elapsed time and Swing-thread allocations from `System.nanoTime` and `ThreadMXBean`. There is a small cost for changing the line itself. The median of 101 slope-one intercept edits changed from 0.017 to 0.031 ms, with unchanged 31,560 bytes. The bounded sampler visits the full output range. These are local observations without native paint or display latency.

## Packaged check

Open a 128×64 centered complex image in an 800×600 window. In Profiles set `y = 0x+32` and check a flat zero curve, no marker and a visible grayscale key. Enter 3 and resize. Check that the line crosses the selected row. In Magnitude check Squared on the curve only. Change 3 to 2 and click Magnitude again. Verify Squared is still checked on the curve. Switch to `x = 1y-2`, use Export as 1D and reopen its saved project. Expect 64 samples in both complex channels, selected in ascending y from −32 through 31 at x = y−2, with the same centered origin and `[x = 1y-2]` suffix.

Run `python3 scripts/check_desktop.py Profile` after packaging. The check uses a fresh window and home folder. It passed on the built jar, including 384 checks of the cyan paint over three sizes and both channels of the stored curve. Before the final drawing adjustment, the last sample of row 3 was gray at 800 × 600. Aligning the centers with Java2D kept that last pixel cyan. This tested Swing painting and the controls' accessible names. It did not check a physical screen reader.
