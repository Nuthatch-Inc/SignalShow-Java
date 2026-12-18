# Sample positions, aperture handles and image rotation

Checked the Java 0c4389e base with these changes against Chirplet
bab9476a98554bb7d60ddc96070903d3f839bbaf on macOS arm64, JDK 25.0.1,
Maven 3.9.11 and Node 25.3.0. All inputs were synthetic.

## Reproductions and fixes

- **BUG-097.** In a 95-sample curve, set Data to scale and zero-pad. With
  the five values 1 through 5, Width 5 produced four samples and a second
  value of 2.3333. Width 1 produced no samples. The editor stores half of
  the full displayed width. Doubling before integer conversion keeps
  all requested samples, even on odd grids. Both the uniform and explicit
  coordinate paths now preserve the displayed count. A clipped profile
  requires memory only for its visible output. Crop still includes each
  endpoint that lies on the grid.
- **BUG-098.** For a 64 by 32 rectangle or letter E with half-width 4 and
  half-height 2, changing the indexing brought the width handle 8 pixels
  from the center when it belonged 16 pixels away. The image itself had
  kept the right size. The editor now applies the same half-extent labels
  and handle geometry before and after a grid change. A counter recorded
  one preview evaluation per change, down from two. Imported images keep
  full dimensions and half-distance handles.
- **BUG-099.** On 95 by 63 and 63 by 95 complex images, a quarter turn
  could lose edge samples or introduce a value of 0.000001907 into an
  exact binary mask. Rotate now copies samples for whole and half turns.
  Quarter turns copy samples when both dimensions are odd or both even.
  Odd by even grids still need interpolation. With bilinear interpolation
  an interior point distributes evenly across four neighbors. The canvas
  and origin setting stay fixed.

## Exercises across the two programs

| Try this | SignalShow | Chirplet |
| --- | --- | --- |
| Use an impulse at the start of a corner-origin filter on a centered 32-sample signal | The impulse acts at −16 on the first input's grid, shifting the output halfway around. Match both origins to avoid the shift. | Preserve coordinates places it at 0. Align sample arrays reproduces Java's pairing on equal dimensions. |
| Rotate the point at (35, 16) by +90° on a 64 by 32 image, counting from the top left | Clockwise around (31.5, 15.5) lands at (31, 19). | Counterclockwise around (32, 16) lands at (32, 13). |
| Draw a unit rectangle extending from −4 to 4 and −2 to 2 | Half-width 4, half-height 2. All 45 included samples have amplitude one. | Width 8, height 4. Single edges get half amplitude, corners a quarter. Sum 32 and squared energy 26.25. The letter E uses binary edges. |
| Place five readings on nine positions | Width 5 in scale and zero-pad uses the five values. Width 4 in crop retains five grid samples when centered. | With fitting off, width 1 preserves the spacing. Width 2 doubles it. With fitting on, width 1 already covers all nine positions. |

Java requires matching sizes. Its six binary operation help pages explain
how the first input sets the output grid. The arithmetic, convolution
and correlation defaults are unchanged.

## Verification

The original Java paths failed 6 sample-count, 4 handle and 8 rotation
cases. A separate counter caught the duplicate evaluation. The complete
offline test suite passed all 1,841 tests in a fresh private build.

```sh
mvn -o -Djava.awt.headless=true -Dtest=ProfileWidthWorkflowTest,RectangularRotationWorkflowTest,MathMixedOriginFilterTest test
node docs/audit/evidence/2026-12-18-grid-controls.mjs ../nuthatch-desktop
```

The Java tests cover both origins, real and imaginary channels, editable
threshold chains and four interpolation settings. The Node probe checks
24 input placements, 8 profile transformations, the rectangle and letter
E and 12 bundled OpenCV rotations.

| Java +90° | Before, ms | After, ms | Before, bytes per call | After, bytes per call |
| --- | ---: | ---: | ---: | ---: |
| 95 × 63 | 0.266 | 0.012 | 495,656 | 97,593 |
| 128 × 64 | 0.203 | 0.007 | 506,675 | 132,936 |
| 512 × 256 | 1.901 | 0.217 | 7,396,528 | 2,099,048 |

These local medians cover three JVMs per version on an M4 Pro. Each ran
15 warm-up and 21 measured batches of RotateOp2D.create with centered
complex inputs, default bilinear interpolation and reads of both result
channels. Batches included eight calls for the smaller images and one
for the largest. Thread allocation counters exclude other threads.
The checks cover headless Swing, numerical paths and bundled OpenCV.
Native interaction, browser layout, packaged builds and Windows remain open.
