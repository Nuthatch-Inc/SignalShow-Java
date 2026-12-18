# Convolution and correlation demos, 18 December 2026

- A centered 32-sample unit impulse and default Cosine should give peak magnitude 1. With Normalize Filter/Reference checked, both demos previously gave about 4.50 × 10¹⁵. The sampled cosine left a tiny residual in its signed sum. A 32 × 16 repeated cosine produced about 9.01 × 10¹⁴. Both now stay at unit amplitude.
- Two centered origin impulses on a 9 × 7 image should peak at stored index 31. Playback put Convolution at 40 and Correlation at 22. Wrapped Fourier completion jumped to 31 and no-wrap completion retained the wrong row. Playback and both completion paths now use index 31. The two 9 × 7 Help examples also pass with Wrap Around on and normalization off.
- Choosing 32 and 16 samples raised an indexing exception. Reversing the inputs failed at completion. A 16 × 8 image and an 8 × 16 image also failed despite matching pixel counts. Setup now shows the sizes and enables OK after a matching selection. If an input changes size later, returning to the demo shows how to recover.

[DemoFilterWorkflowTest](../../../src/test/java/signals/core/DemoFilterWorkflowTest.java) covers both origins, real and complex inputs, odd and even axes, signed sums and channel cancellation. Nine of its 13 cases failed before the changes. [DemoSelectionWorkflowTest](../../../src/test/java/signals/demo/DemoSelectionWorkflowTest.java) exercises the Swing lists, checkbox, descriptions, status, incomplete selection, nonfinite samples and recovery after an edit.

The demo retains its separate real and imaginary normalizations. A zero channel stays zero. A channel whose signed sum is no larger in magnitude than 32 × 2⁻⁵² times its absolute mass stays unscaled and the demo reports that choice. This relative bound handles roundoff left by whole periods and still normalizes tiny positive filters. Rescaling before summation protects subnormal or overflowing mass. The discrete product sum uses the final inclusive sum without allocating intermediate prefixes.

A temporary independent spatial calculation checked 96 generated demos at lengths 32 and 95 and image sizes 9 × 7, 8 × 8, 9 × 8 and 8 × 7. Across 12,224 channel values, the largest absolute error was 5.56 × 10⁻¹⁷ for stepped playback and 2.67 × 10⁻¹⁴ for Fourier completion. The direct path accumulates rounded products. Completion uses Fourier transforms with zero padding when Wrap Around is off. Their rounding differs.

On an M4 Pro with JDK 25 and a 384 MB heap, a 256 × 128 demo step measured 1.09 ms before and 1.16 ms after, with about 2.46 MB allocated in either case. One Gaussian normalization rose from 0.112 to 0.134 ms. Summing 32,768 seeded random values rose from 0.018 to 0.053 ms with no measured allocation. These are medians over 15 batches after 10 warmups. Severe cancellation or overflow can require a slower high-precision replay.

## Watching a calculation at 800 × 600

Each 1D plot needed 821 pixels of width and showed just 613. Both now
fit the 613 pixels. On a 2D example the second image originally showed
161 of 296 pixels of height. Both channel buttons were outside the view.
The images now stack at narrow widths. Their panels measured 601 × 219
and both buttons, axes and color keys were visible. The window also
passed after widening to 1,230 × 810 and returning to 800 × 600.

A completed 1D graph used to say Real Part twice. Now it distinguishes
Input from Filter or Reference and labels the Output. Correlation has
its own name in the library. A grayscale control showed just −3.92 of
a tiny residual. It now shows −3.92E−16. The editor retains the exact
limit when gaining focus. Tests check decimal points and commas and
reopening the number without changing the scale.

Use **Next step** three times to compute the first output after the two
filter positioning steps. **Copy Partial Result** keeps zeros in the remaining
positions. **Finish calculation** uses the existing Fourier path and enables
**Copy Result to Library** for the complete image or curve. Each copy keeps
two independent channels. The editing library can then save the samples as
a project. Returning to the demo still opens the calculation.

A 256 × 256 run at the default 150 ms per position would take about 164
minutes before drawing costs. The old toolbars omitted the finish button.
In a local Swing timing run, the median time spent inside Finish was as
follows. Nine samples followed three warmups. These figures include
calculating and updating the view models. They exclude later repainting.

| Square side | Wrap around | Zero fill |
| --- | ---: | ---: |
| 256 | 6.4 ms | 19.2 ms |
| 512 | 22.9 ms | 81.8 ms |

The test convolved a centered impulse with a cosine in x and an imaginary
sine in y. It compared every copied sample with the original grid. The
largest error was below 1.4 × 10⁻¹⁵. Larger transforms can still pause
the editing thread. Zero fill doubles the transform dimensions.

## Checks

[DemoControlsTest](../../../src/test/java/signals/core/DemoControlsTest.java)
checks stepping through the last position, early copy, speed limits across
Pause and Play, reset, button names and correlation labels. The old controls
allowed a zero delay followed by a negative delay on resuming. The shortest
new timer interval is 16 ms. The Argand plot shares the playback actions.

[ConvolutionDesktopCheck](../../../scripts/ConvolutionDesktopCheck.java)
drives the packaged dialogs. It selects mismatched sizes, checks recovery,
resizes, steps, changes speed, finishes and copies each of the four operation
and dimension pairs. Correlation flips the imaginary coefficient at index
31 from −2 to 2. Convolution leaves it at −2.

A first run of Wave stopped in the test helper while converting partially
loaded Help back to HTML. The helper now reads displayed text under the
document lock. The app itself uses the rendered page. The full offline
package passed 2,396 tests without skips. Physical controls, screen
reader speech and Windows remain separate.
The rerun of all fifteen selected desktop checks passed.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=DemoFilterWorkflowTest,DemoSelectionWorkflowTest,DemoCalculationWorkflowTest,MathDiscreteCalculusTest,CalculusWorkflowTest,DemoControlsTest,ImageScaleReadoutTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Wave Convolution Components Calculus Circular Rotation Impulse Peak Noise Translate Handle Fourier Image Cursor Project
```
