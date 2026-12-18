# Scaling in magnitude, reciprocal, division and powers

The first eleven numerical cases for BUG-093 failed before the correction and passed after it.
The focused run on December 17 included 248 arithmetic, transform and
coordinate checks on macOS arm64 with Java 25.0.1 and offline Maven 3.9.11.

## What changed

- A magnitude of 5 × 10⁴⁰ displayed as 1.7 × 10³⁸ because a fixed ceiling
  clipped the norm. Magnitude now falls back to `Math.hypot` when direct
  squaring loses the scale.
- Invert and Power with exponent −1 used the clipped magnitude as a divisor.
  A reciprocal can be tiny but representable even when the squared magnitude
  overflows. The calculation now rescales the operands by powers of two when
  required. Exact zero inputs still produce zero.
- The divisor at the middle sample of `[2, 10⁻²⁰⁰, 3]` squared to zero.
  Dividing `[3, 1, 5]` by it gave 2 instead of 10²⁰⁰ at that sample.
  Division now reserves the existing neighboring-sample estimate for an
  actual zero. Intermediate products also use scaling when needed.
- The principal cube root of `−t + it` returned infinite components at the
  largest finite double and underestimated them at the smallest positive
  double. A logarithmic radius keeps the intermediate value representable.

## Unequal real and imaginary scales

A separate mixed-scale check exposed a second loss of precision. With
`(10³⁰⁰ + i 10⁻²⁵⁰) / (10⁻¹⁸⁰ + i 10¹⁶⁰)`, using one scale for the
numerator erased the real result of approximately 10⁻²⁰⁰ while preserving
the imaginary result of approximately −10¹⁴⁰. Each component now scales
its own pair of products. The twelfth regression checks both orientations.

A temporary independent comparison generated 6,000 finite complex divisions
using Java Random seed 6021217. Each component had independent sign,
mantissa in [1, 2) and a binary exponent from −1022 through 1023. BigDecimal
products and sums were exact for the input doubles. Division kept 40 digits
before conversion back to double. The number of mismatches fell from 89 to
zero using a tolerance of 64 units in the last place or a relative error of
5 × 10⁻¹³, whichever was larger. This probe excluded exact zero divisors.

## Verification

Early on December 18, the full isolated headless suite passed 1,725 tests
in 32.242 seconds after the mixed-scale correction. The test heap was 512 MiB.

`MathScaledComplexTest` checks curves and images against the 3–4–5 triangle,
the identity `(2 − 3i)(3 + 4i) = 18 − i` and the components of a diagonal
cube root. It includes ordinary and removable zeros and scales from 10⁻³⁰⁰
to 10³⁰⁰. Additional checks exercise the ends of the double range.

For 512 × 256 samples, local median array times in ms were 0.132 → 0.140
for magnitude, 0.307 → 0.215 for reciprocal and 0.277 → 0.294 for division.
Twelve warmups preceded 21 timed repetitions on a 384 MiB test heap.
The generated numerator was `cos(0.03 k) + 0.125 + i(sin(0.03 k) + 0.0625)`
and the denominator was `sin(0.09 k) − 0.125 + i(cos(0.09 k) + 0.25)`.
The checksums were calculated outside timed intervals.

Run `mvn -o -Djava.awt.headless=true -Dtest=MathScaledComplexTest,MathDivisionZeroCrossingTest,MathPrincipalRootTest,MathComplexOperationsTest,MathArithmeticPrecedenceTest,ComplexPowerWorkflowTest test`.
These checks cover finite samples and selected combinations of scales.
Native rendering, non-finite inputs and a general error bound remain outside
the tested scope.
