# Bessel arguments and the Hann half-width

Java and Chirplet use the same integer-order signed Bessel function and
standard Hann shape for the following exercises. SignalShow keeps its
original radial Bessel choice. All data here are synthetic.

## Exercises

1. Select **Bessel** in SignalShow. Set the order to 1, amplitude to 1,
   center to 0 and width to 4. The values at −2 and 2 are both about
   0.566824. Choose **Signed Bessel** with the same settings and the
   value on the left changes sign. At order 2, both choices again agree.
   The original entry starts at order 0. Signed Bessel starts at order 1.
   Search for “radial” to find the original.
2. In Chirplet, Bessel defaults to a signed argument. Use radial mode
   to match Java's original option for positive widths. Chirplet also
   supports half-integer orders where the argument is nonnegative.
   The Java editor uses whole orders from 0 through 100000.
3. In Java, choose **Hanning Window**. With amplitude 1, center 0
   and half-width 4, both endpoints at ±4 are zero and the samples at
   ±2 are 0.5. In Chirplet, choose **Hann Window**, Half Width 4 and
   exponent 2. Other exponents change the shape in Chirplet.

## Corrections

- **BUG-104.** Calling the decimal order setter stored a Double and the
  next read failed with a type error. Calling the integer setter reached
  an inherited no-op, so editing a reopened order-1 profile left the first
  order intact. Both setters now store a validated Integer. Fractional,
  negative, nonfinite and oversized orders preserve the prior value.
- **BUG-107.** Java's help called the distance from the center to one edge
  the width. The control now says Half-width (b). The Java editor accepts
  positive widths. Directly supplying a negative width to the model used
  to yield all zeros. It now uses the absolute half-width, as Chirplet does.
  Zero or nonfinite widths are rejected before evaluating these profiles.

For negative widths supplied to the models, the signed argument retains
the sign of the entire quotient in both applications. The legacy Java
radial argument takes the absolute value of the entire quotient. Chirplet
radial mode takes the absolute value of the numerator alone. This can
reverse an odd order for negative widths.

## Checks

350 relevant Java tests passed on macOS arm64, JDK 25.0.1, Maven 3.9.11.
These include the headless Swing menu and controls, two project save,
reopen and edit cycles, displayed equations, polar rings and Cartesian
image chains. Numerical checks used midpoint quadrature of the
integer-order Bessel integral at both signs of the width. A 4,096-point
quadrature also checked the nonzero turning point at order 1,024.

```sh
mvn -o -Djava.awt.headless=true -Dtest=MathBesselControlsTest,MathBesselImageTest,MathGeneratorEquationTest,MathWindowGeneratorsTest,MathAnalyticGeneratorsTest,Generators1DTest,ProjectIOTest test
node docs/audit/evidence/2026-12-18-bessel-hann.mjs ../nuthatch-desktop
```

The Node 25.3.0 probe used Chirplet bab9476a98554bb7d60ddc96070903d3f839bbaf.
It checked the two array-generation paths for 20 Bessel and six Hann
profiles. The largest absolute Bessel difference from the integral was
3.56 × 10⁻⁹. Native interaction, browser layout and Windows remain open.

## High orders

At order n ≥ 1024 and argument magnitude z ≤ n/4, summing the absolute
values of the series gives an upper bound
(z/2)ⁿ exp(z²/(4(n+1))) / n!. With n! ≥ (n/e)ⁿ this is at most
(exp(1+1/64)/8)ⁿ, which rounds to zero in double precision. The generator
can skip a long recurrence in this region.

For a centered 256-sample profile, width 32, order 100000, the local
median fell from 46.35 ms to 0.0095 ms. These are medians across three
JVMs, each with four warm-up and seven measured calls. Orders 1, 5 and
100 stayed around 0.03, 0.02 and 0.12 ms respectively. These measurements
describe generator calls on one M4 Pro, excluding rendering and project I/O.
