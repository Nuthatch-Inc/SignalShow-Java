# Narrow peaks and filter edits in the frequency demos

December 18, 2026. Generated arrays and headless Swing on macOS. The source baseline was `dda9dad`. A fresh temporary copy including the high-depth image import work passed all 270 targeted tests in 17 suites without skips.

## What students could see

- A 1024×512 constant should contain only DC. Both 2D demos displayed a maximum spectrum intensity of 0 out of 255 at 256 and 178 pixels, with the origin at the center or corner. A signed (−4, +7) tone peaked at 64 to 66. Both now peak at 255 at their actual locations. A 32×16 tone on the low cutoff of 8 painted RGB (65, 66, 65) under a dark outline. It now paints (205, 205, 255). The mid cutoff of 24 paints green. Moving the cutoff changes the tint and the reconstruction together.
- A constant 255×511 image had 130,299 of 130,305 bins above half brightness. Its strongest nonzero-frequency amplitude was 1.51 × 10⁻¹⁶ of DC. Exact zero mapped to −100, and rounding residuals occupied the bright end of the log scale. Across nine sizes from 9×7 through 1031×123, constant and single-tone residuals reached at most 4.13 × 10⁻¹⁶ of the peak. The two demos now give amplitudes 240 dB or more below the strongest bin a common dark level. The 255×511 constant has one bright bin. With a genuine adjacent tone at 10⁻¹¹, 10⁻⁸ or 10⁻⁶ of DC, brightness is 21.25, 85 and 127.5 out of 255 before byte conversion. At 10⁻¹⁴ the preview is dark and the tone remains in the transform. The optional FFT logarithm, calculation, input and export stay independent of this display limit.
- In 1D and 2D, selecting the active Low Pass or Ideal button changed half-width 3.5 to 32. A blocked +5 tone returned at full amplitude. Switching to High Pass lost the same edit. Complementary pairs now retain all parameters. A different shape or a switch between single and double peaks keeps the existing defaults. A valid typed edit survives the switch. An unfinished exponent restores the last committed width. In-session reopening and duplicate models preserve the active choices.
- Both 2D previews use the strongest original magnitude at each fitted pixel. The red filter gain and the band tint use that same bin. At width 1024, frequencies 8 and 9 can share one pixel. With half-width 8.5, swapping the stronger tone changes the filter overlay from white to cyan and the band from blue to green. The lower tone still passes when hidden by the stronger one. Grayscale changes persist when switching output channels or resizing. Altering the filter refreshes the range.

## Measurements and limits

Median of eleven operations on Swing after five warmups with a 768 MiB heap and a 512×256 tone. Includes painting the axes to an in-memory image. Allocated bytes are from the event thread.

| Action | Original ms | Revised ms | Original MB | Revised MB |
| --- | ---: | ---: | ---: | ---: |
| Change output channel | 6.41 | 3.15 | 14.21 | 4.39 |
| Change ideal half-width | 10.07 | 7.33 | 21.58 | 13.49 |
| Change Locations cutoff | 12.44 | 12.51 | 30.91 | 30.94 |
| Resize both views between 613×485 and 1180×690 | 0.59 | 1.71 | 0.34 | 2.79 |
| Select active Low Pass again | 10.42 | 0.09 | 21.68 | 0.04 |

Rebuilding bin choices and tints at the displayed size costs more on resize. At 95×63, channel switching fell from 3.83 to 2.13 ms and resizing rose from 2.27 to 2.29 ms. These local timings exclude the desktop compositor. The benchmark and numerical probes live only in the private test area.

On a 1024×64 impulse, an ideal low-pass filter with half-width 0.5 retained just DC, but the red channel reached only 0 out of 255. The same happened with an empty input. The demos now give DC priority on an exact tie. Empty input shows a red dot, and the impulse shows a white dot at the correct bin in each origin. A stronger neighbor wins by even one representable step. The main FFT still selects the first stored bin on ties. Other bins sharing a pixel can be hidden. The calculation continues to use all samples.

## Reproduction

The new [FrequencyPeakWorkflowTest](../../../src/test/java/signals/demo/FrequencyPeakWorkflowTest.java) failed 21 of 22 tests on the original source and passed all 22 with the changes under a 384 MiB heap. A clean application of the patch passed the wider group below.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=FrequencyPeakWorkflowTest,FrequencyImageWorkflowTest,FrequencyDemoWorkflowTest,FrequencyDemoReopenWorkflowTest,DemoFilterWorkflowTest,DemoControlsTest,DemoLifecycleWorkflowTest,DemoSelectionWorkflowTest,SpectrumPreviewTest,FourierViewWorkflowTest,ImageSampleGridTest,ImageScaleReadoutTest,ImageInspectionWorkflowTest,NegativeImageDisplayWorkflowTest,ImageProfileWorkflowTest,ImageExportWorkflowTest,MathSpectralKernelsTest test
```

For a packaged check, open a 1024×64 constant in 2D Frequency Filtering and 2D Frequency Locations. With the corner origin, look for DC in the lower left of Filtering and in the middle of Locations. Repeat with the centered origin. On an impulse, set the ideal half-width to 0.5 and look for a white dot at DC. On a 512×64 image with eight horizontal cycles, lower the low cutoff from 8 to 7.5. Its tint should move from blue to green. Try a 64-sample +5 complex tone in Filtering, enter half-width 3.5 and choose Low Pass again, then High Pass. Only High Pass should retain the tone. Visit the source and return, then repeat at 800×600.

## Packaged desktop

On the combined build after `fa79535`, all 2,711 tests and all 28
desktop checks passed. [FrequencyImagesDesktopCheck](../../../scripts/FrequencyImagesDesktopCheck.java)
used the application menus and editors with a disposable home, painted
the live panels at 800 × 600 and 1230 × 810, and checked the colors of
the two constants and the eight-cycle tone as the cutoff changed.
The Gaussian scale stayed at 3.5 through Low Pass, a second Low Pass
click and High Pass. The existing 9 × 7 tests checked the complex
reconstruction after reopening. Physical keyboard and screen reader
testing remain separate.
