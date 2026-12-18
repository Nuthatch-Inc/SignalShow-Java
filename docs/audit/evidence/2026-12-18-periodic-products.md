# Keeping empty samples empty after a periodic product

December 18, 2026. Generated samples only. Local headless Java and direct Chirplet operation checks. The Java implementation keeps the existing signed axes and raw circular sums.

## A visible wrong answer

On a centered 32-sample grid, put 1 + 2i at x = 2 in A and −2 − 3i at x = 3 in B. Set every other sample to zero. Convolution gives 4 − 7i at x = 5. Every other output has no contributing pair. The previous FFT left residuals up to 6.16 × 10⁻¹⁶. Signum amplified them to full-height peaks at 15 extra positions. Invert showed a false maximum of 1.06 × 10¹⁶. With 95 samples, 94 extra positions appeared. For two dense real curves on a 32-point grid, 30 of 32 imaginary signs were wrong.

The corrected example gives a single 1 − i under Signum and (4 + 7i) / 65 under Invert. Each of 16 generated real, weak imaginary, short-filter and impulse cases at 32, 95, 96 and 256 samples now passes the independent sign checks.

## Which computations changed

Convolve, Correlate and AutoCorrelate share one implementation for vectors and images. The existing FFT remains the main calculation. With at most four nonzero input pairs per output on average, direct accumulation can skip every zero term. A small contribution survives large opposing terms through the finite-add correction used by the running sums. The first implementation missed 10¹⁶ + 1 − 10¹⁶. The existing demo caught it. The updated checks also exercise both signs of a complex 1 − i tap between large opposite samples.

For denser inputs, a real or imaginary channel known to be absent stays zero. A power-of-two rescaling protects very different channel sizes. When both inputs contain very weak components, a second FFT separates the cross terms. With finite windows, the code removes positions outside a containing circular span or the common sample spacing, even across a wrapped edge. A self-conjugate autocorrelation lag is real. The code applies no absolute cutoff to small answers. Numerical cancellation at overlapping samples and irregular holes inside a dense support can still show FFT roundoff.

Reverse Help now explains reflection about position zero with wrapping. For example, 1, 2, 3, 4 becomes 1, 4, 3, 2. On five points, the centered grid gives 5, 4, 3, 2, 1 and the left-origin grid gives 1, 5, 4, 3, 2. The underlying operation was already correct. The two product help pages explain how Finish calculation handles direct and Fourier sums.

## Independent verification

- A fresh applied private copy passed 993 cases from 38 selected classes, no skips, in 17.302 seconds of Maven time with a 512 MiB heap. Forty of 43 new cases failed against the previous source.
- Six Swing editor cases loaded both channels, switched each to scale by factor, changed the spacing to 2 around 3.5, translated left five with wrapping, reversed, convolved with 1 − 2i at x = 2, and checked both resulting signs. The test reads every plotted coordinate, saves and reopens the project, changes scale to 0.5 and checks the original separately. It uses the independent triangular interpolation weights at the wrapped coordinate 7 − x. Both origins passed at sizes 32, 95 and 96.
- Independent sums at each output checked sparse and dense inputs, both axis orientations, unequal grids, alignment, crossed channels down to 10⁻²⁴, very large and subnormal data, and exact self-conjugate lags. A separate generated sweep covered 5,832 circular products on shapes 1–27 by 1–9 with both origins. Maximum absolute discrepancy across 816,480 components was 8.67 × 10⁻¹³.
- Five .ssproj files generated on the prior build opened and resaved byte-for-byte with the new results. Existing linked calculations recalculate. Previously saved independent samples retain their original values.

## Java and Chirplet

The comparison used the executable Chirplet Data, Shift, Reverse, Convolve and Correlate modules at 3a6a58775 with Fit to Dimension off, linear interpolation, zero fill for stored samples, and Wrap with None for products. Java Translate needs its wrap option enabled and Chirplet's product defaults have a separate normalization. Shift by part of a sample was compared to Java Fractional Delay. This comparison exercised the numerical JavaScript modules directly. The browser backend requires its own checks.

Thirteen lengths from 7 to 512, both origins, original records of 5, 8, 17 or 32 samples, factors 0.5, 1, 1.5 or 2.25 and shifts of −5 or 2 produced 832 chains. Each stage compared 271,488 channel values. Data, integer shift and reversal matched exactly. Maximum absolute differences were 1.17 × 10⁻¹⁵ for fractional delays, 3.89 × 10⁻¹⁶ for convolution and 4.44 × 10⁻¹⁶ for correlation.

Independent triangular interpolation and explicit two-tap sums located 239,184 empty components per product. The old Java convolution leaked at 236,328 of them and correlation at 236,276. Both counts are now zero. Chirplet at that revision still leaked into 749 and 756 components in this separate two-tap test. The Java and web releases require separate verification.

## Cost

Timings measure the numerical routine alone. One process alternated the original FFT kernel and the new dispatch on identical fixed inputs. Median of 19 batches after 12 warmups, with max(1, floor(16,384 / grid size)) calls per batch. Allocation measured on the calling thread.

| Input | Original µs | Revised µs | Original bytes | Revised bytes |
| --- | ---: | ---: | ---: | ---: |
| 4,096 impulses | 149.2 | 10.0 | 262,512 | 65,720 |
| 4,096 three taps | 147.2 | 89.3 | 262,512 | 98,512 |
| 4,096 finite windows | 152.7 | 160.6 | 262,512 | 262,720 |
| 4,096 dense complex | 149.0 | 153.6 | 262,512 | 262,592 |
| 4,096 two weak channels | 147.5 | 306.3 | 262,512 | 590,672 |
| 4,095 three taps | 917.4 | 97.8 | 786,936 | 98,488 |
| 320 × 192 dense complex | 3,425.5 | 3,507.2 | 2,003,640 | 2,003,720 |

A short 256-sample three-tap case rose from 7.31 to 11.68 µs while allocating 6,352 bytes, down from 16,752. The two-weak-channel case is the most expensive correction. Its extra transform retains only the needed cross channel during the other pass. No new shared cache or persistent arrays.

## Packaged application

The full Java package passed 2,904 tests. An additional Swing exercise
opened the two Signum and two Invert examples from the earlier build on
32 centered and 95 corner-origin points. It checked the visible equation
in Plot of Result, every channel value and the exact zeros outside
x = 5. A fifth project gave 1, 4, 3, 2 under Reverse. Saving all five
projects to new files gave byte-for-byte matches. The checks passed
again after reopening the new files. The exercise used a disposable
macOS window and locally generated samples.

These results do not guarantee exact cancellation at every position
inside an occupied interval of a dense FFT. The support checks remove
proven empty positions. Genuine small contributions remain significant.
