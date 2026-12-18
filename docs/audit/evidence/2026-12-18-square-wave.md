# A square wave with two samples at the transitions

December 18, 2026. Mac M4 Pro, JDK 25. The original
[Square Wave](../../../src/main/java/signals/functionterm/SquareWaveFunctionTerm1D.java)
used the sign of a rounded cosine. It returned a full-height sample
instead of zero at all 4,096 transitions in 65,536 samples with the
default period of 32. The sum should have been zero. It was 32.

Compare the distance to the nearest cosine peak against a quarter of
the period. Work in degrees times period to keep exact phase shifts.
For near-boundary cases outside the exact grid, evaluate the sign from
the stored binary values with exact arithmetic. A tolerance alone would
also remove valid samples immediately to either side. Saved definitions
are reevaluated using the corrected rule, so the affected samples of an
earlier Square Wave project can change. Imported sample arrays keep
their original values.

## Student example

The [Help page](../../../src/main/resources/functiondoc/squarewave.html)
uses two waves of period four in a centered 32-sample signal. With phases
of 0 and −90 degrees, the sample pairs cycle through the four complex
unit axes. That is eight cycles in the record. Under unitary scaling,
the forward FFT should give √32 at bin 8 and zero elsewhere.

The [desktop check](../../../scripts/WaveDesktopCheck.java) opened a new
1D signal, chose both terms and read the lesson in the running app.
It inspected the Plot equation, opened FFT and saved and reopened a
project through the actual menus. All samples matched exactly. The
calculated FFT used a 10⁻¹² absolute tolerance per component. The check
verified the FFT view selection and the numerical operation separately.
The [project regression](../../../src/test/java/signals/core/SquareWaveWorkflowTest.java)
also saved the linked operation itself, with centered and uncentered input.

## Additional checks

- All four initial tests failed on the earlier generator. Tests now cover
  negative and fractional periods, both directions, shifted centers,
  fractional phases and the floating-point neighbors of exact crossings.
  In a separate local sweep, Python rational arithmetic on the stored
  binary values supplied 80,000 signs from 4,000 settings, including
  3,751 zeros. All matched.
- The formula for amplitude 0.000125, center −0.00025, period 0.0005
  and phase 30 degrees had shown zero amplitude, zero center, period
  0.001 and 0.167π. It now shows the supplied values and π/6.
  Shared analytic amplitude and coordinate labels retain small values.
  Plot ticks keep three-place formatting.
- The [period field](../../../src/test/java/signals/core/MathBesselControlsTest.java)
  accepted zero even though the preview kept four. Zero and negative edits
  now fail to commit. A half-sample period commits. The model can still
  evaluate signed nonzero periods. A zero period cannot replace a valid
  project.
- All 2,128 tests and the packaged Wave and Image desktop exercises passed.
  Physical keyboard navigation, screen reader speech and Windows remain open.

## Local timing

[SquareProbe](SquareProbe.java) timed generation on a prepared centered
grid. Median of 13 batches after six warmups, 262,144 samples per batch,
one 256 MiB JVM per build. Times exclude the editor and painting.

| Period | Earlier median for 65,536 samples | Corrected median |
| --- | ---: | ---: |
| 32 | 287 µs | 91 µs |
| 4 | 334 µs | 76 µs |
| 7.5 with a 0.25 shift and 30 degrees of phase | 270 µs | 89 µs |

The fast path covers these settings. An exact fallback can take longer
for extreme ratios or many nearly coincident samples. No timing threshold
is enforced.
