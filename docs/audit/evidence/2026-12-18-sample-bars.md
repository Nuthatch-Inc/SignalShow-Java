# Reading 1D sample bars, Fourier peaks and offset curves

An input of 16 complex samples rotating four times has one forward FFT peak at bin 4 with magnitude 4 under the default normalization. Dragging the cursor into the right half of that painted bar previously reported bin 5 and a magnitude near 6.28 × 10⁻¹⁶. After resizing, the axis also showed a nonexistent +8 on the centered grid or +16 with the origin at the left. At the last sample the bar could extend beyond the visible graph.

The indexed Bar Plot now centers each bar on the integer sample or frequency bin used by the cursor. The first and last bars fit fully on style change and resize. Axis numbers come from the actual samples. The separate Histogram view keeps its count intervals and their left edges. The Sampling demo uses the centered bars when drawing samples over the input. The FFT help explains the cursor and frequency ordering.

A second failure hid ordinary small signals. On a 640 × 320 plot, alternating 0 and 0.00001 occupied 0.028 pixels after selecting Bar Plot and resizing. Padding now scales with the indexed values and the same change occupies 230.58 pixels, equal to a unit step. The true histogram keeps its count-based padding.

A line alternating between 2 and 3 placed every horizontal label at y = 877 on a 320-pixel plot. A range from −3 to −2 placed them at y = −518. For 101 to 102, every available vertical label was also outside the graph. When zero falls outside an indexed view, the horizontal marks and numbers now occupy the nearer margin. The zero reference stays at its mathematical coordinate. If the normal vertical interval leaves fewer than two visible labels, the upper and lower displayed values provide the scale. Automatic fitting leaves room beside the trace for the numbers. Rendered checks covered centered and corner origins, signed values and π labels at 360 × 174 and 640 × 320.

## Independent checks

- All 19 new tests failed on the previous code. A fresh offline headless run with the patch passed 615 tests across 33 suites. Tested the Bar Plot chooser, keyboard expansion, actual painted peak and pointer drags, arrow keys, odd and even lengths, negative Nyquist, first and last samples, singleton signals, signed and small values, style changes and resizing. Existing histogram, sampling, filtering, cursor and export checks also passed.
- A separate generated test imported 9, 16 or 31 complex samples, resized the grid to 8 or 32 through the 1D toolbar, and edited both channels. Each grid used centered and uncentered origins, then scale and zero-pad at full width or scale by factor at 1.5. All 24 combinations agreed with independent interpolation and direct Fourier sums to 10⁻¹¹ before and after the plot changes.
- The generated samples were r(j) = 0.375j − 2.5 and i(j) = 0.125j + 0.125. Full-width fitting mapped both endpoints. Scale by factor used the physical sample coordinate divided by 1.5 plus the input zero index. Each stored sample contributed its value times max(0, 1 − distance). The Fourier reference summed these complex values times exp(−2πikx/N) divided by √N using physical indices k and x. Checked both real and imaginary results through the direct FFT button, a linked FFT and a project reopen. The sample grid has no recording-rate metadata. No Hz or seconds were inferred.

Run `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=IndexedBarWorkflowTest,OffsetAxisWorkflowTest,PlotTickTest,CursorReadingWorkflowTest,HistogramViewWorkflowTest,SamplingDemoWorkflowTest test` to repeat the focused suite. Native desktop acceptance remains separate.

## Desktop verification

On macOS, the packaged app opened four generated files with Import Complex Samples. The original 16-sample signal produced a single peak in FFT → Magnitude → Bar Plot. At three quarters of the peak's width, the previous build displayed (5, 0) and included +8 on the centered axis. The new build displayed (4, 4) at both quarter positions. The registered arrow actions moved right to 5 and back to 4. All labels were within the 16 valid indices.

The checks ran at 1120 × 840 and 800 × 600 after Swing completed each layout. A signed curve alternating −0.00002 and 0.00003 had a visible bar spread of 546 and 328 pixels respectively. Separate line plots showed their sample marks and endpoint labels of −3 and −2 or 101 and 102. The checks used local Swing events. Physical keyboard and speech output were outside this run.
