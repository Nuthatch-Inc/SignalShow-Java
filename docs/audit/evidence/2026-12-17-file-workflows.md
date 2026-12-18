# Complex samples and file exports · December 17, 2026

**Verified locally.** All 69 focused checks passed on macOS arm64 with Java
25.0.1 and offline Maven 3.9.11. This release audit used generated samples,
the production file paths and headless Swing controls. Next, open a packaged
build to check native chooser focus, keyboard navigation and replacement prompts
on macOS and Windows. No native window or test service is running.

## BUG-081 · Importing incomplete or incorrect files

Against `23e18e737342`, a marker other than 1D was treated as 2D, extra
samples were ignored, and short or invalid input could throw on the event
thread. A missing file returned null. Eleven new failure cases reproduced
these behaviors or the absence of recoverable validation.

Import Complex Samples now reads text on a Swing worker, checks geometry,
origin and both complete arrays, then constructs the sampled function and
updates the list on the event thread. Errors identify the file and allow
another attempt. Cancel and failed import leave the list and directory
preference unchanged. Export Complex Samples preserves the existing exchange
format. It stores sampled channels, dimensions, origin and name.

Checks include both origins, real-only and imaginary-only signals, odd 5 × 3
images, complex rectangles, Unicode names, decimal points under different
regional settings, operation results and reuse after reopening.

## BUG-082 · Protect existing files and report failed exports

Screen shots offered TXT and CSV although their writer could only save images.
A failed JPEG encode reported success. Empty channel selections closed the
dialog and changed defaults. Two dotted names could resolve to the same file.
A constant channel at gray level 127 turned black when exported with its
identical imaginary part because the common range had zero width.

The dialogs now label the filename and format, disable empty submissions and
ask before replacing the actual destination files. They keep changes to
settings until the write succeeds. All selected files are encoded in the
destination folder and checked before the first move. An existing file is
replaced atomically or the save fails with a request to choose a new name.
Atomicity applies per file. A later storage failure can leave a partially
moved group, in which case the error gives the count saved.

Tests decode all four screenshot formats, compare the eight 1D and 2D
component exports against independent values, and verify shared image ranges
including the constant case. Cancellation, partial writes, changed destinations,
missing folders and retries were exercised with temporary files. Physical disk
failure, network shares and interruption during the final moves remain untested.

## Local timing

A generated 512 × 256 centered image used real `cos(0.03 k)` and imaginary
`sin(0.03 k)` values at row-major index `k`. Both versions wrote 5,147,540
bytes. Two warmups preceded five timed repetitions of `ComplexIO.write` and
`ComplexIO.read`, checking exact channel equality outside the timed intervals.
The local medians changed from 273.54 to 48.19 ms for reading and 27.51 to
13.95 ms for writing. These numbers exclude native dialogs and drawing.

```sh
mvn -o -B -ntp -Djava.awt.headless=true \
  -Dtest=ExportOptionsTest,ImageExportWorkflowTest,ComplexDataWorkflowTest,SampledImageOpeningWorkflowTest,SavePathTest,OutputFileTest test
```

## December 18 follow-up with the packaged JAR

After the 1,725-test run, offline Maven packaging completed on the same
isolated source. The executable archive retained the existing 1.2.7 version
label. Its ZIP entries, main class, project and export classes, both square
root classes and the three related help pages were verified. The archive
stayed in the test directory.

A separate headless Java caller used only that JAR and the JDK. For each
origin, it created a 95 × 63 complex image by squaring a known curve
pointwise. For row-major index k > 0 the expected root had real part
`1.25 + sin(0.018 k)` and imaginary part `cos(0.017 k)`. At k = 0 the
expected root was 2i. The caller exported and reopened the complex samples,
linked Square Root, saved and restored the two-node project and applied an
unscaled Fourier transform followed by its inverse divided by the sample
count. The largest absolute complex error among 5,985 samples was
5.82 × 10⁻¹⁵ with the centered origin and 6.02 × 10⁻¹⁵ with the corner
origin. Both magnitude PNGs decoded at 95 × 63.

This checks the packaged Java classes on synthetic data. Native installers,
window startup, visible dialogs and publication remain separate.
