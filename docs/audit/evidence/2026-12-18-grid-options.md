# Matching rotation and aperture examples

## Controls

- Java Rotate keeps clockwise positive angles and the image midpoint as
  defaults. Choose **Counterclockwise** and **Center sample** to match
  Chirplet's Rotate geometry. A point at (35, 16) on a 64 × 32 canvas
  moves to (31, 19) under the defaults or to (32, 13) under these choices
  at +90°, counting columns and rows from the top left.
- Java Rectangular Aperture keeps **Full** edge weight. Choose **Half**
  for half amplitude on edges and a quarter at corners. For unit
  amplitude, half-width 4 and half-height 2, Full gives sum and energy
  45. Half gives sum 32 and energy 26.25, matching Chirplet width 8 and
  height 4. The separate letter E remains binary.

## BUG-112

For a 95 × 63 grid, set the center to 0 and the half-width to the next
representable number below 1. The original rectangle counted x = 1 as
inside when centered, outside at the corner. Adding the storage offset
before rounding brought the right edge onto the sample. Both edge
choices now test coordinates before applying the storage offset. A
residual check distinguishes an exact tie from a subtraction rounded
to the edge. Tests cover neighboring widths and center shifts of ±10⁻¹⁸.

## Verification

```sh
mvn -o -Djava.awt.headless=true -Dtest=MathRotationInterpolationTest,OperationPreviewLayoutTest,RectangularRotationWorkflowTest,MathApertureGeometryTest,ProfileWidthWorkflowTest,ProjectIOTest,MathGridOptionsTest,GridOptionsWorkflowTest test
node docs/audit/evidence/2026-12-18-grid-controls.mjs ../nuthatch-desktop
```

282 retained Java checks passed in the isolated build with the version 3
project fields. All eight combinations of direction, pivot and edge weight
survived copying and project round trips. Changing an opened aperture
updated the linked rotation. A synthetic version 2 project and a version 1
header written with the same older payload opened with the three original
defaults. The Swing tests cover actual selectors, replacing an edited term,
focusable choices, parameter events and the preview width.

An additional local probe compared both channels against Chirplet
bab9476a98554bb7d60ddc96070903d3f839bbaf. On 64 × 32, 95 × 63 and 64 × 95
images and their transposes, each pixel held its column and row numbers
plus 1. Row order was reversed at the OpenCV boundary. All 451,616 channel
samples across 48 linear and cubic rotations by ±90°, 180° and 270°
matched exactly, including clipped edges. For 37° and −19°, 10,584
bilinear interior samples in the central 21 × 21 regions differed by at
most 0.01641 pixel. The two interpolation implementations need not agree
at other angles or across their outer boundaries. All 36 half-weight
rectangles matched Chirplet's Float64 model, including clipped edges,
fractional shifts and near-edge samples.

On a 512 × 256 grid, full edges took a local median 0.054 ms and 1,052,704
bytes per call, down from 0.136 ms and 2,102,304 bytes. Half edges took
0.082 ms and 1,052,704 bytes. The generator reuses one horizontal profile.
These are medians of three JVM runs with 20 warm-up and 31 measured calls
per run on macOS arm64, JDK 25.0.1. They exclude rendering. Native use,
Windows and browser GPU presentation remain open.
