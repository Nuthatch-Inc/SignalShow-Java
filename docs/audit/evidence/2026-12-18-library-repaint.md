# SignalShow library previews and a 2048 × 1024 calculation

December 18, 2026. Mac M4 Pro, JDK 25, package at `cf2bde1` and this
revision. Repainting linked images in the library used to rescale the
original image on each pass. This happened even when only the selection
border changed.

## Repeated paints

[ThumbnailRepaint](ThumbnailRepaint.java) paints a 160-pixel-wide
library row on the Swing event thread in a headless JVM. Each result
uses the median of 11 paints after three warmups. Bytes count allocation
on that thread per paint, including the renderer. The reference and final
builds produced identical image hashes for all six rows.

| Input | Time before and after, ms | Bytes before and after |
|---|---:|---:|
| 512 × 512 | 6.205 → 0.049 | 6,981,208 → 1,808 |
| Linked intensity | 6.047 → 0.062 | 6,981,464 → 2,064 |
| 1,024-sample curve from that input | 1.371 → 1.675 | 79,800 → 1,888 |
| 1024 × 1024 | 20.281 → 0.047 | 25,818,808 → 1,808 |
| Linked intensity | 19.091 → 0.068 | 25,819,064 → 2,064 |
| 1,024-sample curve from that input | 2.019 → 0.976 | 79,800 → 1,888 |

The two curves have different shapes. Curve allocation fell consistently.
Their paint timings did not. The entire 1024-square probe's maximum
resident size went from 282 to 178 MiB. These numbers exclude the cost of
building the first graphic from a new or edited source.

## Defects and checks

- BUG-129. Hovering made the renderer invalidate each preview. Linked
  outputs also invalidated their own images. An unchanged image now keeps
  just its displayed pixels between paints. Edits and size changes still
  cause redraws. Curves keep their vector shapes at the current size.
- BUG-130. After an edit, the enlarged image and its term shrank from
  256 pixels to 128. Switching from a variable list width to the normal
  small preview could instead retain the wrong larger size. One shared
  renderer checks the requested size for both types of image.
- BUG-131. A 512 × 1 or 1 × 512 strip could scale to zero in one direction.
  Reserving one pixel alone avoided the exception but gave a featureless
  line. Bilinear sampling now extends the boundary when the source or
  destination spans one pixel along an axis. The test compares all 128
  displayed values against a known ramp within two grayscale levels.

The [thumbnail tests](../../../src/test/java/signals/core/ThumbnailWorkflowTest.java)
started with nine failures and four exceptions. All 19 now pass, including
repeated paints, changes of dimensions, signed ramps, both origins, the
cached linked result and 1D channel edits. The package passed 2,114 tests
and both earlier Swing checks.

## Larger desktop example

[LargeImageDesktopCheck](../../../scripts/LargeImageDesktopCheck.java)
opened a 2048 × 1024 complex field with two rectangular apertures, added
AutoCorrelate, checked repeated library paints, opened Plot of Result,
visited the input editor and returned to the plot. The maximum absolute
channel error over 2,097,152 pixels was 2.866 × 10⁻¹³ on each visit.
The [independent calculation](ImageCorrelationMemory.java) counts the
overlap of every pair of rectangles at each cyclic displacement.

The editor and first library paint took 579 ms, the plot 329 ms and the
round trip to the input 315 ms. The heap, sampled every 5 ms, peaked at
626 MiB. The process peaked at 849 MiB resident. This was one cold Mac
desktop run in a JVM capped at 1,536 MiB. Sampling can miss short peaks.
A maximum size, other operations, simultaneous projects and low-memory
recovery remain separate questions.

## Repeat on a Mac

Build the package, then use its JAR and temporary directories. The desktop
probe uses the application’s controls in one disposable session. Run it
on its own and verify it exits.

```sh
out=$(mktemp -d)
jar=target/signalshow-1.2.7.jar
javac -d "$out" -cp "$jar" docs/audit/evidence/ThumbnailRepaint.java docs/audit/evidence/ImageCorrelationMemory.java scripts/ProjectDesktopCheck.java scripts/ImageDesktopCheck.java scripts/LargeImageDesktopCheck.java
/usr/bin/time -l java -Xmx512m -Djava.awt.headless=true -cp "$out:$jar" signals.core.ThumbnailRepaint 1024
home=$(mktemp -d "$TMPDIR/swing-check-XXXXXXXX")
/usr/bin/time -l java -Xmx1536m -Duser.home="$home" -cp "$out:$jar" LargeImageDesktopCheck
```
