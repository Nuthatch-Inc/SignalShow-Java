# Rectangular images in linked Convolve and FFT · December 18, 2026

A 640 × 480 complex image took 88.80 ms to convolve with a shifted impulse and inspect with FFT. Even the larger 1024 × 512 grid took only 45.82 ms. Both 640 and 480 previously paid for a padded Bluestein convolution on every row or column. Repeated inspection of a cached answer was already fast.

## Change

For a length N = dB with B a power of two of at least four and d an odd integer from 3 through 15, split the signal by its index modulo d. Compute d independent length-B FFTs with the existing butterflies. Output bin k combines the k mod B bin from each block r with phase ±rk/N turns. The sign follows the transform direction and the existing final divisor still uses the original sample count. The factor limit bounds the last sum to 15 terms. The plan keeps the permutation, twiddles and two scratch channels local to this calculation. No new global cache or per-row allocation. Power-of-two axes and all other arbitrary lengths follow their existing paths.

## Generated signal and measurements

On macOS arm64, JDK 25.0.1, headless 384 MiB heap, three pairs of fresh JVMs timed the linked OperatorSystem2D computations. Each grid had four warmups and seven measured evaluations per JVM, dropping both calculated outputs between evaluations. Values below are medians of run medians. Current-thread allocated bytes count result and temporary arrays together. Painting, file I/O and application startup are excluded.

| Image | Before, ms | After, ms | Allocated bytes before → after |
| --- | ---: | ---: | ---: |
| 96 × 64 | 0.832 | 0.340 | 333,008 → 313,928 |
| 320 × 192 | 17.595 | 4.040 | 3,127,584 → 3,010,344 |
| 480 × 240 | 24.443 | 15.918 | 5,718,056 → 5,613,272 |
| 640 × 480 | 88.802 | 33.977 | 15,100,784 → 14,872,688 |
| 768 × 384 | 88.023 | 19.395 | 14,512,496 → 14,286,464 |
| 512 × 256 | 10.110 | 9.548 | 6,334,088 → 6,334,088 |
| 513 × 257 | 54.893 | 55.349 | 6,666,752 → 6,666,752 |
| 1024 × 512 | 45.817 | 45.335 | 25,245,392 → 25,245,392 |

The last three rows retain their previous algorithms. Their timings reflect local variability. Cached re-reads took 4–9 µs. A separate forward 96-sample 1D FFT fell from 4.902 µs and 11,560 bytes to 0.985 µs and 5,200 bytes. Every tested small factor improved, including the shortest block of four samples. The 65,537-sample prime still allocated 10,486,088 bytes.

The image probe convolved a unit complex tone at (3, −5) with an impulse of amplitude 0.5 − 0.75i at (9, −4), then took the normalized forward transform. A direct shift and complex product predicted every output, including the single spectrum peak and its phase. All ten grids agreed within 1.06 × 10⁻¹² after the change. Both inputs were unchanged. The project regression uses a 96 × 60 image, shifts by (7, −4), reopens the linked graph and edits the impulse real part from 0.5 to −1. Both origins, recalculated images and spectra passed.

## Verification

- The focused run passed 361 tests in 15 classes. On the original calculation path, all eleven new impulse cases had rounding error at exact quarter turns. Those cases now match integer real and imaginary components exactly. Direct DFT, convolution, correlation and autocorrelation sums cover both directions, all three normalizations, centered and corner origins, both axes, square plan reuse and mixed arbitrary lengths.
- Independent compensated Fourier sums agreed on 171,432 frequency bins at 321 lengths through 69,632. Maximum absolute complex discrepancy was 2.27 × 10⁻¹⁵, previously 2.31 × 10⁻¹⁵. Random round trips at powers of two from 2⁻¹⁰⁰⁰ to 2¹⁰⁰⁰ covered 230,360 complex values. Maximum error relative to input scale was 1.69 × 10⁻¹⁵.
- A separate SHA-256 comparison matched bit for bit across 3,882,840 channel values in 1,132 transforms outside the new path. Recomputed results on optimized lengths can differ in their last floating-point bits. Saved samples and file formats are unchanged.

```sh
mvn -o -Djava.awt.headless=true \
  -Dtest=MixedRadixWorkflowTest,MathSpectralOperationsTest,MathSpectralKernelsTest,ImportedFftWorkflowTest,FourierViewWorkflowTest,FilteringChainWorkflowTest,CircularProductWorkflowTest,ImageCorrelationReuseTest,CepstrumRangeTest,CepstrumModeTest,FractionalDelayWorkflowTest,FrequencyDemoWorkflowTest,FrequencyDemoReopenWorkflowTest,FrequencyPeakWorkflowTest,FrequencyImageWorkflowTest test
```

## Packaged desktop

The offline Maven package passed 2,781 tests with none skipped. All 30
packaged desktop checks passed on this Mac. Each check closed its windows.
Run `python3 scripts/check_desktop.py Rectangular` after building for
just the new case.

At 800 × 600 the check put a centered 320 × 192 complex grating and
a shifted impulse into the library. It compared the arrays supplied to
Plot of Result and FFT of Result for Convolve and the plot of a separate
linked FFT. The File menu saved and reopened the graph. Changing the
reopened impulse weight by editing its sample in the model changed the
reopened result and left the original unchanged. All 61,440 values in
each view agreed to within 10⁻⁹ in the complex plane. The calculation
used the same shift as the 96 × 60 project case.

These measurements exclude frame rate, latency of physical input and
Windows. The test checks the samples in the active Swing view. It does
not measure the intensity of each painted screen pixel.
