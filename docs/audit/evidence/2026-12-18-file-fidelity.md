# SignalShow text exports, paired images and editable sample files

18 December 2026. Generated signals only. Swing components, isolated desktop windows and local temporary files.

## Transfer samples between locales

Export both channels as TXT from the component dialog, then reopen each through the Data reader. In the original 16-sample trace and 4×4 image, 10 of 32 values in each case changed by a factor of 1,000 under German, Italian and Spanish number settings. A sample of 1.234 returned as 1234. US and French settings passed. An independent German import of 1.0E7 also returned 1.0E8 because the regional parser counted the E in a thousands group.

The writer spells ambiguous decimals such as 1.234 as 1.2340. The reader now checks for digits in a possible thousands group before consulting the local parser. Existing bare 1.234 remains a regional integer in German files. Without metadata an old decimal export and a grouped integer are indistinguishable. Comma decimals, 1.234,5 and 1.234.567 still work. CSV and Export Complex Samples retain their previous syntax. For exact rectangular dimensions and origin use a project or Export Complex Samples. The Data editor still center-pads by design.

[ExportOptionsTest](../../../src/test/java/signals/gui/ExportOptionsTest.java) passes both channels through the actual dialog plans and Data readers for all five locales. The cases include signed zeros, a subnormal and large exponents. [TextImportTest](../../../src/test/java/signals/io/TextImportTest.java) checks the localized forms and signed exponents. Both dimension checks and the exponent check failed on the original sources.

A separate 262,144-value scientific-notation import with German formatting fell from 80.1 to 51.5 ms and from 193.8 to 95.3 MB of calling-thread allocations. Corresponding US times were 49.5 and 52.9 ms. Ordinary decimal input under German formatting went from 63.1 to 50.7 ms.

## Decline a paired PNG replacement

The original dialog requested both channel arrays on Swing before confirming an overwrite. A 4096×4096 Gaussian with cached magnitude and 0.7-radian phase needed two more 128 MiB arrays. The median time spent planning the files on Swing fell from 70.45 to 0.15 ms. This measurement excludes image encoding.

The serial output worker now computes the common brightness scale after confirmation. The component regression saw two reads before cancellation in the old code. It now sees zero, leaves the existing file untouched, and writes no companion file. Accepting the retry reads samples off Swing and decodes the expected brightness levels of 85 and 170.

## Save and reopen editable projects

Bulk transfers pass the same big-endian doubles through the existing CRC32C stream with at most 64 KiB of shared scratch space per project. [ProjectSampleStreamTest](../../../src/test/java/signals/core/ProjectSampleStreamTest.java) compares bytes against independent scalar writes across block boundaries and reopens both channels of a 16,385-point trace and a 257×65 image. The older project validation and corruption tests pass. No format change.

| Complex input | Save before → after, ms | Open before → after, ms |
|---|---:|---:|
| 65,535 samples | 1.97 → 0.87–0.88 | 1.61 → 0.56–0.59 |
| 131,071 samples | 3.18 → 1.50 | 2.89 → 0.78–0.87 |
| 1024×1024 | 23.57 → 5.92–9.48 | 22.61 → 4.58–4.83 |
| 2048×1024 | 43.68 → 12.38–24.49 | 41.36 → 8.11–8.18 |

The benchmarks used seven timed local runs after two warmups. The project ranges show the medians of two revised runs. Each staged file matched the original byte for byte, including the checksum. Reopening both versions preserved each channel's raw bits, including negative zero, tiny and very large values, infinities and distinct NaN payloads. The project and text probes used a 384 MiB heap, the 4096² planning probe 1,100 MiB. Results depend on local storage and cache state.

## Packaged dialogs

The [desktop exercise](../../../scripts/ExportDesktopCheck.java) failed
on the first real channel in German format on `5101cd2`. In the revised
package it opened the export menu and wrote the two components of each
signal in an isolated home. The Data readers recovered every value
under US, German, Italian, French and Spanish conventions. The test
declined replacing an existing real PNG and verified that SignalShow
kept the original and created no imaginary file. Exporting a new pair
gave 85 and 170 for −1 and 0 on the shared range −2 through 1.

The integrated package passed 2,443 headless tests without skips. Checks
use local files. Physical storage, other applications and screen reader
speech remain separate.

```sh
mvn -o -Djava.awt.headless=true -Dtest=ExportOptionsTest,ImageExportWorkflowTest,TextImportTest,ProjectIOTest,ProjectSampleStreamTest,SampleLoadWorkflowTest,ProjectActionTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Export Sampling Project Image Cursor Handle Noise Pointwise Calculus Convolution
```
