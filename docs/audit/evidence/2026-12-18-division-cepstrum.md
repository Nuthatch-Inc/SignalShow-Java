# Division, cepstrum and editable projects

Checked the local macOS arm64 package with JDK 25 against the
[previous project build](2026-12-18-projects.md), 0c4389e.
The cross-check used the synthetic inputs below and Chirplet bab9476a9.

## Reproduce the differences

**BUG-105.** Divide the two rows [2, 4, 0] and [3, 0, 9] by
[1, 2, 0] and [1, 0, 3]. The right edge of the first row used the
next row's first pixel as its right neighbor and gave 1. With no
centered difference available the result now shows 0. The middle
of the second row still gives 3. Earlier versions also gave 2 at
a pole in a separate signal and missed the ratio 2 + 3i at a
vertical crossing. All three checks failed before this change.

- Default division estimates a removable limit only at a shared zero.
  The estimate uses an interior pair in the same row or, when that is
  unavailable or the denominator difference vanishes, the same column.
  It makes no claim about a unique limit in every direction. A zero
  divisor with no usable estimate displays as zero.
- **Regularize small divisors** computes A times the conjugate of B
  divided by max(|B|², 10⁻¹⁰). This leaves an exact zero masked.
  Choose it for measured pixels whose neighbors may be unrelated.
- A previous large-scale test treated two corners of a 2 × 2 image
  as neighbors across a row boundary. It now tests an interior
  crossing on 4 × 2. A separate corner case checks the boundary.

**BUG-106.** The magnitude cepstrum had a discontinuity at zero and
formed squares before the logarithm. A 10²⁰⁰ pulse could give a nonfinite
answer. In the inverse, an exponent of 709.781 incorrectly gave zero,
and reducing a large angle by an odd multiple of π reversed its sign.
Eleven of thirteen range and policy checks failed in the previous build.

- **Magnitude** takes the natural log after flooring magnitudes at 10⁻¹⁰.
  **Legacy magnitude** keeps the old −100 rule for exact zero.
  The revised log handles extreme finite input without squaring first
  when the square is outside the normal range.
- **Complex** also unwraps the phase in increasing frequency along X,
  then up Y, and removes integer circular delay. The image result can
  depend on that traversal. At an exact null, phase starts at zero.
- An independent echo check pairs a pulse 3 + 4i with a copy at
  quarter amplitude. The log series predicts impulses with weights
  (−1)ⁿ⁺¹ (¼)ⁿ / n at multiples of the echo lag. All twelve tested
  grids and origin combinations agreed within 10⁻¹¹. The inverse
  retained the echo and removed the common shift, within 10⁻¹⁰.
  Inverse after Magnitude cannot recover the discarded phase.

## Comparing implementations

A local packaged Java probe with Random seed 8234 passed identical
complex arrays to the 1D operations in the two checkouts. Lengths were
1, 2, 3, 7, 8, 16, 31, 32, 64, 95, 128, 257, 1024 and 2048 at both
origins. Real and imaginary inputs were uniform on [−1, 1). Divisors
cycled through scales 0, 10⁻⁶, 10⁻¹⁰, 2 × 10⁻⁵, 10⁻⁵ and 1.
Across 44,592 real and imaginary values the largest absolute differences
were 4.37 × 10⁻¹¹ in regularized division, 1.50 × 10⁻¹⁵ in Magnitude
and 4.33 × 10⁻¹⁴ in Complex, rounded up. The largest error divided by
max(1, |Java value|) was below 1.76 × 10⁻¹³. These tests used CPU math.

## Memory and time

The logarithm or exponential and the inverse FFT now reuse both spectrum
arrays. Each FFT stages the complete current row or column before writing
its output. The input belongs to the source and stays untouched.

| Image | Operation | Earlier ms | Revised ms | Earlier bytes | Revised bytes |
| --- | --- | ---: | ---: | ---: | ---: |
| 95 × 63 | Magnitude | 0.596 | 0.593 | 319,832 | 128,224 |
| 95 × 63 | Inverse | 0.700 | 0.666 | 319,832 | 128,232 |
| 95 × 63 | Complex | — | 0.640 | — | 128,232 |
| 512 × 256 | Magnitude | 5.249 | 5.322 | 6,318,568 | 2,124,176 |
| 512 × 256 | Inverse | 7.453 | 7.885 | 6,318,568 | 2,124,184 |
| 512 × 256 | Complex | — | 7.972 | — | 2,124,184 |

Local observations, each the median of three JVM medians. Each used a
512 MiB heap, 15 warm-up batches and 21 measured batches. The smaller
image used five calls per batch, the larger one. Both read the two
output arrays after applying the operation to centered synthetic noise.
Allocated bytes came from the thread counter and exclude drawing.
The larger image saved about 4 MiB per calculation. Its inverse took
about 0.43 ms longer in this run.

## Project checks

Version 2 stores division and cepstrum options, Poisson sampling and
the Phase Detour seed. Version 1 opens with its previous defaults and
Legacy magnitude. For compatibility the test includes a small version 1
calculation made by 0c4389e. It still gave −100 at the origin after a
second save. Two earlier Swing files reopened, a 256-sample complex
exponential and a linked root with 5,985 exact values. Older builds
cannot open the new format.

The packaged Swing test opened Complex Poisson Process through its menu,
saved and reopened the signal, then used the same input twice in a
regularized quotient and applied Complex. Both channels and the shared
reference survived the second round trip. The complete package passed
1,930 tests. The Swing integration check runs separately in one disposable
instance. It used its own controls and verified exit. Physical keyboard
interaction, VoiceOver and Windows remain open.

```sh
mvn -o -Djava.awt.headless=true -Dtest=DivisionModeTest,MathDivisionZeroCrossingTest,MathScaledComplexTest,CepstrumModeTest,CepstrumRangeTest,MathSpectralKernelsTest,ProjectIOTest test
```

See [build instructions](../../../BUILD_INSTRUCTIONS.md) for the packaged check.
