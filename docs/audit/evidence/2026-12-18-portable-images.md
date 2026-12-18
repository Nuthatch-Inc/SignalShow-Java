# Measured image imports and complex files

December 18, 2026. Compared local SignalShow `dda9dad` with the next
packaged jar on JDK 25. All files were generated for these checks.
SignalShow's image loader keeps its padded square and numerical ranges.

## A faint checkerboard

Use **Load Image** in a 2D Data term. The [desktop check](../../../scripts/ImageDesktopCheck.java)
generates a 128 × 64 checkerboard with alternating 2560 and 2561, first in
a binary grayscale PGM and then in the red channel of a 16-bit RGB PNG.
Both files have a full scale of 65535. The desktop loads each into a
128 × 128 centered signal, takes Real, applies Threshold and exports both
parts through the menu.

| Source | Values expected | Cutoff |
| --- | --- | --- |
| PGM | 2560 and 2561 | 2560.5 |
| 16-bit sRGB red | 2560/257 and 2561/257 | 2560.5/257 |

Before the repair Java refused all six portable examples. It opened the
PNG but rounded both levels to 10. The same happened for a generated
TIFF. The high-depth red path now keeps fractional values on the existing
0 to 255 scale for non-premultiplied 16-bit component sRGB. Other color
models still use the existing conversion. Grayscale preserves raw values,
including the floating-point TIFF regression. Projects containing previously
imported values retain those arrays. Reimport the image to recover detail.

All 32,768 exported values matched per image. The [26 reader checks](../../../src/test/java/signals/io/PortableImageImportTest.java)
cover plain and binary files, single-pixel bits, header comments, padding,
cancellation, malformed records and buffer boundaries. Every one of the
65,536 input levels survived separate PGM and red PPM ramps.

[PBM](https://netpbm.sourceforge.net/doc/pbm.html) uses black and white
codes that map to 0 and 1 respectively in the signal.
[PGM](https://netpbm.sourceforge.net/doc/pgm.html) keeps its integer codes.
[PPM](https://netpbm.sourceforge.net/doc/ppm.html) scales the selected red
code by 255 divided by the declared maximum. Use one image per file.
The [Data topic](../../../src/main/resources/functiondoc/data2D.html)
explains how to compare with Chirplet. This is a sample import. Physical
intensity measurements also require a calibrated source.

## Local read timings

Each column gives a median of 11 calls to ImageImport.readSamples after
four warm-ups, on the same M4 Pro. Ran the original jar, the new jar
twice and then the original again with a 768 MiB heap. Timings include
a file read and conversion into the padded grid. They exclude painting.
In the 1024-square sources the red channel cycles through 0 to 65535.
The other two channels use the same pseudo-random pattern on both builds.
The standard image uses the high byte for red.

| File | Original, ms | New, ms | New thread allocations per read |
| --- | ---: | ---: | ---: |
| 8-bit PNG | 28.0 / 27.1 | 26.9 / 28.5 | 15.54 MB |
| 16-bit PNG | 54.2 / 54.3 | 40.8 / 43.1 | 16.36 MB |
| 16-bit TIFF | 15.2 / 14.5 | 2.82 / 2.85 | 21.08 MB |
| Binary PGM | Unsupported | 2.29 / 4.52 | 8.41 MB |
| Binary PPM | Unsupported | 5.04 / 5.88 | 8.41 MB |

Measurements use System.nanoTime and ThreadMXBean. The original color
path returned 256 distinct red values in all three comparisons. The new
one retained all 65,536 in the two high-depth cases. Timing varies by
cache, runtime and source compressibility.

## Packaged checks

The jar passed all 2,687 tests and ten desktop workflows, including
Image, Spectrum, Profile, Project and Export. To repeat the checkerboard,
run `python3 scripts/check_desktop.py Image` after packaging.

In a separate disposable window, **Import Complex Samples…** opened
six TXT downloads from Chirplet `main-Ro4SSlvt.js`. All 392 pairs and
origins matched the text, including two eight-point signals, an 8 × 41
fractional Fourier stack and three 4 × 4 fields. Saving and reopening
both FFT results and the stack preserved both components. For an even
number of rows the two applications place the centered origin one row
apart. The file retains top-first pixels. A phase ramp in the transformed
four-row impulse agreed with the sampled origin. No private images or
documents were used.
