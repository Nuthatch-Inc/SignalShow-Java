# FFT peaks, display scale and repeat inspection • 18 December 2026

## What students could see

A centered 1024×512 complex tone at (−4, 7) had a unitary magnitude of 724.077 at the right frequency. Both its small and enlarged FFT magnitude previews were entirely black. A centered 255×511 unit constant gave 360.978 at DC but the enlarged view was black. Interpolating a reduced spectrum can skip a one-bin peak. Across four tone locations, four sizes and both origins, the original display produced 14 blank thumbnails and four blank enlarged images. All 64 magnitude rasters now contain a full-strength peak.

If several bins occupy one pixel, the image uses the one with greatest original complex magnitude. Exact ties use the upper row first and the leftmost column within that row. All four components refer to that same bin. Each grayscale range covers its full channel. A student can enlarge a component, turn on the cursor and click the pixel to read the chosen bin. Arrow keys step through individual bins, including weaker neighbors. FFT Help describes the choice, and the enlarged canvas has a tooltip. Adjusting log, squared, phase unwrapping or scale leaves the raw samples intact.

An earlier private version fixed only Magnitude. Five controlled collisions between real and imaginary peaks showed the other components did not agree with that choice. For example, a real peak that should have shown gray 255 instead showed 118. All five now agree on the painted components and clicked coordinates. Enlarging the image can separate bins that shared a pixel in the small view.

The direct **FFT** button, **FFT of Result** and **Plot of Result** for an expression ending in a forward FFT use this convention. A later operation or an inverse transform retains ordinary image rendering. Opening a file named FFT does not change the interpretation. The display uses the expression’s actual outermost operation, including after saving and reopening. The student can still export every original complex bin from the FFT calculation using Export Complex Samples. The ordinary FFT button is a view of the selected source and leaves that source unchanged.

## Geometry and use

At 620×510 content size all four grayscale keys were hidden. Fitted panels now show their keys and axes at 575×485, 620×510 and 800×600. All four small components reserve the same title height. Ordinary images keep their original interpolation. Frequency plots render against the current size and use the same mapping for display and picking.

An intermediate implementation rounded the fitted image twice. In 2,800 deterministic dimension and viewport combinations, 446 lost one or more samples when the entire image should fit. The final geometry sweep showed zero cases with missing or unfilled samples. A separate sweep of nine sizes and both origins found 31,240 disagreements between the enlarged pixels and the cursor’s cells in the intermediate image. The final preview had zero disagreements at 1,452,986 pixels. These comparisons concern development variants and do not represent additional released defects.

Clicking the active Plot or FFT again used to reset options and calculate the image again. The toolbar now keeps an open view only when the source object, its revision, display mode and selected tab agree. Input edits settle first. The panel releases the mapping on close and uses a weak reference to the input of a transformed view. Changing axes, source, seed, linked input or active tab still refreshes the calculation. The noise check edited a Gaussian seed 31 → 17 → 31 through its real editor and recovered the original spectrum exactly.

## Local measurements

Medians on the Swing event thread over nine samples after four warm-ups, headless Java with a 768 MiB heap, using System.nanoTime and ThreadMXBean. Each cycle builds the views and uses real buttons. It excludes native paint. Byte figures are per action, with decimal MB.

| Action | Previous | Combined preview |
| --- | --- | --- |
| FFT re-click, 1024×512 | 46.640 ms, 51.12 MB | 0.002 ms, 232 bytes |
| Plot re-click, 1024×512 | 29.768 ms, 34.30 MB | 0.003 ms, 232 bytes |
| Plot → FFT → Plot, 1024×512 | 75.609 ms, 85.42 MB | 43.297 ms, 52.78 MB |
| Plot → FFT → Plot, 512×256 | 23.509 ms, 22.44 MB | 14.311 ms, 15.03 MB |
| Plot → FFT → Plot, 95×63 | 6.216 ms, 2.46 MB | 7.743 ms, 3.37 MB |

The mapping trades some extra work on small enlarged images for precise correspondence. A magnitude-only comparison build took 63.385 ms and 77.31 MB for the largest cycle. The combined version also avoids generating unnecessary full-size intermediary images for the three remaining components. Raw FFT arithmetic and saved numerical data are unchanged.

## Verification

A clean private copy of local main 2f4b01e plus the standalone 13-file patch passed 1,080 tests in 38 suites with zero skips. FourierViewWorkflowTest covers actual generated tones and controls, resizing, projected values, active cursor, precise clicks, user-edited scale, one-bin movement, phase, exact ties, same-ID source replacement, seed replay, linked inputs, project reopen and raw complex export. SpectrumPreviewTest covers full-size and compressed display geometry. In the earlier baseline 14 selected workflow tests failed. The original numerical Fourier tests still pass. These checks used generated data and no native windows.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ImageProfileWorkflowTest,ImageSampleGridTest,ImageScaleReadoutTest,ImageInspectionWorkflowTest,CursorReadingWorkflowTest,MathPhaseUnwrapWorkflowTest,OverviewLifecycleWorkflowTest,PendingSourceViewWorkflowTest,FourierViewWorkflowTest,ImageEditingWorkflowTest,ImageImportWorkflowTest,ImageExportWorkflowTest,SampledImageOpeningWorkflowTest,MathSampledImagesTest,ProjectIOTest,ComplexDataWorkflowTest,NegativeImageDisplayWorkflowTest,ProfileWidthWorkflowTest,PolarImageWorkflowTest,AnalyticImageHandlesTest,ThumbnailWorkflowTest,FrequencyDemoWorkflowTest,FrequencyImageWorkflowTest,OperationResizeWorkflowTest,OperationEditingWorkflowTest,OperationReopenWorkflowTest,IncompleteCalculationTest,MathArithmeticPrecedenceTest,MathNoiseTest,NoiseParameterWorkflowTest,LinkedSourceWorkflowTest,SampleCacheWorkflowTest,ImportedFftWorkflowTest,ProjectParameterWorkflowTest,HistogramRestorationWorkflowTest,Generator2DWorkflowTest,ImportedImageEditingWorkflowTest,SpectrumPreviewTest test
```

## Checks on the packaged desktop

Open a 1024×512 centered complex tone with three to five cycles horizontally and seven vertically, or use a centered 255×511 unit constant. At 800×600 open FFT, check four keys, expand Magnitude and turn on the cursor. Click the peak. For exp(2πi(−4x/1024 + 7y/512)) expect (−4, 7) and 724.077. The constant gives (0, 0) and 360.978. Check a neighboring bin with an arrow. Return, check Squared, click FFT again and resize. Confirm the setting survives. Repeat on Real Part and Phase at the same frequency. A saved forward FFT using Divide by √N should show the same bin through Plot of Result. Try pointer expansion, Escape and keyboard expansion separately.

The packaged build passed all 2,661 tests. In a disposable window,
`python3 scripts/check_desktop.py Spectrum` checked two synthetic complex
tones at (−3, 7) and (−2, 7), each at phase π/4. The first tone had unit
amplitude and the second had amplitude 0.25. Their 1024 × 512 transform
placed both bins at the same painted pixel in the enlarged view.

The four keys were visible at 800 × 600. After resizing to 1200 × 900,
clicking the peak read the stronger tone. A one-bin step read its weaker
neighbor. Squared, Logarithm and that selection survived another FFT
click. Real, imaginary and phase at the same pixel agreed on the first bin.
The script uses Swing controls, painted pixels and dispatched mouse events.
Physical input, actual device latency and spoken feedback remain separate.
