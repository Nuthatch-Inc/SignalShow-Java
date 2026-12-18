# Repeatable Poisson signals and Phase Detour holograms

The isolated Java build passed 1,823 headless cases on December 18 in
32.935 seconds with JDK 25.0.1, offline Maven 3.9.11 and a 512 MiB test JVM
on macOS arm64. The build included version 2 project settings. All signals
in this check were generated for the tests.

## What the controls changed

* **BUG-101.** In the 1D Poisson Process editor, the seed spinner displayed
  1,000, 1,234 and 12,345 after 999. The generator kept using 999 because
  the integer parser rejected the thousands separator. The shared numeric
  editor now validates previews and committed values with the same localized
  format. Regression tests cover US, German and French grouping, fractional
  values, invalid integer input and declared limits.
* **BUG-102.** The rate field displayed zero while the generator still used
  0.1. Seed 1 produced 11 events in 128 samples. The old editor mistook the
  rate for a geometric width. The rate now accepts zero, rejects negatives
  and produces an empty signal at zero.
* **BUG-103.** Increasing the window of a centered Poisson signal shifted
  events because draws followed sample order. That sequence remains the
  default for existing work. Select **By coordinate** to keep the same
  events at shared coordinates after resizing or changing the origin.
  The complex template uses the same occupied bins. Editing either real or
  imaginary part updates amplitude, rate and seed for both.

## Numerical and editor checks

The original sequence matches Java Random in sample order for seeds 0, 1,
12,345 and 100,000. Coordinate sampling uses two independent draws keyed
by seed and unit bin, one for occupancy and one for phase. The tests compare
95 and 128 centered samples, an overlapping 48-sample corner-origin window,
reordered positions and repeated coordinates.

For 131,072 samples at rates 0, 0.1, 0.7, 2 and 1,000 the occupied fraction
and adjacent occupied fraction agree within 0.01 with p and p², where
p = 1 − exp(−λ). Occupied complex magnitudes agree with the scalar amplitude's
absolute value within 10⁻¹². Mean sine, mean cosine and mean squared cosine
are within 0.025 of 0, 0 and 0.5 for positive rates. Each occupied unit
interval contributes one impulse.

Phase Detour keeps its signed real input, inverse Fourier transform and
starting seed 1. **Random Phase** enables **Seed** and **Reroll**. The direct
Hologram Encoder continues to use both complex channels without that
preparation. The independent coordinate DFT and aperture tests now include
15 × 9 and 9 × 15 rectangles, both origins and nondefault seeds. Toggling
random phase off and on and returning to a previous seed restore identical
pixels. These checks exercise Swing components and production calculations.
The complex action test intercepts its last desktop publication step.

For Chirplet revision `bab9476a98554bb7d60ddc96070903d3f839bbaf`, source
review confirms forward FFT and fresh random phase in Phase Detour.
The two Poisson implementations agree on unit-bin occupancy and can keep
events at fixed coordinates. Their random number sequences differ. No
cross-application pixel or seeded sample equality is implied.

## Fresh JVM and timing probes

An additional local check packaged the same sources as an executable JAR.
One 128 MiB headless JVM saved six projects and both channels of each
result. Another opened the projects and compared the output bit for bit.
All 1,532,920 values matched, with both origins for each of these inputs.

* A 95-sample curve with sample-order and coordinate channels
* A paired 95-sample complex Poisson signal
* A 95 × 63 signed object with phase seed 12,345, diffusion and wide
  apertures, producing a 760 × 504 hologram

A separate 128 MiB JVM measured generation of 131,072 centered samples
with amplitude −1.5, rate 0.7 and seed 12,345. Each mode had 12 warmups
and 21 timed repetitions. Checksums ran outside the timed sections.

| Mode | Median time |
|---|---:|
| Sample order | 1.195 ms |
| By coordinate | 1.292 ms |
| Complex real component | 2.423 ms |
| Complex imaginary component | 2.343 ms |

Run `mvn -o -Djava.awt.headless=true -Dtest=SeededSignalWorkflowTest,ParameterEditorTest,MathStochasticProcessesTest,MathHologramTest test`
for the 57 focused checks. The separate JVM and timing probes were local
measurements. Native menu navigation, optical reconstruction and GPU
agreement remain outside this evidence.
