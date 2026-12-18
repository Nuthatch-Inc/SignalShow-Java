# Reading a calculated plot, December 18

## What a student sees

The earlier result of a saved inverse transform of a rotation read
`FFT{ Rot{math fixture} }`. It hid the direction, scaling and every
rotation choice. [TransformLabelTest](../../../src/test/java/signals/core/TransformLabelTest.java)
failed 13 of 14 checks against that build. The one passing check preserves
an old label on a sampled copy. All 14 now pass. A live plot or a new copy
identifies the settings. Reopening an older editable recipe recalculates
the label. A previously sampled file keeps its text.

- For a length of 32, repeat 1, i, −1, −i. With **Divide by √N** the
  forward peak is at 8 with height √32. The inverse of this same input
  has a peak at −8. **No Normalization** gives a height of 32 in either
  direction. **Divide by N** gives 1. Pair the latter two choices or use
  the default twice to reconstruct the input.
- A 16 × 8 image with four cycles to the right and one down has its
  forward peak at (4, −1) with zero-centered axes. The divisor uses all
  128 pixels. **FFT of Result** applies one more forward transform with
  the default normalization.
- A nested result identifies a signed angle as small as −0.0004°,
  the direction assigned to positive angles, the pivot and the
  interpolation method. The previous [rotation tests](2026-12-18-rotation-and-previews.md)
  covered the controls. This pass also checks the displayed plot text.

## Comparison on generated arrays

Used the Java package based on `3e57e75` and Chirplet modules at
`8433d55cd`. For a zero-based flat index k in the Java raster, set the
real channel to (1 + (173k mod 471)) / 512 and the imaginary channel to
−k/8192 − 0.25. Use lengths 2, 31, 32, 95, 96 and 97, then shapes 8 × 5,
16 × 8, 95 × 64, 64 × 95 and 95 × 63.

- On each curve, compare Java `Transforms.computeFFT1D` with Chirplet
  `computeFFT1D` for two origins, both signs and all three normalizations.
  The largest absolute component difference was 3.20 × 10⁻¹⁴ across
  8,472 comparisons in 72 transforms. The independent direct sums and
  tone tests check both implementations’ shared conventions.
- Compare wrapped Java [Translate](2026-12-18-integer-translate.md)
  to Chirplet `ShiftOp.execute` and `Shift2DOp.executeOpenCV`. Reverse
  the order of image rows before and after the Chirplet call. Try (1, 1),
  (−1, −2), (3, −2), (−101, 197), (0, 0) and the dimensions of the grid.
  Ignore Y for curves. All 223,992 components agreed exactly.
- These comparisons exercise the Java and JavaScript array paths.
  They do not measure GPU precision or compare 2D FFT implementations.

## Reproduction

```sh
mvn -o -B -ntp -Djava.awt.headless=true package
python3 scripts/check_desktop.py Fourier Translate Rotation Project Image Wave
```

All 2,331 tests and six desktop checks passed. [FourierDesktopCheck](../../../scripts/FourierDesktopCheck.java)
and [RotationDesktopCheck](../../../scripts/RotationDesktopCheck.java) used
real Swing controls at 800 × 600. Both plots, editable calculations and
separate copies of the Fourier examples had matching labels and samples
after reopening. No physical keyboard, VoiceOver or Windows testing here.
