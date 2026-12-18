# Frequency Locations and frequency filtering in both dimensions

18 December 2026. Generated signals, rendered overlays and packaged Swing windows.

- On a 9×7 constant of 2 − 0.25i, DC alone reconstructed zero. Low without DC retained the constant and excluded the +1 vertical tone. A 9×1 image raised an indexing exception. The centered frequency image now locates zero at column ⌊width/2⌋ and stored row height − 1 − ⌊height/2⌋ for either source origin. DC alone uses the channel means. A 9×7 and 9×1 both return 2 − 0.25i. Low alone excludes it.
- An inner radius of 8 could appear in the editor when the calculation still used 3 and the outer radius was 6. Both spinners now enforce 0 < low cutoff < mid cutoff ≤ 10000. The low band includes the first cutoff, mid includes the second and high contains larger radii. DC remains separately selectable.
- The 32×16 preview drew the high band inside a 32-pixel square at the upper left and centered the circles between samples. The overlay now uses the fitted sample grid, updates when resized and stops at the edge of the image. The controls name the color of each band.
- Filtering an empty image or unit impulse at 32×16 produced 512 NaNs in 512 display values. A shifted impulse at 9×7, 31×15, 95×63, 129×31 and 257×65 expanded roundoff of 3.3 × 10⁻¹⁶ to 1.33 × 10⁻¹⁵ in log magnitude across the full color range. Flat nonzero spectra now have uniform full intensity, empty spectra have zero intensity. The flat check uses 64 times the spacing at 1 in the log preview only. Filtering uses the original transform.
- In 613×485 content both result images were entirely clipped. Filtering also hid the Width spinner for Gaussian Band Reject. Both frequency demos now place a single column of controls beside the views. Images stack on narrow screens and go side by side when there is room. Both 1D plots use the available width.

[FrequencyImageWorkflowTest](../../../src/test/java/signals/demo/FrequencyImageWorkflowTest.java) covers signed modes, exact cutoff bins, both origins, row and column strips, reopening a duplicate, edit limits, finite previews and repeated width changes. The overlay test samples colors within the displayed 32×16, 17×33 and 33×17 images, including both signs and empty margins. The unchanged program failed 14 of 16 cases. All 16 passed with the changes.

A 512×256 Swing probe timed nine actions after four warmups per control, with a 384 MiB heap. DC toggles fell from 12.72 to 6.70 ms median and 31.59 to 15.82 MB allocated on Swing. Low toggles with DC enabled fell from 13.84 to 3.88 ms and 30.53 to 11.64 MB. Neither recomputes the higher bands. With DC alone, a low cutoff edit went from 12.45 to 8.50 ms. These local measurements include display preparation and exclude asynchronous painting.

## Entering a filter in either dimension

The first packaged exercise looked for Width. The ideal low-pass field
actually said b. A value of 2 passes frequencies within two bins of
the center with half gain at the edge. We now call it **Half-width**.
The Gaussian uses **Scale**. **Peak offset** sets the distance of each
band center from the middle. **Band width** sets the full span of an
ideal band. **Band scale** sets the Gaussian denominator. A zero
denominator produced undefined values at the peaks in both dimensions.
The controls now reject it and restore a valid committed value on Enter.

The [packaged check](../../../scripts/FrequencyImagesDesktopCheck.java)
verified a 95-point real signal at its highest pair of frequencies. On
9 × 7 images, the DC-only result was 2 − 0.25i, with the constant
removed from the low band when requested. Ideal low-pass with half-width
2 preserved the constant and the vertical mode at frequency 1. Both
origins, reopening a demonstration, changing channels and returning from
1,230 × 810 to 800 × 600 passed. The desktop exercise uses Swing actions
in the app’s own test window. Physical input and speech remain separate.

[MathExtremaTest](../../../src/test/java/signals/core/MathExtremaTest.java)
also caught an incorrect positive maximum on zero and negative arrays.
The helper now compares against actual samples. It returns NaN for an
empty array. The flat-preview rule above remains necessary when the
range is zero. The integrated package passed 2,463 tests without skips.

```sh
mvn -o -Djava.awt.headless=true -Dtest=FrequencyImageWorkflowTest,FrequencyDemoWorkflowTest,MathExtremaTest,MathSpectralKernelsTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py FrequencyImages Sampling Convolution Pointwise Calculus Export Image Cursor Fourier Project Handle
```
