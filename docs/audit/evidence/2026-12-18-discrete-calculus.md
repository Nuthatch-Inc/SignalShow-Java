# Derivative and Integral in 1D and 2D, 18 December 2026

A constant 0.05 passed through Integral and the default Threshold now switches to 1 at the tenth sample. It previously took eleven samples because the running sum reached 0.49999999999999994 at sample ten. This affected both origins, rows and columns. The revised accumulator retains rounding residuals and recomputes an ambiguous or overflowing line at higher precision. For [10¹⁶, 1, −10¹⁶] it recovers 1. A finite prefix following an overflow can return to range.

- [CalculusWorkflowTest](../../../src/test/java/signals/core/CalculusWorkflowTest.java) follows a 32-sample signal and a complex 17 × 13 image through a linked calculation, project save and reopen. It also checks Help as parsed by Swing, labels, default X and a click on Y. Applying X then Y to the rows [4, 5, 6] and [1, 2, 3] gives [5, 12, 21] and [1, 3, 6].
- [MathDiscreteCalculusTest](../../../src/test/java/signals/core/MathDiscreteCalculusTest.java) checks unit spacing, both origins, DC, signed bins and Nyquist for lengths 1, 2, 8, 95 and 96. After the initial zero, a complex tone advances with derivative factor 1 − cos(ω) + i sin(ω). A geometric series gives the inclusive integral. The tests also cover cancellation, subnormal values, overflow, signed zeros and nonfinite inputs.
- In temporary checks, all 72,000 finite-input prefixes agreed with a separately calculated exact sum rounded to double. Across 96 previous-format projects, derivative samples were unchanged. Recalculating Integral changed 126,262 of 399,392 channel values inspected across both operations. The largest absolute change was 1.78 × 10⁻¹⁴. This changed 376 comparisons at 0.5. All recalculated outputs survived another save and reopen exactly.
- Direct comparisons with Chirplet's CPU operations agreed numerically on all 13,850 1D running sums, with 257 differences in the sign of zero. Java starts each derivative at zero and uses backward differences. Chirplet defaults to circular central differences. Its open Backward first setting agreed after the first sample. Java's Y operation travels bottom to top. Applying Integral in X then Y matches the lower-left rectangle rule of Chirplet's unnormalized 2D Integral. The 2D comparison used source and Help review.

On an M4 Pro with JDK 25, 15 timed batches after 10 warmups gave the following median times per complex 512 × 256 operation. Each batch included two full result calculations. Thread allocations fell from 6.31 to 2.10 MB per derivative and from 4.21 to 2.10 MB per integral.

| Operation | Earlier X / Y (ms) | Revised X / Y (ms) |
| --- | --- | --- |
| Derivative, seeded random | 0.277 / 0.594 | 0.080 / 0.062 |
| Integral, seeded random | 0.478 / 0.866 | 0.992 / 1.180 |
| Integral, Gaussian | 0.352 / 0.845 | 1.304 / 1.335 |
| Integral, tone | 0.343 / 0.706 | 1.081 / 1.138 |
| Integral, constant | 0.352 / 0.828 | 0.465 / 0.983 |

The accuracy improvement costs additional time on cumulative sums. Rare high-precision replays can take longer than these ordinary cases. Times exclude display and file I/O.

Ten of the 22 new tests failed against the earlier code. All 94 focused tests passed on the correction. A fresh headless build on 06da762 with this change passed 2,375 tests. The packaged application passed all six desktop exercises below in isolated windows. [CalculusDesktopCheck](../../../scripts/CalculusDesktopCheck.java) selected each operator, read Help and checked the plot label at 800 × 600. It reopened the links and all 32 samples and 17 × 13 pixels in both channels, including the column direction and exact 0.5 at the tenth step. Physical input, Windows, screen reader speech and a cross-application 2D GPU comparison remain separate.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=CalculusWorkflowTest,MathDiscreteCalculusTest,MathCoordinates1DTest,MathCoordinates2DTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Calculus Components Fourier Project Image Wave
```
