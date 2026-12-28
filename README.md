# SignalShow for Java

Create a signal or image, change its parameters and inspect its Fourier
transform. A calculation stays linked to its inputs, so you can change
a source and compare the new answer.

[Download SignalShow 1.3.0](https://github.com/Nuthatch-Inc/SignalShow-Java/releases/tag/v1.3.0)
for Windows x64, Mac with Apple silicon or Java 25 and later. The
[release notes](docs/releases/1.3.0.md) introduce editable projects,
new operations and how to exchange complex samples with Chirplet.
You need version 1.3.0 or later to open an editable project from this release.

## Try a signal

1. In **1D**, open **New 1D Predefined Complex Function** and choose
   **New 1D Complex Exponential**. Inspect the real and imaginary curves.
2. Choose **New 1D Mathematical System** in **1D**. Click **Choose a
   unary operation**. Select **FFT**, then choose the exponential as
   its input. Inspect which frequency has the peak.
3. Select the original signal in the library on the left and change its
   period, X₀. Return to the calculation and see how the peak moved.
4. With the calculation selected, choose **File → Save Project…**. Open the
   resulting `.ssproj` file with **File → Open Project…**. The calculation
   and its inputs appear together at the end of the library.

## Which file should I use?

| I want to… | Command in File | What I can reopen |
| --- | --- | --- |
| Keep editing my work | Save Project… | The selected signal or system, its operations and every linked input. Shared inputs remain shared. |
| Move samples between programs | Export Complex Samples… | Both channels, dimensions, origin and label. Use Import Complex Samples… to load them as sampled data. |
| Work with a component such as magnitude | Export Function as Data or Image… | A separate file for each selected part. |
| Show the current view | Save Screen Shot… | A picture of the view. |

Opening a project leaves the earlier library entries in place. The new
project has its own copies of the inputs. Select the *calculation* before
saving to keep its entire chain. Saving only the source leaves out downstream
calculations. Demo windows support screenshots. To save the signals behind
a demo, select their library entries.

To keep a separate set of samples in the current session, click **Copy
Result to Library** below the calculation. Changing the source later
updates the linked calculation and leaves the copy alone.

Square Root now gives the principal complex root. For example,
the root of 3 + 4i is 2 + i. Power with exponent ½ gives the same answer.
Choose **Componentwise Square Root** to work on each channel separately.

## Comparing calculations

- For a signal on a signed axis, try **Signed Bessel** at order 1. The
  two sides have opposite signs. **Bessel** uses distance from the center
  and gives matching values on both sides.
- **Divide** estimates the ratio at a shared zero from samples on either
  side. For measured images, select **Regularize small divisors** to
  keep each quotient independent of neighboring pixels.
- Try **Cepstrum** on a pulse and a weaker echo. **Magnitude** discards
  spectral phase. **Complex** keeps the unwrapped phase after removing
  circular delay. **Inverse** cannot restore a shift or discarded phase.
  **Legacy magnitude** keeps the old rule for exact zeros.
- In **Poisson Process**, use **By coordinate** to keep events in place
  when you resize a centered signal. **New 1D Complex Poisson Process**
  gives each event a phase. In **Phase Detour**, select **Random Phase**
  and try **Reroll**. Return to a seed to reproduce the same pattern.
- When inputs have different origins or sizes, select **Align
  coordinates** in the operation. The second input lines up with the
  first by coordinate. Uncovered positions receive zeros. The default
  pairs equal-sized inputs by storage position.
- Choose **Data** to load your own readings. In 1D, **scale by factor**
  sets the sample spacing. A factor of 2 interpolates one extra value
  between neighboring readings. **On grid** counts the positions covered.
- For **Rotate**, positive angles start clockwise around the image
  midpoint. Choose **Counterclockwise** and **Center sample** to use
  Chirplet’s rotation convention. In **Rectangular Aperture**, **Half**
  gives samples on a single edge half the amplitude and corners a quarter.

This build saves version 3 projects and opens versions 1 through 3.
Use the newer build when reopening a new file.

## Build and test

Use JDK 25 and Maven. [Build instructions](BUILD_INSTRUCTIONS.md) cover
the bundled Java Advanced Imaging libraries, tests, executable JAR and
the optional Swing file workflow.

The application starts in `src/main/java/SignalShow.java`. Its models,
generators, operations and interface are under `src/main/java/signals/`.
The [testing matrix](docs/audit/index.html) links to numerical evidence,
common workflows and differences from Chirplet. [JAVA_TEST_PLAN.md](JAVA_TEST_PLAN.md)
tracks the current audit. The earlier Julia server notes in
[QUICK_START.md](QUICK_START.md) describe a separate prototype.

## License

Check source headers and the applicable license files before distributing
a build. Bundled JAI libraries retain their original licensing terms.
