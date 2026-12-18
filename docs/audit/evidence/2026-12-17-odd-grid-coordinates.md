# Coordinate zero on imported grids · December 17, 2026

A centered 95 × 63 image places zero at column 47, row 31 counting from
the top. Reverse, the Fourier transform, radial profiles and angular profiles
now agree there. The local headless suite passed 1,659 tests. The next
desktop check is to add a polar term to an imported 95 × 63 image, change
its origin, reopen it and compare a radial peak with the plotted axes.

## Polar profiles

Both radial and angular code used the center row for even heights on every
grid. On a centered 95 × 63 image they placed zero one row too high. Eight
sampled-profile cases and two Swing editor cases failed on odd heights.
The corner-origin cases already agreed. The radial buffer also ran out
of entries on a centered 2 × 2 or 3 × 3 grid. An 8 × 1 image addressed
row −1.

The center row now follows from the lower-left coordinate convention,
`height - 1 - floor(height / 2)`. Each physical coordinate uses its own
image bounds. The radius calculation folds equal absolute coordinates
together. A 1,024 × 32 corner grid now evaluates 32,272 radial entries
instead of 526,336. The compact slice omits the unused part of the square.
The reflection helper still accepts a full triangular slice. SignalShow
keeps 90° at the undefined origin and +180° on the negative x axis.

The 95 × 63 editor checks cover radial and angular fields, the Crop and
Scale and Pad modes, the combined preview, evaluated pixels and reopening.
The model checks also cover complex Scale and Intensity after editing.
Line profiles independently expose every radius and angle for comparison
with the Euclidean distance and `atan2` on 12 shapes at both origins.

## Reverse

Reverse formerly held the first sample of each axis fixed for every origin.
This works for an even centered axis and for a corner origin. For a centered
odd axis it displaced zero by one sample. Seven 1D and 2D cases failed,
including an origin impulse and a comparison to two unitary Fourier
transforms.

Both channels now reflect index i to `(2 * origin - i) mod length`.
The image implementation reads from the bottom in physical y and copies
whole rows for vertical reversal. It avoids two intermediate image grids.
The tests compare both channels with direct index arithmetic, reverse twice
and compare the combined reflection with two successive unitary transforms.

## Java and Chirplet

Java keeps the centered origin at (32, 15) on a 64 × 32 raster. Chirplet
uses (32, 16) and 0° at the origin. Chirplet's CPU helper and Signal 2D now
both use the bottom left in corner-indexed Math mode and the top left in
Image mode. The earlier split between radius and angle in the helper was
fixed in Chirplet revision `ea7bfdf7d7850ea12d2471ea39f5aa61e5151f49`.
That project's `docs/audit/2026-12-17-chirplet-polar-grid.md` records
its separate CPU, Metal and SwiftShader checks.

## Local performance

Three paired runs used an Apple M4 Pro, JDK 25.0.1 and a fixed 384 MiB heap.
A temporary harness measured `PolarFunctionTerm2D.create` with two Line
profiles, and `ArrayMath.reverse2D` on one channel alternating axes.
Fresh measurements cleared the coordinate caches each call. Reused
measurements kept them. Times are medians of three run medians. Allocation
is current-thread bytes per call. Each run discarded 15 batches and timed
21, with one polar call or four reversal calls per batch.

| Shape and operation | Before, ms | After, ms | Allocation per call, bytes |
| --- | ---: | ---: | ---: |
| 512 × 256 centered, reused | 0.533 | 0.287 | 4,470,976 → 3,346,128 |
| 512 × 512 centered, fresh | 1.019 | 0.704 | 13,136,256 → 8,920,456 |
| 1,024 × 32 corner, fresh | 0.736 | 0.195 | 9,752,944 → 1,569,392 |
| 512 × 256 Reverse | 0.136 | 0.033 | 3,156,016 → 1,048,592 |

Short runs on a 95 × 63 raster with eight calls per batch were sensitive
to warm-up. Centered reuse initially took 0.045 → 0.057 ms and a fresh
corner grid took 0.049 → 0.052 ms. Repeating with 40 warm-up batches
and 64 calls per batch gave 0.011 → 0.009 ms and 0.048 → 0.042 ms
respectively. Allocation fell in both runs. Timing excludes painting.

## Reproduce

The two focused groups passed 150 and 185 tests respectively. Offline
Maven 3.9.11 on macOS arm64 ran the full source suite in a private build.
These checks do not cover native controls, packaging or Windows.

```sh
mvn -o -Djava.awt.headless=true -Dtest=MathCoordinates1DTest,MathCoordinates2DTest,ImportedFftWorkflowTest,MathSpectralOperationsTest test
mvn -o -Djava.awt.headless=true -Dtest=MathSampledPolarProfileTest,MathImpulseCoordinatesTest,MathBesselImageTest,MathAnalyticGeneratorsTest,MathPolarCoordinatesTest,MathGenerators2DTest test
mvn -o -Djava.awt.headless=true test
```
