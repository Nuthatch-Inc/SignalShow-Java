# Circular convolution and correlation, 18 December 2026

The implementation already gave the correct displacement sign and magnitude. The previous Help illustrations for two-dimensional correlation and autocorrelation reversed the sign of the second Y argument. The 1D convolution illustration showed two arguments for a 1D filter. Their continuous integrals also left the actual boundary and normalization unclear. Help now uses selectable text, finite circular sums and a shared example. The operation names on newly calculated results identify the circular, unnormalized sum. Correlate labels the second input as its reference. The alignment setting and previously sampled labels survive saving and reopening.

## Independent checks

- [CircularProductWorkflowTest](../../../src/test/java/signals/core/CircularProductWorkflowTest.java) checks both channels at every position against hand-counted indices in centered and corner-origin 9-sample signals and 9 by 7 images. For A = 2 + 3i at (3, 2) and B = 1 − 2i at (2, 1), convolution on the centered grid gives 8 − i at (−4, 3). Correlation gives −4 + 7i at (1, 1). Swapping inputs gives −4 − 7i at (−1, −1). Autocorrelating the two points together gives 18 at zero lag and both conjugate side peaks.
- On a 95 by 63 complex reference with markers at three corners, the correlation magnitude peaked at the requested wrapped displacement (17, −13), then (−4, 3) after editing the reopened translation. The peak was 23 with zero imaginary part for both origins. The first six numerical cases also passed before the update.
- [OperationEditingWorkflowTest](../../../src/test/java/signals/gui/datagenerator/OperationEditingWorkflowTest.java) uses the binary chooser and **Align coordinates** with a 9 by 7 centered image and a 7 by 5 corner-origin reference. It checks that the control enables the calculation, drops an out-of-grid marker before wrapping and preserves the result, input channels and alignment after reopening.
- Tests also parse the three Help pages and preserve sampled labels in both dimensions. Nine of the eleven new checks failed on the previous labels or Help. All eleven and the full 2,342-test headless build based on `69f2fd1` passed.
- In a separate compatibility check, 168 generated version 3 calculation projects from the pre-change implementation reproduced all 616,368 channel values exactly after opening and after another save. These included shared inputs, distinct inputs, matched and different origins, smaller and larger references, widths 9, 32, 64, 95 and 97, and 1D and 2D data.

## Measured allocation and time

The two forward transforms can share one calculation's private axis plans. When alignment creates two temporary sample arrays, the second transform can use them in place. Signal data stays read-only. Existing tests include partially shared input channels.

| Operation and inputs | Previous ms | Current ms | Previous bytes | Current bytes |
| --- | ---: | ---: | ---: | ---: |
| Convolve, distinct 4095 | 0.754 | 0.656 | 1,182,368 | 854,488 |
| Correlate, distinct 4095 | 0.750 | 0.648 | 1,182,344 | 854,464 |
| Convolve, aligned 95 by 63 | 0.810 | 0.812 | 335,336 | 224,272 |
| Correlate, aligned 95 by 63 | 0.812 | 0.810 | 335,352 | 224,288 |
| Convolve, aligned 512 by 256 | 6.682 | 6.796 | 6,331,320 | 4,221,616 |
| Correlate, aligned 512 by 256 | 6.707 | 6.827 | 6,331,336 | 4,221,632 |

A temporary harness alternated previous and current transform methods on the same complex inputs and result-label code within one JVM. Medians of 25 pairs after 12 warm pairs on an M4 Pro with JDK 25 and a 384 MiB heap. The smaller cases used two calculations per measurement, the largest one. Bytes count calling-thread allocations. At 512 by 256 alignment saved one third of these allocations and took about 2% longer. This does not measure display latency. No native window was opened for this check.

`mvn -o -B -ntp -Djava.awt.headless=true -Dtest=CircularProductWorkflowTest,OperationEditingWorkflowTest,ImageCorrelationReuseTest,CoordinateAlignmentTest,MathSpectralOperationsTest,MathMixedOriginFilterTest,TransformLabelTest test`

## Desktop integration

[CircularDesktopCheck](../../../scripts/CircularDesktopCheck.java) builds
the aligned image example in an 800 × 600 window. Copy Result to Library
stays disabled until the two differently sized inputs can be combined.
Turning alignment off clears the result. Restoring it, navigating the
expression, changing views and saving preserve the peaks and both
source images. In the reopened correlation the 500-valued marker
outside A's grid remained in B and contributed nothing to the result.

The combined package and the [selection checks](2026-12-18-operation-revisits.md)
also verify that clicking a term leaves the result alone until an input
or setting actually changes.
