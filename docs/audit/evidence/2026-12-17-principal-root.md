# Principal roots and powers · December 17, 2026

**BUG-084 fixed locally.** Square Root and Exponent with a = 0.5, b = 0
now share the principal complex root. Componentwise Square Root preserves
the earlier separate-channel calculation in both operation lists. The local
release audit passed 195 retained checks plus two temporary project probes.
Native controls and handbook review remain open. The next native check is
to select each root by name, reopen the project and inspect the operation
list, equation and both channels. No test process remains active.

## What changed

At `23e18e737342`, Square Root of 3 + 4i gave √3 + 2i. The principal
result is 2 + i, whose square is 3 + 4i. Exponent could also choose the
opposite branch on the negative real axis. Nine initial regression cases
failed across 1D signals, rectangular images and both coordinate origins.

- Square Root now chooses a nonnegative real component. At a negative real
  sample it chooses the positive imaginary root for either sign of zero.
  It scales the inputs before computing the larger root component and uses
  2uv = y to recover the smaller one, preserving offsets as small as 10⁻²⁰⁰.
- Exponent uses +π on the cut and retains the side of nearby samples. Exact
  axis and diagonal powers avoid stray residuals from trigonometric rounding.
  Previously (−i)² left an imaginary component of −1.22 × 10⁻¹⁶, enough
  to send the next square root to the wrong half-plane. Power still keeps
  zero masks, including for nonpositive exponents. Display Phase and the
  cepstrum retain their own conventions.
- Searching for “sqrt” and “power” selects the matching operations. The
  legacy command keeps the original NaN result for a negative input channel.
  The new names and help distinguish the commands. Exponent groups the
  entire input expression and names its real and imaginary controls.

## Verification

Headless Swing checks exercised selection, accessible parameter entry,
result publication and reopening. Both operations and half-power calculations
also retained their class and samples in temporary 1D and 2D project
round trips. macOS arm64, Java 25.0.1, offline Maven 3.9.11.

```sh
mvn -o -B -ntp -Djava.awt.headless=true \
  -Dtest=MathPrincipalRootTest,MathComplexOperationsTest,MathUnitPhasorPowerTest,ComplexPowerWorkflowTest,OperationEditingWorkflowTest,ProjectIOTest test
```

The independent checks used known roots, Cartesian squaring, signed
approaches to the cut, unit phasors and scaled inputs. A separate comparison
used Chirplet `f0db079364e12f12b1a83f858c81c47a5701f225`, including
`complexPower.js` and `complexSquareRoot.js`. For real coordinates ±4,
±1, ±0.5, ±0 and imaginary coordinates ±4, ±1, ±10⁻³⁰, ±0, test powers
¼, ½, 1½, 2, −½, 0, −1. Of 448 cases, 436 matched to a maximum
complex error of 1.16 × 10⁻¹⁵ after division by max(1, |reference|).
The remaining 12 were the documented zero-base convention. This comparison
covers the listed real exponents and finite inputs.

For 512 × 256 samples with real `cos(0.03 k) + 0.125` and imaginary
`sin(0.03 k) + 0.0625`, local `ArrayMath.complexPower` medians in ms were
2.700 → 0.581 for ½, 2.950 → 0.096 for 2, and 2.683 → 2.710 for
0.75 + 0.25i. Eight warmups preceded 15 measurements per exponent with
a 512 MiB test heap. Checksum calculations ran outside timed intervals.
These measurements cover array arithmetic only.
