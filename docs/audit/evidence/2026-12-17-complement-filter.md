# Complement Filter order and timing · December 17, 2026

Increasing Order once now goes from 1 to 2 and updates the calculation.
Previously the spinner showed 1.1 and the operation still used 1. The
difference persisted until a whole number was reached. A typed fractional
value also silently lost its fractional part. The replacement uses one
labeled whole-number spinner with an accessible field. Valid edits update
the linked result immediately. Fractional, negative or incomplete entries
do not replace the last applied value.

## Calculation

The original loop passed over the entire image once per order. At 10,000
on a 256 × 128 complex image it took about 112 ms. At the largest Java
integer the loop counter could wrap and never finish. The revised code
bounds the number of operations for every order.

For each Fourier magnitude divided by the maximum, call that ratio r. The
gain is the sum of (1 − r)ᵏ from k = 0 through the chosen order n. Through
order 8 the program accumulates this short polynomial directly. Higher
orders use `-expm1((n + 1.0) * log1p(-r)) / r`. This form retains small
nonzero ratios. Gain is 1 at the peak and n + 1 for an exactly zero bin.

The filter multiplies the gain by the conjugate unit phasor and reuses
the transform buffers. It shares the existing phase rule that discards
components with absolute value below 10⁻¹⁰. The undefined phase remains
zero. Display Phase still assigns −π on the negative axis. Complex powers
keep their separate principal argument.

## Measurement

A temporary harness measured a centered 256 × 128 image, including both
unitary transforms, function creation and reading both output channels.
For linear sample index k, the real input was cos(0.14k) + sin(0.03k)
and the imaginary input was 0.4 sin(0.13k). The baseline and updated
build used the same corrected FFT. The harness consumed output samples
on each call and counted allocated bytes on the current thread.

| Order | Previous median, ms | Updated median, ms |
| ---: | ---: | ---: |
| 1 | 1.472 | 1.266 |
| 5 | 1.586 | 1.191 |
| 128 | 2.753 | 1.420 |
| 1,024 | 12.583 | 1.500 |
| 10,000 | 112.443 | 1.465 |

Medians combine three paired JVM runs on an Apple M4 Pro. Each run
discarded 12 warm-up calls and timed 15 for orders through 128. The
two larger orders used two warm-up calls and five timed calls. At
10,000 the three updated medians ranged from 1.38 to 1.51 ms. Allocation
per call fell from 2.90 MB to 1.33 MB across orders. These local kernel
measurements exclude UI painting and native window events.

## Verification

- The order test failed on the old control after a single increment.
  The new spinner and accessible text input both update the actual
  calculator, linked Intensity and reopened panel for 95-sample curves
  and 19 × 15 images at both origins.
- Direct frequency sums verify orders 0, 1, 2, 5, 8, 9 and 128 for
  arbitrary complex inputs. A separate impulse pair checks the zero-bin
  limit and near-zero magnitudes through order 100,000. A saved project
  reopens at order 10,000 on a 15 × 9 grid and permits further edits.
- The additional FFT checks exercise odd and mixed-axis cepstrum,
  threshold, convolution, correlation, kernel replacements and both
  origin settings. Different origins retain Java's first-operand grid.

The focused math and project group passed 239 cases. The 46 calculator
tests include four new order workflows. The integrated copy passed all
1,724 tests. Offline Maven 3.9.11 ran on
macOS arm64 with JDK 25.0.1 and headless Swing. Native keyboard navigation,
focus loss and packaged macOS and Windows builds remain separate checks.

```sh
mvn -o -Djava.awt.headless=true -Dtest=ComplementOrderWorkflowTest,MathSpectralKernelsTest,MathMixedOriginFilterTest,FilteringChainWorkflowTest,MathPhaseUnwrapWorkflowTest,MathPrincipalRootTest,MathComplexOperationsTest,MathUnitPhasorPowerTest,ProjectIOTest test
mvn -o -Djava.awt.headless=true -Dtest=OperationEditingWorkflowTest test
```
