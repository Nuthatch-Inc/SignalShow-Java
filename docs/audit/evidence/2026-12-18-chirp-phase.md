# Chirp controls, signs and project reopening

December 18, 2026. M4 Pro, JDK 25.

The original Java generators multiplied a large power by π before calling sine or cosine. Rounding at an exact quarter turn created a tiny residue. Signum exposed that residue as a full-height sample. For width 1 and n = 2 the imaginary channel of a centered 256-sample complex chirp incorrectly had 255 nonzero signs. The ordinary width-16 default missed 15 of 16 exact zeros. At width 1 and n = 8, 292 component signs were wrong and maximum absolute error reached 1.9941.

Both generators now share one phase calculation. It subtracts whole quarter turns before converting to radians, keeps the remainder of products and shifts, and recovers integer parity or a bounded integer remainder for large powers. Only the actual pixel-grid path uses exact x²+y² in place of the square of a rounded radius, for unshifted even powers. Stored widths, the positive-width editor, integer order, degree input, saved class names and both origin conventions remain unchanged. Help now explains why both channels of a quadratic chirp are even about the center. Zero order gives a constant phase. Negative orders remain undefined at the center.

## Checks

* On the original code, 12 of the 14 new headless tests failed. All 14 passed after the change. A clean copy of c1b4252 with this patch passed 2,488 tests without skips. Reproduce with `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ChirpEditingWorkflowTest test`.
* The real 1D action and linked editors were exercised on the Swing event thread, intercepting only desktop publication. A 95-sample cubic with amplitude 2, width 3.5, center 0.5 and phase −90° retained both generators, the equation and linked Signum through a project save, reopen, origin changes and another edit. A separate quadratic compared each adjacent complex phase change with (x + 0.5 − center) / width² cycles over both origins.
* Two generated projects written with the old implementation reopened in the patched build. The 256-sample width-1, n = 8 example went from 292 wrong signs to zero. On a 33 × 19 centered radial quadratic at width 8, 22 wrong signs went to zero. Existing analytic projects recalculate with the correction. The project format and stored sampled signals are unchanged.
* A separate 34-case probe used exact decimal representations of binary parameters and integer powers before reducing the phase. It compared 21,118 components, including adjacent phases, centers and widths. Sign mismatches fell from 2,481 to zero, and errors above 10⁻¹² fell from 1,988 to zero. Maximum final error was 2.23 × 10⁻¹⁶ or less. Additional 4,096-sample checks included half-sample shifts and orders through 16. Very high powers with nonintegral ratios can still exhaust floating-point precision. The exact modular path requires a scaled denominator of at most 2⁵².

## Local timing

Warm medians in milliseconds from separate headless JVMs, with 32 warm-up batches and 31 timed batches. A line batch generated both channels five times. A grid batch generated a complete real polar term once. Results are per calculation.

| Input | Before | After |
|---|---:|---:|
| 8,192 samples, width 16, quadratic | 0.171 | 0.077 |
| 8,192 samples, width 3.5, center 0.5, phase 90°, cubic | 1.866 | 0.116 |
| 512 × 512, width 16, quadratic | 0.617 | 0.513 |
| 512 × 512, width √512, quadratic | 0.542 | 0.518 |
| 512 × 512, width 16, cubic | 2.606 | 0.653 |
| 512 × 512, width 16, fifth power | 3.314 | 0.940 |

Measured warm allocations remained 131,104 bytes for the paired line and 6,557,904 for the grid. In shorter runs, the quadratic cost varied with compilation and load. A separate arbitrary-radius input of 33,153 off-grid samples took 0.316 → 0.408 ms for one quadratic channel. These measurements cover calculation only.

## Desktop check

Build with `mvn -o -B -ntp -Djava.awt.headless=true package`. With a display and no other SignalShow instances open, run `python3 scripts/check_desktop.py Chirp Sinc Wave`.

The packaged check opens New 1D Complex Chirp and reads its Help. It edits width 1 from the imaginary tab and verifies that the real channel alternates ±1 and the imaginary channel stays at zero. It repeats with n = 8, applies Signum and opens an independent copy of the saved calculation. On a fresh curve it sets amplitude 2, center 0.5, width 3.5, phase −90° and n = 3. The controls survive a tab change and both x = 4 and x = −3 give 0 + 2i.

For a 64 × 32 complex chirp of width 8, it checks every integer quarter turn on the image, its Signum and the saved calculation. Examples include 0 + 1i at (4, 4) and −1 + 0i at (8, 0). These coordinates account for rows stored top to bottom, with y decreasing from 15 to −16.
