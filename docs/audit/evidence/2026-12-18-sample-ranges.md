# Avoid losing a reading to underflow or a failed export

December 18, 2026. Starting from `f812ea2` on a Mac with JDK 25,
I opened generated recordings and images through both numeric readers.
The ordinary reader accepted a value such as `1e-399` as zero. The
complex reader also accepted infinity, NaN and Java suffixes such as
`1D`, which can start another recording. A complex export could replace
a good file with a result the Data editor would refuse. Exporting two
individual parts had the same problem in the second channel.

## Range and recovery

The [token checks](../../../src/main/java/signals/io/SampleText.java)
accept finite decimal values, including subnormal values, signed zeros
and decimal exponents. When a number parses to zero, the digits before
the exponent establish whether the reading was zero. A nonzero reading
that is too small for double precision needs rescaling. Ordinary
[Data files](../../../src/main/java/signals/io/TextImport.java) retain
support for regional grouping and decimal characters. The complex
format uses a point. Java source literals with a type suffix or a
hexadecimal exponent fall outside both decimal formats.

- [Plain and localized text](../../../src/test/java/signals/io/TextImportTest.java)
  read `5e-324` and `-3e-324` as the two smallest magnitudes with opposite
  signs. `0e-399` and `-0.0e-420` remained distinct, including with a
  decimal comma in German. Out-of-range entries identified samples 2
  and 4 in the curve and grid.
- [Complex tests](../../../src/test/java/signals/core/ComplexDataWorkflowTest.java)
  reported real sample 1 and imaginary sample 3 of 4. The import action
  gave an error and left the library and current folder unchanged, then
  loaded the corrected file with the same name. Export checks kept the
  original bytes on a late failure.
- [Individual files](../../../src/test/java/signals/gui/ExportOptionsTest.java)
  kept both earlier destinations when imaginary sample 4 was infinite.
  After correction all three cases wrote the new pair, for 1D TXT and
  2D TXT and CSV. Raster images and project files are separate formats.
- The packaged [Swing check](../../../scripts/ExportDesktopCheck.java)
  approved replacing a four-sample complex recording. The warning
  identified imaginary sample 3 without suggesting a folder change.
  The prior bytes matched. Correcting that sample to −0.125 and
  confirming replacement again saved all four imaginary values.

## Cost

A 45,728,485-byte Java FFT from the Chirplet exchange check contains
2,097,152 values. Two runs of seven timed reads after four warmups per
process, in original, revised, revised, original order, gave medians of
464 and 490 ms before validation and 479 and 483 ms with validation.
The ranges overlap. This compares `ComplexIO.readSamples` with a
768 MiB heap before the shared helper was extracted. It excludes model
construction and rendering. The trials do not establish a speedup.
