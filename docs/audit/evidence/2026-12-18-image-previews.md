# Rectangular previews and small sample grids

At 256 × 256, a 512 × 128 pattern of alternating zero and one columns became gray, but its 128 × 512 transpose became solid white. Both should show the same tone when each pair of stripes occupies a single pixel. Grayscale and RGB previews used only the source width to decide whether to reduce. Both now use bilinear interpolation if either axis is too large. The 8-bit sample level is 127 in both directions. A one-to-one or larger ordinary view keeps nearest-neighbor sampling. Bilinear reduction is still a local interpolation, with no guarantee of removing aliasing at every possible scale.

Library and expression thumbnails of 32 × 16 data with one interior black sample had a false black band. All 380 perimeter pixels were black in the 128 × 64 fitted image. With negative-only values the error could be white instead. Enlarged bilinear previews now repeat edge values inside the fitted area. Screen margins and the original data stay unchanged.

The imaging library also inherited the tile size of the input. A 2 × 2 signal generated 16,384 tiny tiles for a 256 × 256 ordinary plot. The preview now uses one tile at that size and caps each tile side at 256 for larger previews. The hint is local to enlargement. It leaves source arrays, export ranges, project data, cursor geometry and the separate peak-preserving FFT path alone.

## Verification

- All seven cases in ImageOrientationWorkflowTest first failed on the code with the Data resize fix alone. They now pass, including actual painted grayscale and RGB plots, both origins, exact levels on a signed ladder, the four quadrants of a 2 × 2 image and both positive and negative thumbnail edges.
- A separate nearest-neighbor check compared every rendered sample with source indices calculated from pixel centers on 102 fits at 128, 256 and 381 pixels. Both versions produced zero mismatches and identical raster hashes.
- A fresh offline headless build passed 485 tests in 31 suites. The cases include raw FFT-bin cursor selection, rendered peak and phase alignment, negative and custom grayscale ranges, RGB channels, thumbnail reuse, image export, complex text round trips and linked calculations. Native desktop acceptance is separate.

## Local drawing cost

Median on the Swing event thread over 13 draws after nine warmups per grid and view. Each draw rendered the same generated field to an in-memory canvas. The 128-pixel thumbnail was invalidated before each draw. The 256-pixel ordinary view recalculated its display on each draw. Counts are bytes allocated on the drawing thread. Cached repaints normally reuse the thumbnail. Timing varies with JIT and other work.

| Input and view | Time before | Time after | Bytes before | Bytes after |
|---|---:|---:|---:|---:|
| 2 × 2 plot | 49.58 ms | 1.23 ms | 102,147,360 | 1,691,352 |
| 4 × 2 plot | 10.52 ms | 0.57 ms | 25,994,624 | 1,175,304 |
| 1 × 16 plot | 0.77 ms | 0.13 ms | 1,761,472 | 196,448 |
| 128 × 512 plot | 1.52 ms | 1.46 ms | 2,178,584 | 2,191,912 |
| 2 × 2 thumbnail | 10.22 ms | 1.64 ms | 21,006,272 | 659,488 |
| 32 × 16 thumbnail | 1.06 ms | 0.33 ms | 433,480 | 555,512 |
| 95 × 47 thumbnail | 0.31 ms | 0.40 ms | 633,448 | 621,624 |

The cost of copying edge values varies by shape. A 32 × 16 thumbnail rebuild now allocates about 122 KB more, and a 95 × 47 thumbnail took about 0.09 ms longer in this run. The largest savings are on the small teaching matrices.

Run `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ImageOrientationWorkflowTest,ThumbnailWorkflowTest,ImageScaleReadoutTest,NegativeImageDisplayWorkflowTest,FourierViewWorkflowTest,SpectrumPreviewTest,ImageExportWorkflowTest test` to repeat the focused checks.

## Packaged desktop

The full offline macOS build on JDK 25 passed 2,816 tests and all 32 desktop checks. A separate Swing check imported four generated complex text files through the menu in a 1160 × 850 window.

- The real Plot panel fitted 512 × 128 stripes into 175 × 43 pixels. Transposing the input produced 43 × 175 pixels. A comparison of the panel rasters found 7,482 differing values before the fix and zero afterward. Each transform had only two peaks of magnitude 128, at DC and Nyquist.
- The 2 × 2 grid appeared in a single tile on the 175-pixel panel. The four quadrants had levels 0, 85, 170 and 255.
- A 32 × 16 field with an outer value of 4 and a central value of 2 produced a white perimeter around a dark center. Both the library renderer at 145 × 145 and the Data cell painter at 128 × 128 preserved the corners. Complex text export and reimport preserved all 512 real samples.

These are application and raster checks. They exclude physical input, speech and Windows.
