# Resizing imported complex 2D samples

A zero-centered field with value 3 + 4i everywhere should produce just a DC peak. After importing the 32 × 16 field and fitting it to 64 × 32, Java had zeroed all 188 perimeter pixels. The unitary transform put 205.502908 at DC and produced a false peak of 13.634224. The same linked calculation now gives the expected 5√2048 = 226.274170 at DC and zero in every other bin. A 5 × 1 field enlarged to 16 × 8 and a single pixel enlarged to 8 × 8 were completely blank. Both now retain every sample.

The old JAI bilinear operation had skipped locations that needed an edge neighbor. The Data term now fits the original double-precision samples by their pixel centers, clamps to the nearest edge inside the fitted image and leaves padding outside the selected rectangle at zero. The existing rectangle alignment, clipping, y direction, origins and bundled picture path stay in place. Both scale and zero-pad and crop use the same interpolation. No taper control applies. Deliberate zeros in the input still participate in the interpolation.

Older projects with enlarged Data terms recalculate their edges and downstream results. Fractional positions can also gain precision in the interior. The original samples, size and position settings and file format stay unchanged. An 8,533-byte project saved before the correction produced the improved result on reopen and an identical file on a new save. Previously exported text containing actual zeros keeps those zeros.

## Checks

- DataResizeWorkflowTest exercises both origins, a real and imaginary Data term entered through the Swing dimensions and numeric fields, a linked FFT, a saved project, export and reimport. An independent bilinear polynomial tests both modes at displaced and centered rectangles, odd and even shapes, mixed enlargement and reduction, singleton axes, signed amplitude and explicit zero margins. Thirteen of the 14 cases failed before. All 14 passed after.
- Across 20 extra signed ramps the largest absolute error was 434 on the old path, about 1.18 × 10⁻⁷ with a JAI edge-copy hint, and 1.14 × 10⁻¹³ with the new sampler. A separate ten-grid check had at most 5.23 × 10⁻¹⁵ off-DC magnitude for constant signals.
- Two generated signed channels on 14 source and target grids with both origins yielded 52,684 exported values. Against Chirplet’s image Stretch sampler, 5,418 originally differed by more than 3 × 10⁻⁸, with a maximum error of 0.9375. Afterward the maximum was 2.975 × 10⁻⁸, within Float32 rounding. This compares the fitting operation in imagePixels.js directly. Chirplet’s locked acquired-data grids have their own editing rules.
- Offline headless build after applying the patch to a clean copy passed 741 tests in 32 suites. Native controls, physical devices and full application timing were outside this check.

## Local cost of recalculating two channels

Single-process medians for 13 evaluations after nine warmups, clearing the cached channels before each measurement. Values include both result arrays and use current-thread allocation counts. Desktop drawing, file operations and FFT work are excluded.

| Grid | Time before | Time after | Bytes before | Bytes after |
|---|---:|---:|---:|---:|
| 95 × 63 to 128 × 128 | 0.548 ms | 0.254 ms | 1,284,064 | 264,512 |
| 256 × 128 to 512 × 256 | 2.078 ms | 0.645 ms | 6,912,480 | 2,105,664 |
| 512 × 256 to 256 × 128 | 1.777 ms | 0.151 ms | 3,187,136 | 528,704 |
| 32 × 16 to 512 × 256 | 2.400 ms | 0.547 ms | 8,446,736 | 2,105,664 |

To repeat the permanent checks, run `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=DataResizeWorkflowTest,MathSampledImagesTest,MathSampledPlacementTest,ImportedSamplesEditingWorkflowTest,ProjectIOTest,FourierViewWorkflowTest test`.

## Packaged desktop

The full offline build on macOS with JDK 25 passed 2,809 tests. All 32 desktop checks passed in disposable homes. To repeat this case run `python3 scripts/check_desktop.py Resize` after packaging.

The Resize check loads both channels through the file chooser, edits the grid and the Data controls, then checks every sample and the linked spectrum for both origins. It also reopens the editable project and verifies the exported complex data by reading the file back. A separate compatibility check opened the pre-change project through the desktop menu. All 2,048 positions kept their original field value and only the DC peak remained. Saving to a fresh name gave the same 8,533 bytes. These checks exercise Swing controls programmatically. Physical typing, screen reader output and Windows remain separate checks.
