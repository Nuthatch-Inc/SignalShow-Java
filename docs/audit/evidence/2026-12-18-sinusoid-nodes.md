# Sine and Cosine at the axes

December 18, 2026. On a 32-sample centered grid choose Sine or Cosine
with period 4, amplitude 1, center 0 and phase 0°. Use a zero imaginary
part. Each sample lies on an axis of the unit circle, so the real values
should repeat 0, 1, 0, −1 or 1, 0, −1, 0 starting at x = 0.

## What changed

The former direct angle calculation evaluated a rounded multiple of π.
On the real Sine example, 15 of 16 zeros became full-height signs.
On Cosine, 16 of 16 did. Invert produced peaks of 8.17 × 10¹⁵ and
1.63 × 10¹⁶ respectively. SignalShow defines Invert at zero as zero.

The generators now count quarter turns before evaluating the remaining
angle. Products are combined before applying the small remainder of
the coordinate subtraction. At a period of 0.1 and x = 0.0125 a phase
of −45° cancels the spatial phase. Moving the center by 2⁻¹²⁰ gives a
small negative sine. Moving it the other way gives a positive one. No
amplitude threshold is involved. Chirp uses the same final quadrant
calculation. A zero period is rejected, including when saving or opening
an invalid project.

Stored definitions have the same format. Sine and Cosine in an older
calculation regenerate, so Signum and Invert can show different results.
Previously exported independent samples retain the values they contain.

## Verification

- The first 13 regressions failed on the old implementation. A separate
  rational-coordinate comparison found another small shift lost to
  rounding. The additional test reproduced it before the final fix.
  All 14 tests now pass. The targeted run passed 380 tests. The full
  package passed 2,918.
- The numerical checks cover fractional and negative periods, signed
  shifts, phases across several turns, a subnormal period, differences
  of one representable input step, rings and Cartesian image columns,
  both origins, and an unsuccessful save over a good file.
- A local independent sweep used 59,012 combinations of position,
  period, center and phase. The reference treated each binary input as
  an exact fraction, reduced to the nearest quarter turn without
  floating-point arithmetic and evaluated only the remaining angle in
  Python. Across 118,024 sine and cosine components the largest absolute
  difference was 2.22 × 10⁻¹⁶. No sign mismatch remained for reference
  magnitudes over 10⁻²⁹⁰. This sample is finite and includes extreme
  inputs outside the editor range.
- Four earlier projects contained Sine or Cosine followed by Signum or
  Invert. In one isolated macOS window, Plot of Result, both channels,
  the original analytic source and the reopened saved copy all matched.
  Each project saved to identical bytes. The application closed before
  the later background-only work. The full 32-window suite last ran on
  the preceding periodic product build.
- For 65,536 samples, after 18 warmups the median of 55 evaluation times
  went from 0.243 to 0.121 ms at period 4 and from 0.255 to 0.191 ms at
  period 32. With period 17.25, center −0.75 and phase 37.25°, it rose
  from 0.286 to 0.340 ms. These are local method timings, excluding plots.
