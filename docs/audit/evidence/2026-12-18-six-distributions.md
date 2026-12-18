# Editing and reopening noise distributions

December 18, 2026. Based on `40ecac0`, macOS arm64 and JDK 25.
The [29 parameter checks](../../../src/test/java/signals/core/NoiseParameterWorkflowTest.java)
ran in the 1D and 2D Swing editors, project reader and generators. Fifteen of the first 17 regressions failed before the repairs.

## Matching settings to samples

- Salt and Pepper put amplitude over the mean field and position over
  the amplitude field. Its equation hid the affected fraction. Set Mean
  to 2, Amplitude to 0.5 and Fraction to 0.25. The levels are now easy to
  predict. About three quarters of the samples lie at 2 and the rest split
  between 1.5 and 2.5. The displayed formula labels these events with
  a multiplier n of −1, 0 or 1. The actual value is μ + An. The stored order and random sequence are unchanged.
- Uniform uses half-width h. The variance is h²/3. Gaussian shows the
  standard deviation and Cauchy displays the half-width at half maximum.
  The Cauchy center is the median. Negative spread settings still reflect
  the same draws about the center.
- Exponential accepts signed means. A mean of −2 reflects the sequence from
  +2. The equation puts the sign before the distribution. Either signed
  zero gives a constant zero signal and no infinite rate.
- Rayleigh uses a nonnegative mean. A mean of 2 corresponds to a Gaussian
  component scale of 2√(2/π). The mean guides in Data and Histogram stop
  at zero and can move back to positive values.

The original Gaussian equation showed zero for both mean and standard
deviation at 0.0004. At the same mean and half-width Uniform displayed
endpoints 0 and 0.001 in place of 0 and 0.0008. The six equations now
show the named parameters with editor precision. Swing's HTML reader
found the matching controls in the six Help pages.

## Compatibility and replay

Before editing, a private fixture wrote 60 projects with 2,048 samples
each. Each of the six distributions used a curve and a 64 × 32 image
at settings 0.0004, +2, −2, +0 and −0, with seed 7329. The new build
reopened the projects and duplicated each result. All 122,880 sample
bit patterns matched both times. The final packaged build also saved each copy,
opened it again and reproduced all 122880 values bit for bit. A signed Rayleigh mean in an earlier file
reopens with its magnitude. Earlier code already squared the scale.

The permanent regression uses standard parameter controls, both accessible
field names, original uniform draws or independent cumulative probabilities,
and actual project files. Repeat with
`mvn -o -Djava.awt.headless=true -Dtest=NoiseParameterWorkflowTest,MathNoiseTest,ProjectIOTest test`.

## Desktop exercise

The offline package passed 2284 tests. The [desktop check](../../../scripts/NoiseDesktopCheck.java)
opened each of the six examples in both dimensions in an 800 × 600 window.
Each editor displayed its Help, the matching labeled fields and a histogram.
Switching back to Data preserved the generated array. Using seed 7329
gave the predicted levels for all 128 Salt and Pepper curve samples
and all 65536 image samples, including after reopening the projects.
Binomial edits at three window sizes and the earlier Poisson exercises
also passed. Only the compact curve and image views were exercised for all
six distributions. The desktop checks use Swing events on this Mac.

Signed settings remain meaningful in the existing files. No format or
random sequence changed. The manual comparisons cover these six Help
pages and the current parameter labels. Physical keyboard, speech and
Windows remain separate. Next verify image rotation at an oblique angle
where the previous cubic interpolation could fail.
