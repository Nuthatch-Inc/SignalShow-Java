# Sampling at the last frequency

December 18, 2026. A signal sampled at every point should reconstruct
unchanged. With the Sampling demo open, check **Reconstruct Signal** and
compare the input and the reconstruction. Change **Sampling period** and
press Enter. The filter width counts bins, including half of each bin
exactly on a narrower cutoff.

## What changed

1. At period 1 a 32-point alternating signal lost half its amplitude.
   A full DFT grid stores the Nyquist bin only once. The full-width
   reconstruction now passes it once at full weight. At period 2 the
   lower cutoff has two distinct bins. The half weights there still
   reconstruct a period-four cosine with amplitude one.
2. A 95-point uncentered spectrum placed frequency +47 at −48. Even
   sampling every point removed that frequency. Signed frequencies now
   run from 0 through 47 and then −47 through −1. The same correction
   applies along each axis of the 2D filter demo. For a real cosine on
   15 × 11 samples with frequencies 7 and 5, an ideal radius of 9 should
   pass both peaks. The old filter kept only one. With the Gaussian at
   width 9, the expected real part at index 0 is about 0.05669. It was
   0.03869. Both filters now preserve the expected gain and real output.
3. For 32 points and period 3, a bin passes when its distance from zero
   is less than 32/6. This includes bin 5 on either side and DC, or
   11 bins. The old width of 10 cut the gain at bin 5 in half. The width
   field could say 10 while its spinner still held 32. A period of 64
   even showed width 0 with the last filter still in effect. The period
   now ranges from 1 through the input length. A new period sets the
   width and its next step together. Typing an invalid value keeps a
   custom width. Resizing an input updates an automatic width. A manual
   width survives when the period still fits.
4. When a period does not divide the length, the gap across the ends
   differs from the other gaps. The plot names that gap. For a centered
   32-point grid and period 3, retained indices run from −15 to +15.
   The wrapping gap is 2. This is still a finite comb and a rectangular
   passband with gain equal to the period. Exact recovery is not expected
   for irregular spacing or aliased content.

## Desktop and timing

In an 800 × 600 window both plots formerly showed 613 of 821 horizontal
pixels. Both now fit at 613 × 264. The [desktop check](../../../scripts/SamplingDesktopCheck.java)
uses the menu, selects two inputs, tests the arrows after a period edit,
changes channels, resizes to 1,230 × 810, leaves the demo and returns.
The 32- and 95-point examples retained their selected tabs and manual
widths. Changing the period once recalculates the FFT once.

The following medians cover 15 period changes after five warmups on
an M4 Pro with JDK 25. A cosine sampled every two or four points
alternately ran through reconstruction. These figures include the Swing
update on the event thread and exclude later repainting.

| Samples | Earlier | Corrected | Earlier allocation | Corrected allocation |
| ---: | ---: | ---: | ---: | ---: |
| 32 | 1.65 ms | 1.18 ms | 0.26 MB | 0.14 MB |
| 4,096 | 2.89 ms | 1.26 ms | 2.66 MB | 1.33 MB |
| 32,768 | 7.63 ms | 3.94 ms | 19.63 MB | 9.82 MB |

## Verification

[SamplingDemoWorkflowTest](../../../src/test/java/signals/core/SamplingDemoWorkflowTest.java)
checks each output channel and cutoff weights, rejected edits, saved
settings and resized sources. Four of eight new [frequency filter cases](../../../src/test/java/signals/core/FrequencyDemoWorkflowTest.java)
failed on `b60d47e`. Both origin choices and both shapes passed in the
updated package. These use generated signals. Physical controls and
assistive speech still need a separate check.

```sh
mvn -o -Djava.awt.headless=true -Dtest=SamplingDemoWorkflowTest,FrequencyDemoWorkflowTest,FrequencyDemoReopenWorkflowTest,ParameterEditorTest,PointwiseEditingWorkflowTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Sampling Pointwise Convolution Calculus Translate Image Project Fourier Impulse Wave
```
