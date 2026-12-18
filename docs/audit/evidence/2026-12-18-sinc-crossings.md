# Sinc zeros in calculations

December 18, 2026. JDK 25 on the M4 Pro. Editor controls, generated curves and images and editable projects.

With 256 samples the Sinc editor starts at width b = 16. Each nonzero integer multiple of 16 should be a zero. Under either origin, Signum previously returned a full-height sign at all 15 of these samples. Invert returned peaks near 2.57 × 10¹⁶. Sinc Squared reached 6.58 × 10³². Centering 95 samples at x₀ = 0.5 with b = 3.5 also failed at 14 of 14 crossings, or 13 of 13 with the origin in the corner.

The two generators now evaluate the sine relative to its closest integer crossing and retain the sign of the lobe. A fused product and a correction for the subtraction preserve small offsets. Large ratios first reduce the coordinates by full periods. There is no tolerance interval that forces tiny nearby samples to zero. Signum and Invert retain their previous definitions.

[SincZeroWorkflowTest](../../../src/test/java/signals/core/SincZeroWorkflowTest.java) verifies the default and fractional widths, invalid edits, displayed formulas, origin changes, linked inversion, project reopen, immediate neighbors and Cartesian and radial 25×19 images. All five cases failed on the original sources. All 313 focused tests passed in the isolated and integrated sources.

A separate comparison used exact decimal representations of the stored binary coordinates and widths, independent integer division for the lobe and a small-angle sine. All 65,536 signs including 8,397 exact zeros agreed. The maximum relative difference on nonzero values was 6.63 × 10⁻¹⁶. The check included adjacent representable coordinates, fractional and very small widths, translations and values around the peak.

At 65,535 samples, Sinc took 0.29, 0.27 and 0.29 ms before, and 0.24, 0.23 and 0.26 ms after, for widths 16, 3.5 and √95 respectively. Sinc Squared took 0.22, 0.25 and 0.30 ms before, and 0.19, 0.19 and 0.23 ms after. The allocation stayed at 524,296 bytes per call. Medians of 13 batches of 8 calls after 9 warmup batches, 384 MiB heap. These are timings for the array calculations alone.

The Help examples now distinguish the distance to the first zero from the span between the first two zeros. They give the continuous area for a scaled pulse. Reopening an editable calculation regenerates the corrected crossings. Imported file samples remain unchanged.

## Recheck the package

Run `mvn -o -B -ntp -Djava.awt.headless=true package`. With a display and all other SignalShow instances closed, run `python3 scripts/check_desktop.py Sinc Project Wave`. The complete build passed 2,474 tests. Ten packaged desktop checks passed in separate windows and exited.

The new desktop check selects each pulse in a real editor, reads its Help page and changes b from 16 to 8 and back to 16. It opens Invert, chains Signum, saves a project and opens that copy. The check compares every sample after each change, including the signs in adjacent lobes.
