# Editing Scale, Offset, Clip and Threshold, 18 December 2026

## Student-visible failures

- Subtract Mean on the 32-sample constant 0.1 − 0.2i left residuals of −4.16 × 10⁻¹⁷ and 8.33 × 10⁻¹⁷. Signum turned these into −1 and 1. At 95 samples the signs reversed. Threshold at zero missed equality in one channel. Subtract Mean now gives zeros in both channels, including on 17 × 13 and 32 × 16 images. Centering 0.1, 0.2 and 0.3 also preserves zero at the middle sample.
- Offset displayed a coefficient of 0.0001 − 0.0002i as zero in both channels. Negate and Scale left the following sum ungrouped. Result labels now group their inputs, retain the complex coefficient and distinguish Negate from Invert, which keeps zero samples masked. Threshold identifies both outputs and the signed comparison. Clip identifies the limits.
- Enter after typing 200000 showed 200000, left the spinner at 0.0001 and used 20000 in the calculation. Rejected entries now restore the committed value. Earlier project values outside ±100000 can reopen for editing.
- Reversed Clip limits mapped 0 and 3 to 2 and 1. New edits keep the limits ordered. Reopening an earlier project preserves the original settings and samples, displays a correction and lets the student repair a copy. Threshold still permits reversing the two output levels.

## Checks and limits

[PointwiseEditingWorkflowTest](../../../src/test/java/signals/core/PointwiseEditingWorkflowTest.java) exercises Swing entry, Enter, Escape, focus changes, both dimensions, labels, Help, copied projects, reversed limits and signed outputs. [MathCenteredChannelsTest](../../../src/test/java/signals/core/MathCenteredChannelsTest.java) checks centered and uncentered inputs, equality, tightly clustered values, cancellation and overflow. All 16 new tests exposed issues on a3f8f27. The corrected code passed 79 focused tests. A clean a3f8f27 archive with the demonstration and pointwise changes passed 2,407 headless tests.

A separate temporary calculator check used each of the five parameterized operations in both dimensions, including the downstream intensity cache, invalid entry, save/reopen and the next arrow step. In 112 prior projects, 48,160 channel values were checked. The 3,440 signed values downstream of removing a nonzero constant changed to zero. Other results stayed unchanged. Every copy retained the original options, and every recalculated output survived another save and reopen.

The mean calculation reuses the compensated sum. It removes a nearby offset before averaging clustered values, scales extreme inputs and retains the low part of totals at non-power-of-two lengths. Direct CPU comparisons with Chirplet agreed numerically on 601 generated means and all 128,436 centered samples. Java Threshold compares signed values. For equivalent Chirplet settings, turn off the absolute comparison and keep the two components independent.

On an M4 Pro with JDK 25 and a 384 MB heap, each measurement took the median of 15 batches after 10 warmups. For a 512 × 256 complex image, Subtract Mean took 0.37–0.88 ms after and 0.18–0.31 ms before, allocating about 2.10 MB in either case. On 255 × 127 images, measured times rose from 0.052–0.074 ms to 0.091–0.278 ms. Recovering the remainder can raise allocations from 0.52 MB to 1.04 MB on these odd grids. Cases included constants, seeded noise, a large offset and periodic samples. Timings exclude display and disk I/O.

## Desktop checks

The [desktop exercise](../../../scripts/PointwiseDesktopCheck.java) used an
800 × 600 SignalShow window and the packaged menu commands. With a
32-sample curve and a 17 × 13 image, it checked both channels of the
result, edited values through the fields, tried invalid entries and opened
Help. The labels and the three saved systems per editor agreed with the
original calculation after reopening. The German run initially failed on
a literal decimal point in the test. The fields and the expected equations
now use regional separators. The pointwise tests and the desktop exercise
passed with both decimal points and decimal commas.

A separate check reopened four of the earlier Clip projects through the
application’s file chooser. The limits were 2 through 1 and −2,500,000
through 2,500,000 in each dimension. The values and warning fit the panel.
I changed the limits to −1 and 1 and saved a copy each time. All 506 complex
samples survived the second open. These checks cover editor input and project
storage. Importing a delimited text file uses a separate reader.

The full package passed 2,412 tests with no skips and ten selected
desktop exercises. These used Swing actions in disposable windows.
Physical key entry and screen reader output remain separate.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=PointwiseEditingWorkflowTest,MathCenteredChannelsTest,ImageImportWorkflowTest,MathComplexOperationsTest,MathPrincipalRootTest,BasicWorkflowTest test
mvn -o '-DargLine=-Duser.language=de -Duser.country=DE' -Djava.awt.headless=true -Dtest=PointwiseEditingWorkflowTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Pointwise Calculus Components Project Translate Circular Noise Convolution Wave Image
```
