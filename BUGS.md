# BUGS

This file documents known bugs and issues in the SignalShow-Java repository. Use the entries below to collect bug reports, with reproducible steps, impact, and any temporary workarounds.

ID format: BUG-### (e.g. BUG-001)

---

## Template

- ID: BUG-XXX
- Title: Short descriptive title
- Status: open / in-progress / resolved / wontfix
- Reported by: <name>
- Date: YYYY-MM-DD
- Environment: OS, Java version, branch, steps to reproduce
- Description: Detailed description
- Steps to reproduce:
  1.
  2.
  3.
- Expected behavior:
- Actual behavior:
- Logs / stacktrace:
- Temporary workaround:
- Notes / PR:

---

## Example

- ID: BUG-001
- Title: Script fails when class files missing
- Status: resolved
- Reported by: julietfiss
- Date: 2025-10-09
- Environment: macOS, openjdk 11, branch main
- Description: Running `./run-signalshow.sh` failed with "Error: Could not find or load main class SignalShow" when class files were not compiled.
- Steps to reproduce:
  1. Clone repository
  2. Remove `SignalShow/SignalShow.class` if present
  3. Run `./run-signalshow.sh`
- Expected behavior: Script should compile sources and run the application.
- Actual behavior: Java threw ClassNotFoundException because `.class` not present.
- Logs / stacktrace:
  Error: Could not find or load main class SignalShow
  Caused by: java.lang.ClassNotFoundException: SignalShow
- Temporary workaround: Manually compile with `javac SignalShow.java signals/**/*.java` before running.
- Notes / PR: Updated `run-signalshow.sh` to automatically compile missing classes and committed as "Add automatic compilation to run-signalshow.sh script" (commit b996cd6).

---

## Active Bugs

- ID: BUG-002
- Title: Cross-correlation notation inconsistency with Roger Easton's textbook
- Status: resolved
- Reported by: Roger Easton Jr
- Date: 2024-12-03
- Environment: All platforms, all versions
- Description: The cross-correlation implementation followed the Wikipedia/Wolfram Alpha convention, but needed to be changed to match the notation used in Roger Easton's textbook. After a Zoom meeting on 2025-11-01, it was determined that the software was mathematically correct according to standard references, but used the opposite operand order from Roger's preferred notation. Both the binary operation (CorrelateOp) and the demo visualization were updated for consistency with the textbook.
- Steps to reproduce:
  1. Load two functions f1 and f2
  2. Compute cross-correlation using binary operation menu
  3. Compare with expected result from Roger's textbook notation
- Expected behavior: Cross-correlation should follow Roger Easton's textbook notation
- Actual behavior: Cross-correlation followed Wikipedia/Wolfram Alpha notation (opposite operand order)
- Logs / stacktrace: N/A
- Temporary workaround: None - required systematic code changes
- Notes / PR: Investigation history: Initially attempted fix in CombineOpsRule.java (reverted). Then swapped inputs in ConvolveDemoSetup.java for correlation demo. After Zoom meeting with Roger on 2025-11-01, determined that coordinated changes were needed to both CorrelateOp.java (the operation) and the demo files. Fixed by swapping operands in CorrelateOp.create() method and removing the input swap in ConvolveDemoSetup.java. This ensures consistency between the binary operation and the demo visualization while matching Roger's textbook notation. Date resolved: 2025-11-01

---

- ID: BUG-003
- Title: 2D chirp function default alpha parameter is incorrect
- Status: resolved
- Reported by: Roger Easton Jr
- Date: 2024-12-03
- Environment: All platforms, all versions
- Description: The default value for the alpha parameter in the 2D chirp function (and potentially other functions) is incorrect. The default should be the square root of the number of pixels to properly display the aliasing pattern. This issue had two parts: (1) the base default was 32 instead of 16, and (2) polar coordinate functions f(r)f(theta) were calculating width based on radial indices length (128) instead of full dimension (256).
- Steps to reproduce:
  1. Create a 2D chirp function using default parameters
  2. For polar coordinates: Create 2D complex chirp from menu, then select "Real and Imaginary Parts" and choose f(r)f(theta)
  3. Observe the alpha parameter value
- Expected behavior: Function should appear aliased with default alpha = sqrt(number of pixels) = sqrt(256) = 16 for all coordinate systems
- Actual behavior: (1) Initially showed default alpha = 32; (2) After first fix, polar coordinates showed alpha = 11.314 = sqrt(128)
- Logs / stacktrace: N/A
- Temporary workaround: Manually set alpha to sqrt(number of pixels)
- Notes / PR:
  - Part 1 fixed 2025-10-26: Changed default alpha from 32 to 16 in ChirpFunctionTerm1D.java and SineChirpFunctionTerm1D.java. Modified both param_defaults array and widthSpinnerModel.
  - Part 2 fixed 2025-11-05: For polar coordinate functions f(r)f(theta), radial indices only go from 0 to dimension/2 (128 for 256x256), but width calculation should still be based on full dimension (256). Added setDefaultWidthDimension() method to EditAnalyticFunctionTermPanel, EditAnalyticFunctionTerm1DPanel, and CreateAnalyticSubTerm1DPanel. Modified CreateFunctionTerm2DPolarPanel.setIndices() to call setDefaultWidthDimension(dimension) after setIndices(radialIndices). Added hasExplicitWidthDimension flag to EditAnalyticFunctionTerm1DPanel to prevent setDefaultWidth(true) from overriding the explicit dimension with indices.length. This ensures all polar coordinate functions (not just chirps) get correct default width parameter.
  - Date resolved: 2025-11-05

---

- ID: BUG-005
- Title: Real and imaginary parts not normalized to same scale in 2D export
- Status: resolved
- Reported by: Roger Easton Jr
- Date: 2024-12-03
- Environment: All platforms, all versions
- Description: When exporting 2D complex data, the real part and imaginary part should be normalized to the same range of gray values, but currently they are not.
- Steps to reproduce:
  1. Create a complex 2D function
  2. Export the data
  3. Check normalization of real and imaginary parts
- Expected behavior: Both real and imaginary parts should be normalized to the same scale/range
- Actual behavior: Real and imaginary parts use different normalization scales
- Logs / stacktrace: N/A
- Temporary workaround: Manually normalize after export
- Notes / PR: Fixed by adding shared normalization support. Modified ImageWriter.java to add overloaded writeImage() method that accepts explicit min/max values, and added calculateSharedMinMax() method. Modified SaveFunction2DDialog.java to detect when both real and imaginary parts are being exported and use shared min/max for normalization. Date resolved: 2025-10-26

---

- ID: BUG-006
- Title: Two-term editing corrupts arithmetic symbols, thumbnails and parameters
- Status: resolved
- Reported by: julietfiss
- Date: 2025-01-16; reproduced and resolved 2026-10-12
- Environment: reproduced on macOS arm64, JDK 25, 421-test audit build
- Description: Removed 2D term editors kept receiving shared events. Initializing a new editor could replace the selected arithmetic symbol with an image and overwrite another term's parameters. The historical cache explanation was unconfirmed and is superseded by this reproduction.
- Steps to reproduce: Polar Rectangle (full width 64) → Add → Cartesian Gaussian; select and edit the earlier term.
- Expected behavior: The symbol, each term's parameters/thumbnails and combined samples remain consistent.
- Actual behavior before fix: The plus slot became an image; rectangle width reset; selecting the rectangle showed the Gaussian thumbnail; the equation could contain two rectangles.
- Fix: Scope events to the active term editor, publish only after initialization, and guard calculator updates by slot type. Preserve entered polar width on image dimension changes.
- Verification: Five Swing workflows pass (four failed before); full 426-test package passes. Native replay including independent edits and Plot/Edit preserves the expression; all 65,536 saved real samples match an independent oracle within 2.23e-16, imaginary samples remain zero. Windows untested.
- Evidence: [two-term audit](docs/audit/evidence/2026-10-12-two-term.md).

---

- ID: BUG-007
- Title: ArrayMath.subtractMean() skips index 0 (off-by-one bug)
- Status: resolved
- Reported by: copilot (discovered during nuthatch-desktop port)
- Date: 2026-02-12
- Environment: All platforms, all Java versions
- Description: `ArrayMath.subtractMean()` has a loop that starts at `i = 1` instead of `i = 0`, so `subtracted[0]` is always 0.0 instead of `array[0] - mean`. The mean is computed correctly from all elements (including index 0), but the subtraction is not applied to the first element. This means SubtractMeanOp produces incorrect output at index 0 and the result does not truly have zero mean.
- Steps to reproduce:
  1. Create any signal (e.g., a ramp [2, 4, 6, 8])
  2. Apply SubtractMean operation
  3. Inspect output[0]
- Expected behavior: output[0] = array[0] - mean = 2 - 5 = -3, and the output sum should be 0
- Actual behavior: output[0] = 0.0 (Java zero-initialized array default), output sum = mean (nonzero)
- Logs / stacktrace: N/A — silent data corruption, no error thrown
- Temporary workaround: None
- Notes / PR: Found in `signals/ArrayMath.java`, method `subtractMean(double[])`. Fixed by changing `for (int i = 1; ...)` to `for (int i = 0; ...)` in `src/main/java/signals/operation/ArrayMath.java`. Added regression test `arrayMathSubtractMeanAllIndices()` in `src/test/java/signals/operation/UnaryOperations1DTest.java` to verify index 0 behavior and zero-sum output. The nuthatch-desktop (JavaScript) port already has the correct implementation starting at index 0. This bug affects both 1D and 2D signals since `SubtractMeanOp.create()` calls `ArrayMath.subtractMean()` independently on both the real and imaginary arrays. Date resolved: 2026-02-22.

---

- ID: BUG-008
- Title: Histogram.PDF() skips bin 0 (off-by-one bug)
- Status: resolved
- Reported by: copilot
- Date: 2026-02-22
- Environment: All platforms, all Java versions
- Description: `Histogram.PDF()` computes histogram counts correctly but fills `pdf[]` starting at `i = 1`, leaving `pdf[0]` at its default `0.0` even when bin 0 has data.
- Steps to reproduce:
  1. Use input values that populate bin 0 (e.g., `[0, 0, 1, 1]` with `numBins=2`, `min=0`, `max=2`)
  2. Call `Histogram.PDF(...)`
  3. Inspect `pdf[0]`
- Expected behavior: `pdf[0]` should equal `histogram[0] / input.length`.
- Actual behavior: `pdf[0]` is always `0.0` unless bin 0 truly has no samples.
- Logs / stacktrace: N/A — silent numerical error
- Temporary workaround: None
- Notes / PR: Fixed in `src/main/java/signals/operation/Histogram.java` by changing loop start from `i = 1` to `i = 0`. Added regression test `histogramPdfIncludesFirstBin()` in `src/test/java/signals/operation/UnaryOperations1DTest.java`. Date resolved: 2026-02-22.

---

- ID: BUG-009
- Title: ArrayMath.reverse2D() leaves first row/column zeroed
- Status: resolved
- Reported by: copilot
- Date: 2026-02-22
- Environment: All platforms, all Java versions
- Description: `ArrayMath.reverse2D()` starts reversal loops at index `1` in both direction branches, but unlike 1D reverse it does not explicitly preserve the first coordinate. This leaves the first column (x-direction reverse) or first row (y-direction reverse) at default zeros instead of copying original values.
- Steps to reproduce:
  1. Create a small nonzero 2D array with nonzero first row/column values
  2. Call `ArrayMath.reverse2D(input, xDim, yDim, true)` and `ArrayMath.reverse2D(input, xDim, yDim, false)`
  3. Inspect output first column / first row
- Expected behavior: First column (x reverse) and first row (y reverse) should be preserved, matching 1D reverse semantics for index 0.
- Actual behavior: First column / first row values become 0.0.
- Logs / stacktrace: N/A — silent data corruption
- Temporary workaround: None
- Notes / PR: Fixed in `src/main/java/signals/operation/ArrayMath.java` by explicitly copying preserved edge values (`output[j][0]` for x-reverse, `output[0][i]` for y-reverse). Added regression tests `arrayMathReverse2DXPreservesFirstColumn()` and `arrayMathReverse2DYPreservesFirstRow()` in `src/test/java/signals/operation/UnaryOperations1DTest.java`. Date resolved: 2026-02-22.


---

- ID: BUG-010
- Title: Rotated images break subsequent arithmetic and export
- Status: resolved
- Date: 2026-10-12
- Environment: Native macOS/JDK 25; production regression covers square and rectangular 2D images.
- Steps: Create a 256×256 image, Rotate it, then multiply by another 256×256 image.
- Actual behavior: AWT array-bounds exception, stale thumbnail, export dialog fails to open.
- Correction: `ImageDisplayMath.image2Data` now returns exactly the raster samples, removing the spurious extra element. Four regressions fail before and pass after; full 402-test package and native Roger export pass.
- Evidence: [Roger workflow](docs/audit/evidence/2026-10-12-roger-rotation.md).

---

- ID: BUG-011
- Title: Duplicated operation systems share editable parameters
- Status: resolved
- Date: 2026-10-12
- Steps: Duplicate a Threshold chain, change one copy's cutoff from 0.5 to 0.75, select the other copy.
- Expected: Each copy retains its own operation settings while linked source functions stay linked.
- Actual behavior: Both copies show 0.75. Both 1D and 2D clone methods share the operation list and rule.
- Evidence: [Native reproduction](docs/audit/evidence/2026-10-12-roger-rotation.md).
- Correction: Operation settings and ParameterBlock are copied; each clone owns its operation list, matching rule and input list, retaining linked producers. Four before/after regressions and native independent edits pass.
- Verification: [408-test package and native checks](docs/audit/evidence/2026-10-12-copy-layout.md).

---

- ID: BUG-012
- Title: Wide operation parameter row hides documentation in a smaller window
- Status: resolved
- Date: 2026-10-12
- Steps: Select Threshold in a 2D chain and resize to about 1153×742 logical points.
- Actual behavior: The long parameter row consumes the right-column width; operation documentation disappears. Previews and Threshold fields are visible after the earlier collapse fix.
- Expected: Keep parameters, previews, selector and operation documentation usable at normal desktop sizes.
- Evidence: [Native reproduction](docs/audit/evidence/2026-10-12-roger-rotation.md).
- Correction: Existing parameter descriptions and groups now stack above the scrollable previews. Two before/after Swing checks and native Threshold/Rotate controls/help at the smaller size pass.
- Verification: [408-test package and native checks](docs/audit/evidence/2026-10-12-copy-layout.md).

---

- ID: BUG-013
- Title: Normal complex-data files fail to reopen or lose their name
- Status: resolved
- Date: 2026-10-12
- Environment: Native macOS/JDK 25; production 1D/2D regressions.
- Reproduction: Save the built-in complex chirp and load its native .txt file: InputMismatchException; multiword names are parsed as numeric samples. Operation outputs also write an empty descriptor.
- Correction: Read the complete name line, preserve display names and restore loaded descriptors. Five before/after regressions and native save/load/resave pass.
- Evidence: [Persistence and insertion batch](docs/audit/evidence/2026-10-12-complex-insertion.md).

---

- ID: BUG-014
- Title: Adding an operation can make a chain its own input
- Status: resolved
- Date: 2026-10-12
- Environment: Native macOS/JDK 25; production 1D/2D regressions.
- Reproduction: Create Threshold(image), select its closing parenthesis and add a unary operation. The default source becomes the current chain; updates/export cause StackOverflowError.
- Correction: Pass the current owner to both calculators and filter owner/downstream dependencies from the shared input library. Eight before/after regressions and native insertion/operation/save pass.
- Evidence: [Persistence and insertion batch](docs/audit/evidence/2026-10-12-complex-insertion.md).

---

- ID: BUG-015
- Title: Profiles fails to open for ordinary rectangular images
- Status: resolved
- Reported by: Continuous Audit, native reproduction
- Date: 2026-10-12
- Environment: macOS arm64, JDK 25; 128×64 complex chirp
- Steps to reproduce: New 2D Complex Chirp → Width 128 → Height 64 → Profiles.
- Actual behavior before fix: ArrayIndexOutOfBoundsException; previous view remains displayed.
- Cause: ImageProfile.getYProfile interchanged x/y dimensions when locating the centered origin.
- Fix: Use each dimension for its own axis and preserve mathematical intercepts in profile labels.
- Verification: Four of eight focused fixtures failed before; all pass after. Full 434-test package passes. Native horizontal/diagonal complex profiles export and match the source exactly; all four channels work.
- Evidence: [Profiles audit](docs/audit/evidence/2026-10-12-profiles.md).

---

- ID: BUG-016
- Title: Histogram clips its baseline/last bar and can hide a nonzero imaginary channel
- Status: resolved
- Date: 2026-10-12
- Reproduction: Open Histogram for the ordinary rectangular complex chirp; horizontal labels and the last bar are clipped. A separate nonnegative imaginary channel containing zero is omitted.
- Correction: Fit complete bins and the zero baseline with label space; display sample-value ticks; identify channel presence from any nonzero sample.
- Verification: Two failures reproduced before; three focused checks and full 437-test package pass. Native 30/40-bin layouts are readable and update through the real input field.
- Evidence: [Histogram audit](docs/audit/evidence/2026-10-12-histogram.md).

---

- ID: BUG-017
- Title: Edited linked operations continuously regenerate unchanged outputs
- Status: resolved
- Date: 2026-10-12
- Reproduction: Edit a source feeding Plus → Threshold → Real, then read the result three times. Both 1D and 2D run 27 additions and 9 threshold passes instead of one each.
- Cause: Cached input IDs were never refreshed after recomputing an edited source; dirty checks also read each producer twice.
- Correction: Remember current input IDs after computing a result and evaluate each input once per dirty check.
- Verification: Two before/after production regressions, 14 focused ownership/insertion checks and 439-test package pass. Native linked multiplication/Real updates and operand replacement match every saved sample exactly.
- Evidence: [Linked-source audit](docs/audit/evidence/2026-10-12-linked-sources.md).

---

- ID: BUG-018
- Title: Reopened operation shows a selected input but an empty input picker
- Status: resolved
- Date: 2026-10-12
- Reproduction: Create A × B, switch to another document, return to Edit System and click its already-selected final input. No input choices appear until selecting a different term first.
- Correction: Present the loaded selection after initialization using the existing event path. Two before/after component checks and full 441-test package pass; native picker appears immediately and operand replacement/Plot/save succeed.
- Evidence: [Native reproduction](docs/audit/evidence/2026-10-12-linked-sources.md).

- Verification: [Reopen audit](docs/audit/evidence/2026-10-12-operation-reopen.md).

---

- ID: BUG-019
- Title: Duplicated images open empty editors and share editable parameters with the original
- Status: resolved
- Date: 2026-10-12
- Native reproduction: Duplicate a complex chirp; the copy initially has an empty editor. Plot → Edit Real Part, then increment its amplitude to 1.1. The original also changes to 1.1, while the copy loses linked real/imaginary complex editing.
- Source findings: Function clone methods share both parts and reset FunctionType/new-editor state.
- Evidence: [Image duplication investigation](docs/audit/evidence/2026-10-12-duplicate-images.md).

- Correction: Deep-copy editable definitions and preserve complex type/existing editor state. Eight before/after regressions and full 449-test package pass; native copy/original edits and all saved complex samples verify independence.

---

- ID: BUG-020
- Title: Resizing one operation input crashes thumbnail drawing or silently truncates data
- Status: resolved
- Date: 2026-10-12
- Reproduction: Multiply two images, enlarge the first while the second remains 128×64; TimesOp indexes beyond the second buffer during thumbnail painting.
- Correction: Validate binary operand grids, propagate unavailable results and keep editor/result consumers safe until compatible inputs return. Six focused checks, full 455-test package and native mismatch/replacement recovery pass. Direct native dropdown restoration remains unverified because typing did not commit.
- Evidence: [Linked-source resize audit](docs/audit/evidence/2026-10-12-resize-linked.md).

---

- ID: BUG-021
- Title: Rectangle text equation formats half-width as full-width denominator
- Status: open — deferred behind ordinary usage
- Date:2026-10-12
- Evidence: Native full width16 produces the correct width16 samples but displays RECT[x/8]. [Cartesian composition](docs/audit/evidence/2026-10-12-cartesian-composition.md).
- Scope: Equation text only; no numeric or UI correction attempted in this ordinary-usage batch.

---

- ID: BUG-022
- Title: Function equation text omits subtraction and appends a digit to multiplication
- Status: resolved
- Date: 2026-10-13
- Reproduction: Compose ordinary image terms with Subtract/Multiply; plotted equation prints AB ×1 C for A−B×C.
- Correction: Restore the subtraction symbol and remove the stray1 from multiplication in the shared formatter.
- Verification: Independent equation/arithmetic probe, full457-test package and native plotted expression pass.
- Evidence: [Equation symbols](docs/audit/evidence/2026-10-13-equation.md).


---

- ID: BUG-023
- Title: Ordinary JPEG loading fails and rectangular image imports can throw or clip data
- Status: resolved
- Date: 2026-10-13
- Reproduction: Load Roger's JPEG on JDK 25; obsolete JAI decoder fails. Load 192×128 PNG/text or 160×96 BMP; undersized square padding throws or loses pixels.
- Correction: Use JDK ImageIO at the native Load Image boundary, preserve raw grayscale/red-channel values, and round padding up to the next power of two.
- Verification: Six focused import/operation cases, full 463-test package, native JPEG/TIFF loading and every TIFF/threshold pixel pass.
- Evidence: [Image import audit](docs/audit/evidence/2026-10-13-image-import.md).


---

- ID: BUG-024
- Title: Imported-image edits are ignored and image previews can show old parameters
- Status: resolved
- Date: 2026-10-13
- Reproduction: Load a same-sized image, edit amplitude/position/size/crop; output and linked threshold retain original pixels. Image replacement can leave the prior preview, and translation rescales clipped images.
- Correction: Restrict raw-data reuse to identity transforms, initialize image origin/size consistently, scale before clipping and refresh the selected image preview.
- Verification: Nine before-failing regressions, full 472-test package and native exported amplitude/translation/resize/crop and threshold pixels pass.
- Evidence: [Imported-image editing audit](docs/audit/evidence/2026-10-13-import-edit.md).


---

- ID: BUG-025
- Title: CSV and text image exports duplicate the filename extension
- Status: resolved
- Date: 2026-10-13
- Reproduction: File → Export Function as Data or Image produces `.csv.csv` and `.txt.txt` names for ordinary complex images.
- Correction: Shared format detection accepts dotted chooser values and bare suffixes returned by Utils.
- Verification: Before-failing filename regressions, full 491-test package and native CSV/text exports pass.
- Evidence: [Native exports](docs/audit/evidence/2026-10-13-exports.md).

---

- ID: BUG-026
- Title: Joint export of negative real and imaginary channels uses an incorrect scale
- Status: resolved
- Date: 2026-10-13
- Reproduction: Export real −2 and imaginary −1 together; imaginary PNG is gray127 instead of white255.
- Correction: Initialize shared extrema correctly for signed values.
- Verification: Negative/positive PNG/TIFF production exports, full 491-test package, native pixel and numeric-file verification pass.
- Evidence: [Native exports](docs/audit/evidence/2026-10-13-exports.md).


---

- ID: BUG-027
- Title: Convolution demonstrations keep animation timers after leaving or completion
- Status: resolved
- Date: 2026-10-13
- Reproduction: Play a convolution demo and select another document; the old timer remains queued. Reaching the final frame also leaves the repeating timer running.
- Correction: Connect AnimatedPane to the existing view-cleanup contract and stop its timer at completion.
- Verification: Four before-failing 1D/2D lifecycle tests, full 495-test package, native timer-queue before/after and replay checks pass. Full panel reclamation remains unverified.
- Evidence: [Demonstration audit](docs/audit/evidence/2026-10-13-demos.md).


---

- ID: BUG-028
- Title: Failed complex-data saves close the dialog and can disable native menus
- Status: resolved
- Date: 2026-10-13
- Reproduction: On macOS/JDK 25, save to a missing folder, dismiss the error, and save to a valid path. All menus become disabled while the editor remains usable. Reproduced after a clean launch.
- Correction: Propagate write errors to SaveComplexDialog, parent its error message to that dialog, retain it on failure, and close file resources on all exits.
- Verification: Native retry, cancellation, subsequent save/export/open and replacement checks pass; two 1D/2D failure/retry regressions and the full 497-test package pass. Windows remains untested.
- Evidence: [File dialog audit](docs/audit/evidence/2026-10-13-dialogs.md).


---

- ID: BUG-029
- Title: Enlarged Constant images become a finite patch of the original size
- Status: resolved
- Date: 2026-10-13
- Reproduction: Create an Image Constant at 256×256, use it in multiplication, then enlarge source images to 512 or 1024. The Constant fills only its original 256-square extent; linked products contain large incorrect zero regions.
- Correction: Generate the amplitude at every requested sample, independent of the old image-editor extent and origin, as required by the existing constant definition.
- Verification: Four before-failing Cartesian/magnitude-phase/origin resize regressions; full 503-test package; native 256/512/1024 chains and uncentered 512×256 constant verified sample by sample.
- Evidence: [Memory and ordinary-size audit](docs/audit/evidence/2026-10-13-memory.md).

---

- ID: BUG-030
- Title: Deleted thumbnails and closed complex-save dialogs retain document data
- Status: resolved within the identified paths
- Date: 2026-10-13
- Reproduction: Delete all native test documents after creation, edits and saves; a renderer and disposed save-dialog controls still lead to document/result data in a collected heap.
- Correction: Release removed thumbnail references and clear each disposed complex-save dialog's function reference.
- Verification: Before-failing renderer deletion regression, surviving-row check, native ownership paths gone, and full 503-test package. Batch retained heap decreased from 618.2 to 484.8 MiB; remaining native accessibility ownership is BUG-031.
- Evidence: [Memory ownership audit](docs/audit/evidence/2026-10-13-memory.md).

---

- ID: BUG-031
- Title: Native accessibility keeps obsolete Swing editor models reachable during the audit
- Status: resolved within the matched Constant/Cylinder native workflow
- Date: 2026-10-13
- Reproduction: After the bounded image workflow and deletion of all five documents, six model objects remain strongly reachable through JNI-local accessibility roots (operation buttons and dimension combo boxes). Collected heap remains 484.8 MiB after BUG-030 cleanup.
- Scope: macOS/JDK 25 with CUA accessibility interaction. Manual-use and Windows behavior unverified; do not generalize to all environments.
- Resolution: Retired editor ownership and preview/calculator cleanup verified in the matched native create/edit/save/delete workflow: zero remaining documents, zero strongly reachable large double arrays and 20.1 MiB collected heap. Other families, manual use and Windows remain unverified.
- Follow-up evidence: [Completed native memory check](docs/audit/evidence/2026-10-13-preview-memory-resumed.md).
- Evidence: [Memory ownership audit](docs/audit/evidence/2026-10-13-memory.md).


---

- ID: BUG-032
- Title: Convolution demonstrations show wrong values and stop before completing the output
- Status: resolved within the tested scope
- Date: 2026-10-13
- Reproduction: In 2D, convolve a 32×16 Constant amplitude 2 with itself using the default normalization. Playback ends at amplitude 2048 with one black output pixel. Ordinary complex Gaussian/reference animations also disagree with spatial sums in both 1D and 2D.
- Correction: Sample the moving filter/reference at the correct coordinates, conjugate correlation references, apply the existing normalization, complete every sample, and honor wrapping in the final calculation. Correct the imaginary overlay and source-origin display.
- Verification: Twenty-four before-failing calculation cases plus two display checks; full 529-test package. Native constant playback now stays at 2; a saved complex sine/rectangle correlation matches all 256 independent sample sums after editing/reopening.
- Scope: Frequency filtering/location demos and complex normalization semantics remain separate; no Windows claim.
- Evidence: [Demonstration calculations](docs/audit/evidence/2026-10-13-demo-calculations.md).


---

- ID: BUG-033
- Title: Uncentered frequency demos filter the wrong frequency bins
- Status: resolved within tested low/high-pass scope
- Date: 2026-10-13
- Reproduction: Create a real uncentered 32×16 Cosine with period 16; Gaussian low-pass width 3 introduces an imaginary oscillation ±0.123760. 1D filtering can also return a wrongly centered result.
- Correction: Sample the filter using signed FFT-bin coordinates and preserve the source origin in both demonstration dimensions.
- Verification: Independent harmonic-gain tests for Ideal/Gaussian low/high-pass, both origins and two widths; native cosine gains and imaginary display; full 539-test package.
- Evidence: [Frequency demonstration audit](docs/audit/evidence/2026-10-13-frequency.md).

---

- ID: BUG-034
- Title: DC-only selection produces a blank frequency reconstruction
- Status: resolved
- Date: 2026-10-13
- Reproduction: In Frequency Locations, select DC Component and deselect Low/Mid/High. A Constant amplitude 2 disappears.
- Correction: Keep DC and non-DC low-frequency contributions independent; retain the source origin in spatial previews.
- Verification: Both-origin band/DC component checks and native centered/uncentered Constant reconstructions; full 539-test package.
- Evidence: [Frequency demonstration audit](docs/audit/evidence/2026-10-13-frequency.md).

---

- ID: BUG-035
- Title: Uncentered RGB image previews use an invalid scale
- Status: resolved
- Date: 2026-10-13
- Reproduction: The uncentered Fourier/filter preview displays a largely white image with color bounds −1/−1.
- Correction: Enable RGB autoscaling independently of the origin, as for grayscale images.
- Verification: Three before-failing display-bound checks, native 0–1 frequency preview and uncentered DC color reconstruction; full 539-test package.
- Evidence: [Frequency demonstration audit](docs/audit/evidence/2026-10-13-frequency.md).

---

- ID: BUG-036
- Title: Frequency demonstration settings reset when switching documents
- Status: resolved within filtering and frequency-location scope
- Date: 2026-10-13
- Reproduction: Set Gaussian Band Pass amplitude .7, center 4, separation 12 and width 8. Visit the source and return: it becomes Ideal Low Pass and the output changes. Frequency Locations also resets cutoff choices.
- Correction: Store compact settings on the document, restore them into fresh views using current source data, and independently copy settings during duplication.
- Verification: Six before-failing both-origin 1D/2D EDT cases, nine native 2D stages including source edits/duplication; full 559-test package passes.
- Scope: Other demonstration types, native 1D revisit and Windows require separate checks.
- Evidence: [Frequency settings audit](docs/audit/evidence/2026-10-13-demo-settings.md).

---

- ID: BUG-037
- Title: Sampling reconstruction omits negative frequencies and uses the wrong origin
- Status: resolved within the tested sampling workflows
- Date: 2026-10-13
- Reproduction: Uncentered cosine period16 sampled every4 pixels reconstructs with half its real amplitude and a false imaginary wave. A different global creation origin can also shift the result.
- Correction: Build the mask using signed FFT bins and the actual spectrum origin.
- Verification: Eight EDT cases, seven before-failing; focused28/full567 pass. Native default/edited complex reconstruction, origin/source edits and duplication verified.
- Evidence: [Sampling audit](docs/audit/evidence/2026-10-13-sampling.md).

---

- ID: BUG-038
- Title: Default sampling reconstruction returns zero
- Status: resolved within the tested sampling workflows
- Date: 2026-10-13
- Reproduction: Enable reconstruction at the initial sampling period1 before changing any fields; its gain is zero.
- Correction: Initialize reconstruction gain from the current sampling period.
- Verification: Eight EDT cases, seven before-failing; focused28/full567 pass. Native default/edited complex reconstruction, origin/source edits and duplication verified.
- Evidence: [Sampling audit](docs/audit/evidence/2026-10-13-sampling.md).

---

- ID: BUG-039
- Title: Sampling demonstration resets settings on document changes
- Status: resolved within the tested sampling workflows
- Date: 2026-10-13
- Reproduction: Change period, reconstruction width and channel; visit the source and return. The controls reset to defaults.
- Correction: Retain compact model settings, copy them independently on duplication and recompute fresh views from current input.
- Verification: Eight EDT cases, seven before-failing; focused28/full567 pass. Native default/edited complex reconstruction, origin/source edits and duplication verified.
- Evidence: [Sampling audit](docs/audit/evidence/2026-10-13-sampling.md).


---

- ID: BUG-040
- Title: Default rotation fails on rectangular images
- Status: resolved within the tested rectangular-image workflows
- Date: 2026-10-13
- Reproduction: Create a128×64 Gaussian and apply Rotate at its default90°. JAI throws a Crop exception, the result disappears and result export is disabled.
- Correction: Copy the rotated overlap into the original canvas and zero-fill uncovered pixels for both complex channels.
- Verification: Three before-failing ordinary cases, independent geometry and editable-chain regressions; focused22/full578 pass. Native90°/180° and30° nearest-neighbor chains, source edits and12 after-fix exports all pass.
- Evidence: [Rectangular rotation audit](docs/audit/evidence/2026-10-13-rotation.md).

---

- ID: BUG-041
- Title: Loaded and exported 2D samples open with empty editors
- Status: resolved within the tested sampled-image workflows
- Date: 2026-10-13
- Reproduction: Load a saved image or Export Result as Data; its first real/imaginary editor has no Data term or editing controls despite populated pixels.
- Correction: Mark populated2D factory results as existing and use the toolbar's normal content attachment path.
- Verification: Six before-failing first-opening EDT cases, focused23/full584 pass; native loading, both exported editors, gain edits, live chain and detached copy independently verified.
- Evidence: [Directional/reuse audit](docs/audit/evidence/2026-10-13-directional-reuse.md).

---

- ID: BUG-042
- Title: Corner-origin polar images misalign angular and radial factors
- Status: resolved within tested polar creation and arithmetic workflows
- Date: 2026-10-13
- Reproduction: Compose radial Gaussian and angular Cosine, uncheck Zero-Centered; the angular samples use a different row from the radius and the error reaches Divide/Minus results.
- Correction: Calculate each corner-origin angle at the same bottom-left pixel coordinate as radial and Cartesian generation.
- Verification: Five before-failing cases across normal square/wide/tall images and editable complex chains; focused171/full592 pass. Eleven native after-fix exports, both origins and phase edits, independently pass.
- Evidence: [Polar arithmetic audit](docs/audit/evidence/2026-10-13-polar.md).

---

- ID: BUG-043
- Title: Complex powers discard the input phase
- Status: resolved within ordinary nonzero power workflows
- Date: 2026-10-13
- Reproduction: Create a radial complex exponential, apply Exponent2; the result becomes constant real magnitude squared. Fractional/complex powers and downstream reciprocals are also wrong.
- Correction: Include input phase in the complex logarithm used by exponentiation; preserve the separate magnitude-logarithm/cepstrum behavior.
- Verification: All14 new1D/2D cases fail before/pass after; focused56/full606 pass. Nine native after-fix source/power/reciprocal exports independently pass.
- Evidence: [Power and reciprocal audit](docs/audit/evidence/2026-10-13-power.md).


---

- ID: BUG-044
- Title: Dots in folder names redirect saves and collapse distinct output names
- Status: resolved within verified save and export path handling
- Reported by: Codex during authorized release smoke testing
- Date: 2026-10-13
- Environment: macOS arm64, JDK25, packaged1.2.5 candidate
- Description: Saving `gaussian` and `intensity` under `/private/tmp/signalshow-1.2.5-home/` wrote both to `/private/tmp/signalshow-1.2.txt`; the second save replaced the first. The helper treated a dot in the directory as the filename extension.
- Expected behavior: Preserve the selected directory and distinct basenames, then apply the requested output suffix.
- Fix: Restrict extension detection/removal to the final filename after either path separator. The shared helper serves complex saves, component/image exports and image-format replacement.
- Verification: All four regression path cases fail before the fix;18 focused filename, image-export and complex-data checks pass afterward. Windows-style strings are unit checks, not a native Windows acceptance pass. Full release suite610 passed. Native bundled-runtime retest created two distinct files in the requested dotted directory; all131,072 saved complex samples match independent Gaussian and intensity formulas. The unintended prior output remained byte-identical. See docs/audit/evidence/2026-10-13-release.md.


---

- ID: BUG-045
- Title: TIFF and BMP exports keep output files locked on Windows
- Status: resolved; Mac and Windows release CI verified
- Reported by: GitHub Windows regression job during1.2.5 release
- Date: 2026-10-13
- Environment: Windows GitHub runner, Temurin25.0.4
- Description: Three existing workflow cases could not remove exported TIFF files during cleanup. JAI FileStore owns an output stream until its returned rendered operation is disposed; the application discarded that operation without disposing it. BMP uses the same path.
- Fix: Dispose the completed FileStore operation after TIFF/BMP encoding, preserving the existing codecs and normalization.
- Verification: Add repeated ordinary export→rename→pixel-readback→delete checks for both formats. Three before-failing Windows TIFF cleanup cases now pass. Focused16 and full612 local tests pass; the corrected Mac and Windows CI jobs pass all612 tests and final-installer payload inspection. Windows interactive usage remains deferred. See docs/audit/evidence/2026-10-13-publication.md.


- ID: BUG-046
- Title: Vertical image reversal shifts the coordinate origin by two pixels
- Status: resolved; automated mathematical verification passed
- Reported by: source-led mathematical audit
- Date: 2026-10-14
- Environment: macOS arm64, JDK 25, headless production operation classes
- Description: Reverse Y negated top-to-bottom array row indices rather than upward physical y coordinates. A point at y=0 moved to y=-2 (cyclically), and an entire normal image was shifted after reflection. Both channels and both origin modes were affected. Earlier usage evidence verified the array rule, not its mathematical meaning.
- Fix: Reverse in the existing upward-y array representation and restore image row order afterward. Reverse X remains unchanged.
- Verification: Eight independent rectangular-coordinate and origin cases failed before the change. All 32 new coordinate/spectral checks pass, including fixed origins and agreement with two unitary Fourier transforms. The complete 664-test package passes after correcting the old top-row reversal expectation. See docs/audit/evidence/2026-10-14-math.md for scope.


- ID: BUG-047
- Title: Hologram encoding corrupts its source and uses incorrect phase/error quantization
- Status: resolved; scoped automated production checks pass
- Date: 2026-10-14
- Description: Encoding overwrites the source magnitude/phase arrays. A normal authored +pi phase selects an out-of-range column and crashes; seven steps are used for eight periodic phase columns, and error diffusion loses the complex phase error. The duplicate Phase Detour encoder shares the math defects.
- Fix: One read-only shared encoder with eight wrapped phase bins, bounded aperture heights and actual complex residual feedback. Both operations use it.
- Verification: 12 of 14 final cases fail on original code (including two exceptions); all 14 pass after correction. Optical first-order and enumerated-quantizer references are independent; a separate current Chirplet comparison agrees on 65,536 binary pixels. No native acceptance claimed. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-048
- Title: Cepstrum reverses the imaginary result for complex inputs
- Status: resolved; automated 1D/2D production and chain checks pass
- Date: 2026-10-14
- Description: The second transform was forward instead of inverse. Normal asymmetric complex signals/images returned a conjugated magnitude cepstrum; inverse chains consequently reconstructed the wrong spectrum. Real-only examples could hide the error.
- Fix: Use the standard inverse transform after the log-magnitude spectrum. Express inverse mode consistently as IFFT(exp(FFT(input))); correct the help's unsupported phase-unwrapping claim. Existing zero-bin handling remains.
- Verification: 12 forward/chain cases fail before the fix; all 28 kernel cases and 16 transform regressions pass. Direct DFT sums independently check directions, scales and both origins. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-049
- Title: Editing the Poisson noise Seed field breaks subsequent generation
- Status: resolved; actual 1D/2D editor regressions pass
- Date: 2026-10-14
- Description: The Poisson type model inherited a decimal type for its Seed field. Typing an ordinary integer stored Double, and generation threw ClassCastException when reading Integer.
- Fix: Declare the two Poisson parameter types explicitly as Double and Integer. The 2D wrapper inherits the correction.
- Verification: Five original-code editor cases throw; all 37 noise distribution/editor cases and 11 copy/histogram regressions pass after correction. Two seed edits, complex Intensity chains and copies are checked. Headless Swing evidence only. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-050
- Title: Polar Delta and Delta Pair images place impulses at unrelated coordinates
- Status: resolved; ordinary 1D and complex polar-image checks pass
- Date: 2026-10-14
- Description: All three impulse generators treated centers as array offsets even when polar creation supplied nonuniform radii/angles. Radius 5 could select radius sqrt(8), and an angular impulse could become one unrelated pixel.
- Fix: Evaluate every supplied physical coordinate against the requested impulse locations; retain the pair sign convention and discrete point-support definition.
- Verification: All 24 original polar cases fail; all 36 new coordinate/chain cases and 46 polar/1D regressions pass (82 total). Both origins and rectangular shapes covered. No native UI check claimed. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-051
- Title: Poisson Process produces too few events and incorrect spacing at normal rates
- Status: resolved; ordinary rate and complex image-chain checks pass
- Date: 2026-10-14
- Description: Integer Poisson waiting gaps plus one gave the wrong occupancy and adjacent-bin dependence. Rate 1 filled about 50% of samples instead of the correct 63.2%; rate 2 filled 66.5% instead of 86.5%.
- Fix: Directly sample independent unit-bin Poisson occupancy using probability 1-exp(-rate), retaining one amplitude per occupied sample and deterministic seeded generation. Old seed patterns necessarily change.
- Verification: Three of 12 original cases fail; all 12 pass after correction, including distribution/independence checks, rate edits in complex 2D chains, copying, and separate random-phase images. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-052
- Title: Rectangular and E apertures fill an extra border outside their requested bounds
- Status: resolved; independent complex image geometry and chain checks pass
- Date: 2026-10-14
- Description: The rectangle helper filled its expanded search bounding box without a membership check. Normal half-width 8 / half-height 5 produced 247 pixels instead of 187, with further asymmetry at fractional centers. The E generator shares this helper.
- Fix: Include only pixel centers within the requested half-extents using ceiling/floor bounds. Preserve the established half-extent convention and document it in the two help pages.
- Verification: Eight original rectangle/E cases fail. All 16 new aperture cases and 12 existing generator regressions pass; both rectangular orientations/origins, both complex channels, fractional center edits and Intensity chains covered. Multiarm and annular multiarm independent checks also pass. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-053
- Title: Division uses addition precedence in mixed calculator expressions
- Status: resolved; independent 1D/2D complex expression checks pass
- Date: 2026-10-14
- Description: DivideOp declared addition/subtraction priority. The actual calculator consequently evaluated A+B/C as (A+B)/C and A/B*C as A/(B*C), producing substantial wrong answers with ordinary inputs. Earlier grouped tests supplied their own correct priority tokens and missed this metadata error.
- Fix: Give division multiplication/division priority, as documented by CombineOpsRule and used by Chirplet.
- Verification: 12 of 40 expression cases fail on original metadata; all 40 pass after correction. Tests use actual default operation metadata, independent polar complex arithmetic, grouping, left associativity and linked Intensity in 1D/2D with both origins. Another 16 operation-selection/complex regressions pass. See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-054
- Title: Moving scaled 1D data off the viewport squeezes the whole signal into view
- Status: resolved; ordinary sampled complex signal checks pass
- Date: 2026-10-14
- Description: Scale-and-zero-pad clipped the placement bounds before resizing. Normal center edits consequently compressed all input samples into the remaining visible interval, and the exclusive right bound incorrectly discarded the last canvas sample.
- Fix: Resize to the authored width first, then copy only the visible part using an exclusive canvas-end bound. Existing crop mode and half-width convention remain unchanged.
- Verification: Four original scale/pad cases fail. All eight new 32/64-sample, both-origin, crop/pad cases pass with independent ramp interpolation and opposite channel shifts, width edits, amplitudes and Intensity. Seven persistence and 16 coordinate regressions also pass (31 total). See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-055
- Title: Bar Chart always enlarges its 128-pixel resource and loses higher-resolution detail
- Status: resolved; resource pixel and complex chain checks pass
- Date: 2026-10-14
- Description: The resolution selector had a three-argument signature that did not override the two-argument production resize method. Normal 256/512 creations consequently enlarged the 128 image instead of using the supplied detailed chart; the unreachable old path also bypassed sample normalization.
- Fix: Override the actual resize method, select the supplied resource using the existing size rule, refresh the cached image when selection changes, and use the shared normalized loader.
- Verification: Four original 256/512 cases fail against independent PNG decoding. All 30 sampled-image cases pass after correction: nonconstant rectangular scaling/placement, eight packaged images, phase images in magnitude/phase chains, resolution edits, amplitudes and Intensity. Another 165 creation/import-edit regressions pass (195 total). See docs/audit/evidence/2026-10-14-math-continuation.md.


- ID: BUG-056
- Title: Clear disconnects rebuilt operation chains from the library
- Status: resolved; actual headless 1D/2D editing and reopening regressions pass
- Date: 2026-10-14
- Description: Clear replaced the editor's system with a new unlisted object. Rebuilding could show a working preview while the original library chain and its downstream results stayed empty.
- Fix: Clear and republish the expression on the existing system through the shared editor implementation.
- Verification: Both new cases fail before the fix; all 26 focused editing, insertion, reopening, lifecycle and duplication cases pass after. Real Swing actions and model publication are exercised without a JFrame. Native and Windows checks remain separate. See docs/audit/evidence/2026-10-14-calculator-continuation.md.


- ID: BUG-057
- Title: Parentheses change surrounding arithmetic in creation and operation chains
- Status: resolved; actual editor and independent 1D/2D expression checks pass
- Date: 2026-10-14
- Description: Closing a group popped operations outside the matching opening parenthesis. An ordinary image formula 2+(3*4)*5 returned 70 instead of 62; complex operation chains shared the error.
- Fix: Stop at the matching opening delimiter in both expression parsers and keep closing delimiters off the operator stack.
- Verification: Three actual editor cases fail before correction. All 128 focused tests pass after: grouping, nested unary operations, both channels/origins, copying, Intensity and reopening. Chirplet's current parser uses the same group boundary. See docs/audit/evidence/2026-10-14-calculator-continuation.md.


- ID: BUG-058
- Title: Inserting a unary operation before an existing chain loses or miscomputes the result
- Status: resolved; actual insertion and independent complex expression regressions pass
- Date: 2026-10-14
- Description: The calculator permits adjacent prefix operators such as Real Threshold(A). The parser evaluated the first operator before its operand arrived, returning no result or consuming an earlier operand in a larger expression.
- Fix: Retain pending prefix operators until their operand arrives, nesting right-to-left; preserve existing postfix behavior.
- Verification: 22 cases fail before correction, including six actual Real/Conjugate/Intensity insertion workflows. All 183 focused cases pass after, including Roger, copying, nested groups and explicit postfix compatibility checks. See docs/audit/evidence/2026-10-14-calculator-continuation.md.

Native follow-up for BUG-056–058 (October 14): all three fixes pass bounded Mac
creation/editing/export checks. Seven complex result files match independent
expectations, including after Clear/rebuild/reopen. See
[calculator native evidence](docs/audit/evidence/2026-10-14-calculator-native.md).
Windows remains unverified for this continuation.


- ID: BUG-059
- Title: Rectangular image edits corrupt the next image size and another dimension's origin
- Status: resolved; eight actual-control regressions, 1,130 full tests and native Mac creation/chain checks pass
- Date: 2026-10-14
- Description: Editing a 2D image to 128×64 made the next image 64×64; its origin stayed stale while the next 1D signal inherited the 2D origin edit. This prevents ordinary newly created images from combining at the intended shape.
- Fix: Write height to the 2D height preference, write image origin to the 2D origin preference, and read the height preference for the default image height.
- Verification: Eight cases fail before correction and pass afterward, covering both 2D representations/origins and 128×64/64×128, with unchanged 1D origin and correct complex addition chains. Native exports verify the correct 128×64 origin/size, mixed-representation sum and independent 1D origin. See docs/audit/evidence/2026-10-14-creation-defaults.md.


- ID: BUG-060
- Title: Complex division gives the wrong imaginary value at common zero crossings
- Status: resolved; six new 1D/2D chain cases and 44 focused regressions pass
- Date: 2026-10-14
- Description: The neighbor-derivative fallback used the denominator’s real derivative where the numerator’s was required. Scaling a complex sinusoid by 2+3i and dividing by the original yielded 2+2i at its zero, with incorrect downstream Intensity.
- Fix: Correct the imaginary numerator factor in the shared ArrayMath division helper; retain existing zero-denominator handling.
- Verification: All six original cases fail with imaginary 2 instead of 3. Both rectangular orientations/origins, source edits, linked Intensity and source preservation pass after correction. Independent algebra and NumPy confirm the removable limit; Chirplet’s separate regularized-zero convention is recorded. See docs/audit/evidence/2026-10-14-post-release.md.


- ID: BUG-061
- Title: Integer powers erase unit-magnitude complex samples at sufficiently negative phases
- Status: resolved; six new power-chain cases and 64 affected math regressions pass
- Date: 2026-10-14
- Description: The exponential helper treated imaginary phase below -700 as magnitude underflow when the real exponent was zero. Even (-1)^256 became zero instead of one; affected mask/image regions disappeared despite bounded input and output.
- Fix: Apply the existing underflow cutoff only to the real exponent. Phase rotates a complex value and does not reduce its magnitude.
- Verification: All six original-code cases fail. Powers 2, ±256 and ±512, axis/non-axis unit phasors, zero masks and linked Intensity pass in 1D/2D with both origins. Repeated multiplication provides an independent oracle; NumPy and Chirplet CPU powers confirm the nonzero cases. Existing complex arithmetic and shared cepstrum callers pass. See docs/audit/evidence/2026-10-14-post-release.md.


- ID: BUG-062
- Title: Negative images lose contrast and their histograms use an incorrect upper bound
- Status: resolved; eight new view cases and 44 display/editor regressions pass
- Date: 2026-10-14
- Description: Image and plot extrema started their maximum at Double.MIN_VALUE (a positive number). An ordinary Offset result spanning -7 to -3 was rendered only from grayscale 0 to 145, and all-negative histograms extended to zero instead of the observed maximum.
- Fix: Initialize the two display maxima to negative infinity. Explicit zero baselines for histogram counts remain controlled separately.
- Verification: Eight cases fail before correction. Actual ImageDisplayPanel channel switches, edits, all rendered pixels, range fields, histogram bins/counts and line-plot extrema pass afterward for both rectangular orientations/origins. Existing histogram baseline, preview layout and operation editor regressions pass. See docs/audit/evidence/2026-10-14-post-release.md.


- ID: BUG-063
- Title: Sampled polar profiles used array positions instead of physical radius/angle
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25, macOS arm64; production and headless Swing paths
- Steps to reproduce: Create a 128×64 or 64×128 polar image with a nonconstant imported Data radial/angular profile; use ordinary crop or scale-and-zero-pad settings, edit amplitude/center/width, and chain Scale → Intensity. Compare with the 1D profile and the combined preview.
- Expected behavior: Evaluate the profile at each physical radius/angle; equal radii agree, both complex channels survive, and all previews use the editor's coordinate domain.
- Actual behavior: DataFunctionTerm1D discarded the coordinate values and resized to the number of queried pixels/slice entries. Visible samples became zero or had the wrong value. The combined preview also used Cartesian ranges for radial/angular plots.
- Notes / PR: Supply the existing 1D editor domain explicitly for cropped profiles, interpolate at actual coordinates, and align the combined preview domains. Sixteen original math cases and four preview cases fail before their fixes. All 174 affected checks pass, plus 408 compiled-Java comparisons with NumPy. Source preservation, parameter edits, caches, both origins/shapes and editor reopening checked; native import/input and Windows remain separate.


- ID: BUG-064
- Title: Duplicating sampled profiles reset scaling mode and changed the image
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25; ordinary 1D, Cartesian 2D and polar 2D duplication
- Steps to reproduce: Load a nonconstant Data profile, choose scale-and-zero-pad, set ordinary center/width values, then duplicate the function. Edit the duplicate and reuse it in Intensity.
- Expected behavior: The duplicate initially has identical samples and retains the mode and source label; later edits and source samples are independent.
- Actual behavior: The factory recreated the term from its parameter block but lost the mode stored outside that block. The copy reverted to crop, immediately changing the image. Its file descriptor was also lost.
- Notes / PR: DataFunctionTerm1D now carries mode/descriptor through its factory method; FunctionCopy continues cloning sample ownership. Twelve original-code cases fail; all 54 affected tests pass after the fix. Both representations/origins, linked Intensity, cache invalidation, source-array ownership and later mode edits checked. Native Duplicate interaction remains separate.


- ID: BUG-065
- Title: Floating-point grayscale TIFF import truncated pixel values to integers
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25, ImageIO grayscale TIFF import
- Steps to reproduce: Import a 128×64 or 64×128 floating-point grayscale TIFF with ordinary signed/fractional values; apply Real → Threshold at 0.5.
- Expected behavior: Preserve decoded pixel values and padding before applying the threshold.
- Actual behavior: The importer requested an integer sample buffer, so values such as -0.5 and 0.75 became zero. Threshold then gave wrong results.
- Notes / PR: Read grayscale samples as doubles and pad without integer conversion. Both original fractional cases fail; all 64 affected import/edit/open/export/math tests pass after correction. Added 16-bit PNG/TIFF regression coverage also passes. Color imports retain their established 8-bit red-channel conversion; native file selection and Windows remain separate.


- ID: BUG-066
- Title: Profiles cut marker was displaced on wide corner-origin images
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25; actual Swing Profiles view, 128×64 corner-origin image
- Steps to reproduce: Open Profiles and select y = 0 or an offset/diagonal y cut on a wide image with a corner origin.
- Expected behavior: The marker passes through the image pixels used for the plotted profile.
- Actual behavior: A padding offset was applied twice. The horizontal marker was 100 pixels above its selected row in the 200-pixel preview, although the profile samples were correct.
- Notes / PR: Remove the extra offset for bottom-aligned corner-origin images. One of four new overlay cases fails before correction. All 23 affected checks pass, including strengthened actual channel-data assertions and real parameter-field edits for wide/tall shapes and both origins. Native Mac interaction and Windows remain separate.


- ID: BUG-067
- Title: Image cursor reused stale samples and failed after ordinary image growth
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25; actual enlarged image overview, channels, display options and cursor controls
- Steps to reproduce: Inspect a pixel, switch channels or select Squared/Logarithm/Unwrap, edit the operation result, or display a larger image in the same overview and inspect again.
- Expected behavior: Cursor values match the current displayed samples; ordinary size changes remain usable.
- Actual behavior: A separate cached sample array survived image and option changes. Squared magnitude showed 25.361 but reported 5.036. Increasing the image dimensions caused ArrayIndexOutOfBoundsException by indexing the previous smaller buffer.
- Notes / PR: Remove the redundant cursor cache and read the image graphic's current sample array. Sixteen original-code value cases fail and four isolated resize cases throw. All 43 affected checks pass after correction. Actual overview thumbnail events, cursor buttons, option toggles, linked Scale edits, resize refresh and both rectangular shapes/origins tested. This is headless Swing evidence, not a claim of a native process crash or Windows acceptance.


- ID: BUG-068
- Title: Phase Detour reinterpreted corner-origin objects as centered images
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25; rectangular Phase Detour Hologram, both origins and all existing options
- Steps to reproduce: Create an impulse at (0,0), or an ordinary asymmetric object, with a corner origin and apply Phase Detour. Compare its encoded transform with the physical source coordinates.
- Expected behavior: Preserve source coordinates before forming the centered hologram. The transform of an origin impulse is constant.
- Actual behavior: A centered intermediate was assigned to unchanged corner-origin samples, shifting the interpreted object by half its width and height. The origin impulse acquired alternating phase instead of a constant spectrum.
- Notes / PR: Reorder corner-origin amplitude and generated phase together before assigning the centered intermediate. Six original-code cases fail. All 68 affected tests pass, including both shapes/origins, existing random-phase seed, diffusion and aperture widths. An independent NumPy replay matches 262,144 binary pixels across 32 combinations. Java's inverse-transform, signed-real amplitude, fixed random seed and centered output contracts remain unchanged; native/Windows checks and full Chirplet parity remain separate.


- ID: BUG-069
- Title: Returning to a function's Histogram left another document's view visible
- Status: resolved
- Reported by: Continuous Audit
- Date: 2026-10-14
- Environment: Java 25; actual function toolbar saved-view dispatch and histogram components
- Steps to reproduce: Open Histogram on a function, select another document, then return to the first function.
- Expected behavior: Restore the first function's Histogram and select its toolbar button.
- Actual behavior: Histogram was saved as the function's current view but omitted from the function toolbar restoration paths. Returning did not replace the previous document's content.
- Notes / PR: The shared toolbar restores Plot/FFT/Histogram; function toolbars handle their own editing, Argand or Profiles views and delegate shared views. Twelve original-code cases fail. All 43 affected tests pass, including 1D and rectangular 2D, real/imaginary and magnitude/phase functions, both origins, actual histogram distributions and Plot/FFT dispatch regressions. Native document selection remains separate.


- ID: BUG-070
- Title: Ordinary editable controls lacked accessible names
- Status: resolved for the existing creation and parameter labels; broader accessibility remains unverified
- Reported by: Juliet / Continuous Audit
- Date: 2026-10-15
- Environment: Java 25 Swing accessibility; native Mac field-name and stepper check
- Steps to reproduce: Inspect Function Name and dimension controls, generator parameter text children and Threshold fields through their accessible contexts.
- Expected behavior: Assistive tools can identify the editable controls by their existing visible names.
- Actual behavior: Name/dimension labels were not associated with controls, operation fields relied on border titles, and numeric text children lacked names.
- Notes / PR: Associate existing labels and propagate parameter names to spinner text children, preserving label-to-spinner semantics. Ten original cases fail at missing names after their accessible edits/computations succeed. All 91 affected checks and the full 1,252-test package pass. Mac state exposes the names and native Increment updates Gaussian amplitude/expression. Native direct text replacement still fails with -10005; the missing labels do not fully explain that separate limitation. See docs/audit/evidence/2026-10-15-accessibility.md.

- ID: BUG-071
- Title: Center-anchored 1D unwrapping used the wrong adjacent phase change
- Status: fixed locally; source and synthetic phase checks, 2026-11-05
- A nonconstant phase slope changed to the left of the selected anchor. Subtract the wrapped increment at i, between samples i and i+1. Known continuous chirps verify all samples and the chosen anchor. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-072
- Title: Unwrapped images discarded phase on all four edges and could leave cut pixels at zero
- Status: fixed locally; source and synthetic phase checks, 2026-11-05
- Preserve the interior Goldstein solution. Assign the remaining rim and cut samples by local phase continuation. Smooth phase and measured complex phasors verified over entire rectangular images, including their edges. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-073
- Title: A later product with Zero erased an unrelated nonzero term
- Status: fixed locally; code-only regression checks, 2026-11-05
- Both operands are consumed, including when the right operand is a shared Zero. 1D/2D complex expressions and downstream Intensity retain the expected result. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-074
- Title: Odd-height sampled images landed one raster row too low
- Status: fixed locally; code-only regression checks, 2026-11-05
- Crop and scale-and-pad now convert the complete physical footprint to raster rows. A moved image stays centered when changing height from 8 to 9 or 17. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-075
- Title: An entirely off-screen 1D crop left a stray endpoint
- Status: fixed locally; code-only regression checks, 2026-11-05
- Intersect the crop with the signal extent. Both edges, partially visible crops and moving back are covered. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-076
- Title: Generated equations misdescribed apertures, impulse pairs, Bessel and squared sinc
- Status: fixed locally; code-only regression checks, 2026-11-05
- Corrected six generator equations and the separator for Cartesian/polar products; compared translated samples, support, signs and overlap with the expressions. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-077
- Title: Order-5 polar Bessel images could show false near-center pixels
- Status: fixed locally; code-only regression checks, 2026-11-05
- The angular value at (97,56) was −0.113 instead of effectively zero. Use a series or stable recurrence below the turning point; Java keeps the absolute argument. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-078
- Title: Bicubic rotation distorted interior peaks in complex images
- Status: fixed locally; code-only regression checks, 2026-11-05
- A JAI affine fast path missed a sample by 0.168 at unit scale. Reuse the same cubic coefficients with the general affine implementation. Java rotation axis, direction and conservative boundary clipping are unchanged. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-079
- Title: Complex files failed to reopen under comma-decimal regional settings
- Status: fixed locally; code-only regression checks, 2026-11-05
- Read the existing dot-decimal file format independently of the UI locale. Four French/German complex signal and image round trips pass. See docs/audit/evidence/2026-11-05-code-math.md.

- ID: BUG-080
- Title: Rebuilding arithmetic on sampled images overwrote the source samples
- Status: fixed locally; code-only regression checks, 2026-11-05
- Arithmetic now reuses only intermediate arrays it owns; calculation preserves both inputs even when the original image shares a term between channels. Six addition, subtraction and multiplication cases reproduced the damage. See docs/audit/evidence/2026-11-05-code-math.md.

## December 17–18 release audit

Fixed in the local source build. The links give inputs, checks and remaining limits.

| ID | Observed problem and fix | Evidence |
| --- | --- | --- |
| BUG-081 | Incomplete complex files could enter the library or fail without recovery. Validate the two channels and keep the editor usable after a read error. | [File workflows](docs/audit/evidence/2026-12-17-file-workflows.md) |
| BUG-082 | Exports could replace the wrong file, show inconsistent channel ranges or stop responding. Check final names, stage writes and move encoding off Swing. | [File workflows](docs/audit/evidence/2026-12-17-file-workflows.md), [Browse and responsiveness](docs/audit/evidence/2026-12-17-export-responsiveness.md) |
| BUG-083 | Every library selection forced garbage collection. Retain cache release and let the JVM schedule collection. | [Selection timing](docs/audit/evidence/2026-12-18-projects.md) |
| BUG-084 | Square Root and Power ½ disagreed on complex signals. Use the principal root for both and keep Componentwise Square Root available. | [Root checks](docs/audit/evidence/2026-12-17-principal-root.md) |
| BUG-085 | The two-sample axis could append tick labels until the heap filled. Require a positive step and forward progress. | [Small plots](docs/audit/evidence/2026-12-17-import-editors.md) |
| BUG-086 | Changing the origin could shrink an import to 2 × 2. Include its own dimensions in the pickers and label odd axes fully. | [Import editors](docs/audit/evidence/2026-12-17-import-editors.md) |
| BUG-087 | Renaming a signal left old labels in linked results and exports. Update the displayed name through the save path. | [Names](docs/audit/evidence/2026-12-17-import-editors.md) |
| BUG-088 | Non-power-of-two transforms could crash. Use Bluestein for each affected axis and reuse its plan. | [FFT checks](docs/audit/evidence/2026-12-17-arbitrary-fft.md) |
| BUG-089 | A centered 2 × 8 impulse produced the wrong sign. Use explicit index shifts for the chosen origin. | [FFT checks](docs/audit/evidence/2026-12-17-arbitrary-fft.md) |
| BUG-090 | Reverse displaced zero on centered odd axes. Reflect each coordinate about the chosen origin. | [Odd grids](docs/audit/evidence/2026-12-17-odd-grid-coordinates.md) |
| BUG-091 | Centered polar angles and radii used the wrong row on odd heights. Use the actual zero row. | [Odd grids](docs/audit/evidence/2026-12-17-odd-grid-coordinates.md) |
| BUG-092 | A small polar grid could exceed its radius buffer. Use the required extent for small and rectangular grids. | [Odd grids](docs/audit/evidence/2026-12-17-odd-grid-coordinates.md) |
| BUG-093 | A magnitude ceiling and intermediate overflow distorted reciprocals, quotients and powers. Scale the arithmetic and preserve exact axis cases. | [Numerical checks](docs/audit/evidence/2026-12-17-scaled-arithmetic.md) |
| BUG-094 | The Complement Filter stepper showed fractional orders that the model truncated. Edit whole orders. | [Order control](docs/audit/evidence/2026-12-17-complement-filter.md) |
| BUG-095 | High filter orders repeated work per pixel and could overflow the counter. Evaluate the geometric sum directly. | [Filter timing](docs/audit/evidence/2026-12-17-complement-filter.md) |
| BUG-096 | Repeated inputs could cause exponential revisits. A cleared reference could return null. Share the current evaluation and retain each valid read. | [Linked results](docs/audit/evidence/2026-12-18-linked-caches.md) |
| BUG-097 | Scaling a sampled profile dropped one sample at odd widths and all samples at width one. Keep the full displayed sample count. | [Profiles](docs/audit/evidence/2026-12-18-grid-controls.md) |
| BUG-098 | Rectangle and E handles moved to half their correct distance after changing grids. Use the same half-extents for editing and drawing. | [Handles](docs/audit/evidence/2026-12-18-grid-controls.md) |
| BUG-099 | Quarter turns could lose a border sample or give a small error at an exact pixel. Copy coincident samples directly. | [Rotation](docs/audit/evidence/2026-12-18-grid-controls.md) |
| BUG-100 | A selected demo offered inapplicable export commands. File actions now follow the selected item. The new Open shortcut also stays distinct from New 1D Mathematical System. | [Packaged menu checks](docs/audit/evidence/2026-12-18-projects.md) |
| BUG-101 | The seed spinner displayed a grouped integer without updating the calculation. Read the committed numeric value. | [Seed control](docs/audit/evidence/2026-12-18-seeded-signals.md) |
| BUG-102 | The Poisson editor showed rate zero while still drawing events at 0.1. Zero now clears the process. | [Rates](docs/audit/evidence/2026-12-18-seeded-signals.md) |
| BUG-103 | Resizing a centered Poisson signal shifted events relative to their coordinates. A new coordinate choice keeps the overlapping bins stable. | [Sampling](docs/audit/evidence/2026-12-18-seeded-signals.md) |
| BUG-104 | Calling setOrder on Bessel ignored integer edits or stored the wrong type. Store validated integers. Offer Signed Bessel alongside the original radial argument. | [Bessel](docs/audit/evidence/2026-12-18-bessel-hann.md) |
| BUG-105 | Division could estimate across two image rows, miss a vertical crossing or return a finite neighbor ratio at a pole. Limit the estimate to shared zeros on one axis. Offer a regularized choice for measurements. | [Division](docs/audit/evidence/2026-12-18-division-cepstrum.md) |
| BUG-106 | Cepstrum could overflow while taking a log, lose representable results on inverse or reverse phase. Use scaled calculations and a consistent floor, with separate Complex and Legacy magnitude choices. | [Cepstrum](docs/audit/evidence/2026-12-18-division-cepstrum.md) |
| BUG-107 | Hann help gave full width for a half-width and a negative model scale produced an empty window. Use the distance to either endpoint. | [Hann](docs/audit/evidence/2026-12-18-bessel-hann.md) |
| BUG-108 | A new calculation opened blank. Offer input and unary starting actions with keyboard access. | [First calculation](docs/audit/evidence/2026-12-18-first-calculation.md) |
| BUG-109 | Clearing a search could replace the selected operation and discard settings. Preserve the chosen operation. | [First calculation](docs/audit/evidence/2026-12-18-first-calculation.md) |
| BUG-110 | Tab could stay in the expression and anonymous controls hid their purpose. Restore traversal and name each action. | [First calculation](docs/audit/evidence/2026-12-18-first-calculation.md) |
| BUG-111 | The library clipped the last rows and scrolling published false edits. Measure rows at the available width and keep position changes separate. | [First calculation](docs/audit/evidence/2026-12-18-first-calculation.md) |
| BUG-112 | Rounding after adding a storage offset admitted samples just outside a rectangular aperture. Compare physical coordinates first. | [Apertures](docs/audit/evidence/2026-12-18-grid-options.md) |
| BUG-113 | Incompatible input sizes silently cleared the preview. Show both sizes and the alignment choice. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-114 | Previewing an operation duplicated an evaluated graph. Read the linked result once. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-115 | Export Result as Data could add another reference to a mutable source. Copy both channels and call the action Copy Result to Library. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-116 | An empty curve became a zero and invalid numbers could abort the editor. Report the sample position and allow a retry. | [Sample import](docs/audit/evidence/2026-12-18-sample-import.md) |
| BUG-117 | Truncated and oversized image files could pass the reader. Validate dimensions and the exact number of pixels. | [Sample import](docs/audit/evidence/2026-12-18-sample-import.md) |
| BUG-118 | Loading text or an image blocked the interface. Read in the background and offer cancellation. | [Sample import](docs/audit/evidence/2026-12-18-sample-import.md) |
| BUG-119 | Loading a new sample reset settings or left an old preview visible. Apply a completed read only to its current term and update the preview. | [Sample import](docs/audit/evidence/2026-12-18-sample-import.md) |
| BUG-120 | Convolution and correlation both looked like multiplication in the library. Label the operation and its alignment. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-121 | Data could open without its file loader. Open the matching editor on first selection. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-122 | A missing neighbor corrupted a known sample and extreme values overflowed during interpolation. Use only contributing samples and a stable weighted average. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-123 | Menus lost track of copied and directly added signals. Observe the library model on additions and removals. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-124 | After removing the last input, insertion tried to use a missing signal. Keep the result link and explain how to start again after clearing. | [Grids and library](docs/audit/evidence/2026-12-18-alignment-and-samples.md) |
| BUG-125 | Removing a parenthesis left a result that project saving rejected. Validate the whole expression before evaluating it and show the repair in the editor. | [Repair a calculation](docs/audit/evidence/2026-12-18-repair-calculations.md) |
| BUG-126 | After clearing a linked calculation, opening or painting the next editor could fail. Identify the missing input, preserve the link and allow replacement. | [Repair a link](docs/audit/evidence/2026-12-18-repair-calculations.md) |
| BUG-127 | An unmatched parenthesis still supplied samples to calculations and exports. Keep the channel editable and offer results only when both parts are complete. | [Source editor](docs/audit/evidence/2026-12-18-repair-source-signals.md) |
| BUG-128 | Switching from a lone parenthesis in a 2D part could replace it with zero. Only use a zero term for a genuinely empty strip. | [Source editor](docs/audit/evidence/2026-12-18-repair-source-signals.md) |
| BUG-129 | Repainting unchanged library images repeatedly rescaled full-size data. Reuse the displayed pixels until the data or view size changes. | [Repaint](docs/audit/evidence/2026-12-18-library-repaint.md) |
| BUG-130 | Edited large thumbnails shrank to small size. Keep the requested dimensions for signal and term previews. | [Previews](docs/audit/evidence/2026-12-18-library-repaint.md) |
| BUG-131 | Thin images could fail to scale or lose the entire gradient. Keep at least one displayed pixel on the short axis and extend the edge for interpolation. | [Thin images](docs/audit/evidence/2026-12-18-library-repaint.md) |
| BUG-132 | A failed project open reported “Java heap space” without guidance. Check total embedded samples and explain how to recover from a worker failure. | [Memory and files](docs/audit/evidence/2026-12-18-memory-recovery.md) |
| BUG-133 | Committing a phase field changed its calculation to three decimal places. Keep the full numeric value through commit and reopening. | [Phase entry](docs/audit/evidence/2026-12-18-parameter-precision.md) |
| BUG-134 | Ungrouped decimal entries could be rejected and a pasted 0.125 could become 125 in German. Check ungrouped values before interpreting the separator after a leading zero. | [Number formats](docs/audit/evidence/2026-12-18-parameter-precision.md) |
| BUG-135 | Adding a tenth at 0.2 could miss an inclusive limit of 0.3. Step through the decimal values supplied by the editor. | [Spinner bounds](docs/audit/evidence/2026-12-18-parameter-precision.md) |
| BUG-136 | Five new-image buttons had blank names and could cut off their captions. Name each action, add a tooltip and reduce the blank margins in smaller windows. | [Image choices](docs/audit/evidence/2026-12-18-image-choices.md) |
| BUG-137 | Square Wave selected full amplitude at exact transitions. Compare the distance from the peak to a quarter cycle and resolve ambiguous signs with exact arithmetic. | [Square Wave](docs/audit/evidence/2026-12-18-square-wave.md) |
| BUG-138 | The displayed equation could turn a small amplitude into zero, double a period or move a phase boundary. Preserve the supplied parameters and use fractions of π for whole degrees. | [Displayed values](docs/audit/evidence/2026-12-18-square-wave.md) |
| BUG-139 | The editor accepted an invalid width which the calculation ignored. Validate width on commit and refuse a zero-period Square Wave in projects. | [Period entry](docs/audit/evidence/2026-12-18-square-wave.md) |
| BUG-140 | New Delta Pairs had no samples at sizes including 32 and 128. Choose an integer offset for a centered pair and snap the moving impulse on a drag. Keep typed positions exact. | [Peaks](docs/audit/evidence/2026-12-18-impulses.md) |
| BUG-141 | A right-button drag moved the signal. Start handle edits only on a primary press and ignore guides that have yet to be drawn. | [Plot](docs/audit/evidence/2026-12-18-impulses.md) |
| BUG-142 | Comb could show fractional positions for an integer train, lose distant hits, or mistake a small fractional coordinate for an impulse. Share the rounded positions across views and compare remainders. | [Train](docs/audit/evidence/2026-12-18-impulses.md) |
| BUG-143 | Creating a 1D source from an analytic term ignored the requested name and origin. Honor both arguments so the linked FFT retains its phase. | [Origin](docs/audit/evidence/2026-12-18-impulses.md) |
| BUG-144 | Odd pair Help placed the two impulses at the same point. Label the full separation and explain both signs and sampled locations. | [Lessons](docs/audit/evidence/2026-12-18-impulses.md) |
| BUG-145 | A Gaussian at amplitude 0.001 was shorter than one pixel. Scale the plot margins to the signal and keep small tick labels readable. | [Plot scale](docs/audit/evidence/2026-12-18-plot-precision.md) |
| BUG-146 | Dragging a value through a three-decimal label could turn 0.0004 into zero. Give the editor a numeric value so the calculation and the next spinner step use the same number. | [Controls](docs/audit/evidence/2026-12-18-plot-precision.md) |
| BUG-147 | Horizontal movement along a peak changed the amplitude, and the final vertical movement could disappear. Track the moving axis through release and grow the plot by a fraction of its span at the edges. | [Pointer](docs/audit/evidence/2026-12-18-plot-precision.md) |
| BUG-148 | The image cursor could read a different row through the side padding or open outside a short image. Keep both axes within the actual rectangle and start at the center of the samples. | [Rectangles](docs/audit/evidence/2026-12-18-cursor-readings.md) |
| BUG-149 | A nonzero peak could read as zero, phase had an extra parenthesis and a dragged line could sit on a different coordinate from its label. Snap 1D lines to samples and give detailed values in the tooltip and accessible description. | [Readouts](docs/audit/evidence/2026-12-18-cursor-readings.md) |
| BUG-150 | Reading the last histogram edge or reducing the bin count could index past the array. Constant data also had bars of zero width. Select a valid bin by its value and give flat data a visible bar. | [Histogram](docs/audit/evidence/2026-12-18-cursor-readings.md) |
| BUG-151 | The four overview plots could only expand by mouse, and the cursor buttons had no names. Add keyboard expansion and return, a focus outline, accessible button names and tooltips. | [Navigation](docs/audit/evidence/2026-12-18-cursor-readings.md) |
| BUG-152 | Long equations in Plot stopped after a few lines. Let students scroll, navigate and select the entire read-only equation and tab back to the plots. | [Equations](docs/audit/evidence/2026-12-18-overview-lifecycle.md) |
| BUG-153 | Leaving an expanded plot kept the source and channel data on the detached panels. Release references when leaving a view, including Histogram and Profiles, without changing the library signal. | [View changes](docs/audit/evidence/2026-12-18-overview-lifecycle.md) |
| BUG-154 | A Poisson Noise mean of 1,000 could freeze generation. At 709 counts stopped at 663. Build one bounded cumulative distribution around the mode, then reuse it for every sample. | [Rates and timing](docs/audit/evidence/2026-12-18-poisson-noise.md) |
| BUG-155 | Both noise editors could fail to draw a histogram of identical integer counts. Give even one bar a full width, center it on its integer and fit the complete histogram. | [One visible bar](docs/audit/evidence/2026-12-18-poisson-noise.md) |
| BUG-156 | Dragging past an axis with mean zero could leave it stuck at zero. A rejected value could reach a generator before its field. Edit through one validated path, scale movement to the axis and show the guides even outside the observed sample range. | [Noise controls](docs/audit/evidence/2026-12-18-poisson-noise.md) |
| BUG-157 | The small Poisson mean 0.0004 read as 0 in equations. Negative rates yielded zeros with an impossible model. Show the entered mean and enforce the supported range in both editors and saved projects. | [Noise and Help](docs/audit/evidence/2026-12-18-poisson-noise.md) |
| BUG-158 | Binomial Noise accepted impossible counts. Constrain Trials to 1 through 100000 and Mean to 0 through Trials. Commit the trial count as a whole so the first digit does not lower the intended mean. Preserve small probabilities in the equation. | [Eight tosses](docs/audit/evidence/2026-12-18-binomial-and-compact.md) |
| BUG-159 | 65536 Binomial samples with 1000 trials took over half a second per generation. Reuse a distribution table for larger new examples. Preserve the exact earlier trial sequence on reopening an older project. | [Timing and reader compatibility](docs/audit/evidence/2026-12-18-binomial-and-compact.md) |
| BUG-160 | In a compact editor the selector could hide every field. At 800 × 600 the 2D name had room for less than a letter. Fit the selected plot and controls together, stack Help, retain all toolbar actions and preserve the image range across resizing. | [Window checks](docs/audit/evidence/2026-12-18-binomial-and-compact.md) |
| BUG-161 | A centered 256-sample axis could label 128 or lose a negative endpoint. Select indices from the sample bounds before converting to pixels. | [Coordinate checks](docs/audit/evidence/2026-12-18-binomial-and-compact.md) |
| BUG-162 | The center and width guides could fall on the wrong part of a sample. The same zero tick could lie 63.5 pixels away from its sample center. Fit guides, cursor and axis ticks to the actual rectangular raster. | [Coordinate checks](docs/audit/evidence/2026-12-18-image-guides.md) |
| BUG-163 | A popup drag could move an aperture or cursor. The last movement could be lost on release and the wrong guide could move. Track the nearest primary guide through release and end stale edits after a grid change. | [Guide events](docs/audit/evidence/2026-12-18-image-guides.md) |
| BUG-164 | At 800 × 600 Help hid the entire aperture. Fit the preview and fields together and verify the actual visible rectangles before and after the first resize. | [Image editor](docs/audit/evidence/2026-12-18-image-guides.md) |
| BUG-165 | Salt and Pepper put amplitude over the mean and a position label over amplitude. Identify Mean, Amplitude, Fraction and Seed, show all three levels and preserve parameter order. | [Three brightness levels](docs/audit/evidence/2026-12-18-six-distributions.md) |
| BUG-166 | Several equations could round a nonzero spread or mean to zero. Uniform Help used the full width with a half-width field. Show the exact parameters of the distribution and distinguish a half-width from the full span. | [Controls and units](docs/audit/evidence/2026-12-18-six-distributions.md) |
| BUG-167 | A negative Rayleigh mean put the guide on the wrong side of the distribution. Display its positive equivalent in prior files and bound the mean at zero. Show the sign of reflected Exponential draws and avoid an infinite rate at zero. | [Signed settings and replay](docs/audit/evidence/2026-12-18-six-distributions.md) |
| BUG-168 | Turning a 32 × 16 image 30° around Center sample could crash either cubic interpolator. Evaluate both original cubic kernels directly at the fractional coordinate. | [Oblique rotation](docs/audit/evidence/2026-12-18-rotation-and-previews.md) |
| BUG-169 | Rotate dropped valid perimeter samples, including 64 in a 95 × 64 quarter turn. Use the exact source coordinates and require only the samples with nonzero weight. | [Perimeter and comparison](docs/audit/evidence/2026-12-18-rotation-and-previews.md) |
| BUG-170 | The operation chooser left only 46 px for Help in a compact window. The image preview also forced horizontal scrolling to reach the scale. Stack Help when needed and include the vertical scroll bar in the required width. | [Window checks](docs/audit/evidence/2026-12-18-rotation-and-previews.md) |
| BUG-171 | Plot of Result and copied samples called inverse transforms FFT and hid every normalization choice. Name the direction and the actual divisor in both dimensions. Explain signs, scales, bin indices and the extra forward transform in FFT of Result. | [FFT examples](docs/audit/evidence/2026-12-18-fft-rotate-labels.md) |
| BUG-172 | A rotation result said only Rot with the input name. Show angle, positive direction, pivot and interpolation, including in a nested transform. | [Reopened rotation](docs/audit/evidence/2026-12-18-fft-rotate-labels.md) |
| BUG-173 | The Translate arrow showed 0.1 while applying 0. Typing −1.9 could silently save −1. Use whole-sample steps, restore the previous value after invalid input and explain direction, zero fill and wrap in Help and in the result. | [Signed shifts](docs/audit/evidence/2026-12-18-integer-translate.md) |
| BUG-174 | A stored whole-sample translation beyond the editor limits could fail when selected. Include that setting when rebuilding the field. | [Earlier projects](docs/audit/evidence/2026-12-18-integer-translate.md) |
| BUG-175 | The 1D convolution picture gave the filter two arguments. Two 2D correlation pictures reversed the vertical sign inside the conjugate. Replace them with the actual circular sums and checked complex impulse examples. Label the reference and scaling in results. | [Complex peaks](docs/audit/evidence/2026-12-18-circular-products.md) |
| BUG-176 | Aligned convolution and correlation copied private work arrays unnecessarily. Reuse those arrays and the forward transform plans within one calculation. Verify source arrays, shared channels and saved projects. | [Allocation measurements](docs/audit/evidence/2026-12-18-circular-products.md) |
| BUG-177 | Every expression selection recalculated the result and reset its preview. Preserve a matching calculation across selection and view changes. Recheck source revisions and invalidate on real edits. | [Unchanged selections](docs/audit/evidence/2026-12-18-operation-revisits.md) |
| BUG-178 | Returning to Edit could hide the operator settings behind a selected parenthesis. Remember the column in an open editor and offer Edit operation at either end of a unary group. Reopening a file keeps the end insertion point. | [Keyboard navigation](docs/audit/evidence/2026-12-18-operation-revisits.md) |
| BUG-179 | Choosing Real identified the expression as Phase. Correct the expression name and distinguish the signed real and imaginary coefficients in both editors. Add Imaginary to extract the second coefficient without losing its sign. | [Signed coefficients](docs/audit/evidence/2026-12-18-complex-components.md) |
| BUG-180 | Absolute Value used the same notation as Magnitude although the two results differ. Show the component rule for Absolute Value and Signum. Distinguish length, squared length and radians in the plot names and Help. | [Eight comparisons](docs/audit/evidence/2026-12-18-complex-components.md) |
| BUG-181 | Adding 0.05 ten times reached 0.49999999999999994. Integral then switched the default Threshold one sample late. Retain rounding errors and recover after cancellation in both dimensions. Recalculation can change threshold decisions in saved systems. | [The tenth sample](docs/audit/evidence/2026-12-18-discrete-calculus.md) |
| BUG-182 | The plot did not identify the direction or starting edge of the sum or difference. Name the convention on the plot and explain how the first sample affects reconstruction. Compute along a row or column without copying each line. | [Labels and memory use](docs/audit/evidence/2026-12-18-discrete-calculus.md) |
| BUG-183 | The default demo amplified a cosine by 4.50 × 10¹⁵ after dividing by an almost cancelled filter sum. Preserve unit amplitude for this case. | [Filter normalization](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-184 | Convolving or correlating two centered impulses on a 9 × 7 image shifted the output one row. Align the filter origin with stored index 31, including playback and zero fill. | [Odd heights](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-185 | Incompatible input dimensions could throw before or after starting. Show both sizes, block the combination and allow new selections if an input changes size. | [Demo setup](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-186 | A 256 × 256 demo took nearly three hours to play. Finish was hidden, 2D copy was missing and playback could request a negative delay. Expose Finish and both copy states, name the controls and limit the speed. | [Playback and copies](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-187 | At 800 × 600 the demo cropped curves and hid the second image controls. Fit the plots, stack narrow views and identify input, reference and result on the plots and in the library. | [Compact windows](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-188 | A grayscale limit of −3.92E−16 looked like −3.92. Show a compact scientific value in either locale and the complete value for editing. | [Image limits](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-189 | The desktop test sometimes attempted to serialize an incomplete Help document. Inspect the displayed words under Swing’s document lock. | [Packaged Help check](docs/audit/evidence/2026-12-18-filter-demonstrations.md) |
| BUG-190 | Subtract Mean followed by Signum turned a constant 0.1 − 0.2i into ±1. Retain low-order digits in the average. This can change decisions after reopening a saved chain. | [Removing the mean](docs/audit/evidence/2026-12-18-pointwise-edits.md) |
| BUG-191 | Offset displayed 0.0001 − 0.0002i as zero. Negate and Scale could leave the input ungrouped. Keep the signed coefficient, operation order and meaning of zero in the labels and Help. | [Reading a formula](docs/audit/evidence/2026-12-18-pointwise-edits.md) |
| BUG-192 | An invalid value of 200000 left the preview at 20000 after Enter while the spinner retained its old value. Restore the last accepted value and allow older saved parameters to reopen outside the current editing range. | [Enter and earlier settings](docs/audit/evidence/2026-12-18-pointwise-edits.md) |
| BUG-193 | Reversed Clip limits could map smaller inputs to larger outputs. Keep new edits ordered. Explain reversed settings in earlier files and preserve their samples until the student edits the limits. | [Repairing a copy](docs/audit/evidence/2026-12-18-pointwise-edits.md) |
| BUG-194 | Reconstructing every point cut a 32-sample alternating signal in half. Pass the single Nyquist bin at full bandwidth and retain the two half weights at a reduced cutoff. | [Sampling at the edge](docs/audit/evidence/2026-12-18-sampling-boundaries.md) |
| BUG-195 | The middle bin on an odd uncentered axis had the wrong sign and magnitude. Restore bin +47 on a 95-point signal and preserve real output through symmetric filters in both dimensions. | [Odd filter sizes](docs/audit/evidence/2026-12-18-sampling-boundaries.md) |
| BUG-196 | Period 3 on 32 points attenuated bin 5 in error. A larger period could show zero width and leave an older filter active. Count the actual passband, commit periods within the input range and name the gap across the ends. | [Width and spacing](docs/audit/evidence/2026-12-18-sampling-boundaries.md) |
| BUG-197 | Typing the first digit of a rejected period could erase the custom width. Changing the period also ran both transforms twice and reset the spinner text without its value. Apply the edit once on commit and keep both fields synchronized. | [Period changes](docs/audit/evidence/2026-12-18-sampling-boundaries.md) |
| BUG-198 | Both sampling graphs lost their ends at 800 × 600. Size the plots to the available width and name the controls and channel groups for assistive tools. | [Sampling window](docs/audit/evidence/2026-12-18-sampling-boundaries.md) |
| BUG-199 | A TXT channel containing 1.234 could reopen as 1234 where periods mark thousands. Make new exports unambiguous. The reader also mistook the exponent in 1.0E7 for a grouping digit. Keep genuine regional integers and decimal commas. | [Portable TXT channels](docs/audit/evidence/2026-12-18-file-fidelity.md) |
| BUG-200 | The 2D image exporter converted both channels on Swing before asking about overwriting a file. Calculate the shared intensity range once in the output worker, after confirmation. | [Declining a paired export](docs/audit/evidence/2026-12-18-file-fidelity.md) |
| BUG-201 | Checksumming each sample separately slowed down larger editable projects. Read and write blocks while preserving the existing byte order, checksums and negative zero. | [Project file timings](docs/audit/evidence/2026-12-18-file-fidelity.md) |
| BUG-202 | Frequency Locations lost the average on odd heights and failed on a one-row image. Match the actual origin and keep the DC contribution independent of low frequencies. | [DC and signed modes](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-203 | Cutoff guides missed the fitted spectrum and a field could show 8 while the active radius stayed 3. Align the bands with displayed sample centers and validate the two limits together. | [Frequency circles](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-204 | Filtering an empty image or impulse could yield invalid colors or magnify roundoff across the whole preview. Keep flat spectra uniform and preserve transform data. | [Flat spectra](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-205 | A small window hid the reconstruction and part of the filter editor. Fit the views beside a single column of labeled fields. Name the controls for both channel groups. | [Compact frequency demos](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-206 | The Gaussian band accepted a scale of zero. The ideal b label left half-width unclear. Enforce positive scales in both demos and identify amplitude, center, half-width and peak offset. | [Filter parameters](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-207 | The maximum of a zero or negative array was initialized to the smallest positive double. Use the endpoints of the actual samples and return NaN on an empty array. | [Range helpers](docs/audit/evidence/2026-12-18-frequency-displays.md) |
| BUG-208 | Histogram estimated the sample deviation and gave no useful spread for a single point. Use the whole channel and scale the differences before squaring. | [Population statistics](docs/audit/evidence/2026-12-18-histogram-readings.md) |
| BUG-209 | Rounded edges could disagree with assignments at decimal boundaries and overflow across large finite bounds. Share edges for counts, assignments and cursor steps. | [Bin boundaries](docs/audit/evidence/2026-12-18-histogram-readings.md) |
| BUG-210 | Wide histogram readings hid the imaginary channel in a small window. Show one row per channel, give each statistic a full accessible value and keep horizontal ticks within the plot. | [Visible readings](docs/audit/evidence/2026-12-18-histogram-readings.md) |
| BUG-211 | Sinc and Sinc Squared left tiny nonzero values on exact crossings. Invert amplified them into high spikes and Signum drew full-height samples. Center the sine calculation on the nearest crossing and preserve nearby nonzero lobes. | [Pulse calculations](docs/audit/evidence/2026-12-18-sinc-crossings.md) |
| BUG-212 | Help left the first zero and total width easy to confuse in a scaled pulse. Give the first pair of zeros, the amplitude and the continuous area for each curve. | [Sinc width](docs/audit/evidence/2026-12-18-sinc-crossings.md) |
| BUG-213 | Complex chirps left false signs on exact axes and lost the phase of high powers before evaluating the sine and cosine. Reduce quarter turns first and keep integer parity and representable remainders. | [Complex chirp signs](docs/audit/evidence/2026-12-18-chirp-phase.md) |
| BUG-214 | A radial chirp could lose a quarter turn when squaring an approximate radius. Recover exact squared pixel distances for unshifted even powers. | [Radial crossings](docs/audit/evidence/2026-12-18-chirp-phase.md) |
| BUG-215 | Help confused the symmetry of a quadratic chirp with the symmetry of sine as a function of phase. Explain each channel, degree input and the effect of the exponent. | [Complex chirp Help](docs/audit/evidence/2026-12-18-chirp-phase.md) |
| BUG-216 | Toggling the selected cell could clear the insertion point. Delete failed at column −1 and new terms could precede the equals marker. Keep a single active cell and guard empty selection. | [Expression selection](docs/audit/evidence/2026-12-18-compound-selection.md) |
| BUG-217 | A late focus event could transfer one field’s value to another term or retain an invalid preview. Finish pending edits on the original term before switching, including tab changes and close. | [Pending values](docs/audit/evidence/2026-12-18-compound-selection.md) |
| BUG-218 | Moving to another cell discarded source samples and recalculated the linked FFT. Preserve both when the expression is unchanged. | [Reusing linked results](docs/audit/evidence/2026-12-18-compound-selection.md) |
| BUG-219 | Two buttons with the same Delete label and icon affected different items. Identify Remove from library in the tooltip and accessibility tree. | [Library action](docs/audit/evidence/2026-12-18-compound-selection.md) |
| BUG-220 | Typing minus and using the numeric keypad in an editable signal expression did nothing. Share the calculator buttons’ actions with the row. | [Keyboard arithmetic](docs/audit/evidence/2026-12-18-calculator-keys.md) |
| BUG-221 | Removing the selected expression item required forward Delete or a toolbar action. Bind Backspace too and announce the expression controls, keeping field input local. | [Deleting a term](docs/audit/evidence/2026-12-18-calculator-keys.md) |
| BUG-222 | Saving from a numeric field could keep the old trial count or phase seed, or a prefix of an unfinished exponent. Validate the current entry after destination approval and before writing. | [Last edit on Save](docs/audit/evidence/2026-12-18-pending-inputs.md) |
| BUG-223 | A chooser could fill an empty field or commit a pending edit even after Cancel. Preserve edits through temporary and global focus changes. | [Chooser focus](docs/audit/evidence/2026-12-18-pending-inputs.md) |
| BUG-224 | After a late focus event an operation could disagree with its preview, linked result or copy. Finish editing before switching recipients. Keep incomplete editors available. | [Linked operation edits](docs/audit/evidence/2026-12-18-pending-inputs.md) |
| BUG-225 | Plot, FFT and other signal views could use an obsolete value after a change in the expression row. Settle pending entries before opening the view. | [Immediate view changes](docs/audit/evidence/2026-12-18-pending-inputs.md) |
| BUG-226 | Duplicate could clone a signal or calculation without its pending trial count or phase seed. Commit the selected parameter first and reject invalid entries. | [Editing before Duplicate](docs/audit/evidence/2026-12-18-copy-export.md) |
| BUG-227 | Sample and image exports could use old pixels or a partial number. Refresh once after approval and verify the original recipient and selected paths before writing. | [Export after editing](docs/audit/evidence/2026-12-18-copy-export.md) |
| BUG-228 | A profile beyond an image edge could throw and leave the graph empty. Positions outside the grid now contribute zero. Negative intercepts use one sign. | [Profile boundaries](docs/audit/evidence/2026-12-18-image-profiles.md) |
| BUG-229 | The guide missed samples in rectangular images and a narrow window could hide the grayscale key. Follow the fitted image through resize and mark all selected centers. | [Painted profile](docs/audit/evidence/2026-12-18-image-profiles.md) |
| BUG-230 | Moving a cut could silently wrap an unwrapped phase or turn off Squared. Preserve each curve setting and avoid rebuilding an unchanged channel. | [Profile display options](docs/audit/evidence/2026-12-18-image-profiles.md) |
| BUG-231 | Shrinking a spectrum could turn a correct narrow peak completely black. Use the strongest original bin at each displayed pixel in all four views. The cursor selects that bin and arrows step one frequency at a time. | [Reading a peak](docs/audit/evidence/2026-12-18-spectrum-previews.md) |
| BUG-232 | A short window could hide all four grayscale keys or misalign the selected bin after resize. Fit one visible grid and retain the full sample range. | [Spectrum geometry](docs/audit/evidence/2026-12-18-spectrum-previews.md) |
| BUG-233 | Repeat FFT or Plot rebuilt an unchanged image and lost the cursor and scale choices. Reuse only the current source, revision and view. | [Repeated inspection](docs/audit/evidence/2026-12-18-spectrum-previews.md) |
| BUG-234 | Color image import rounded a 16-bit sRGB red component to eight bits and erased faint differences. Keep fractional values on the same red scale. | [Threshold on an RGB image](docs/audit/evidence/2026-12-18-portable-images.md) |
| BUG-235 | Load Image rejected portable files that open in Chirplet. Support one plain or binary bitmap, graymap or pixmap with checked dimensions, channels and sample counts. | [Portable image files](docs/audit/evidence/2026-12-18-portable-images.md) |
| BUG-236 | Shrinking either 2D frequency demo could hide the only spectral line. Fit peaks by their original strength and show the gain and band tint of that same bin. Give DC priority on an exact tie in the demos. | [Narrow spectral lines](docs/audit/evidence/2026-12-18-frequency-peaks.md) |
| BUG-237 | The display could fill a constant image’s spectrum with bright rounding errors. Limit the two demo previews to a range of 240 dB below peak amplitude. The calculation retains all samples. | [Constant and weak signals](docs/audit/evidence/2026-12-18-frequency-peaks.md) |
| BUG-238 | Clicking the same filter or switching to its complement restored the default width and changed the result. Keep the current values across compatible choices. | [Filter controls](docs/audit/evidence/2026-12-18-frequency-peaks.md) |
| BUG-239 | A nonzero text reading could round to zero at import. Check the original digits for both the Data and complex readers, including decimal commas in Data. | [Underflow and zero](docs/audit/evidence/2026-12-18-sample-ranges.md) |
| BUG-240 | Complex import accepted undefined samples, overflow and Java type suffixes. Reject invalid decimal readings with a part and position before creating a function. | [Invalid readings](docs/audit/evidence/2026-12-18-sample-ranges.md) |
| BUG-241 | A nonfinite result could replace an earlier complex file or a pair of TXT or CSV files. Check every part before moving any staged output and identify the bad sample in the dialog. | [Retry after an invalid result](docs/audit/evidence/2026-12-18-sample-ranges.md) |
| BUG-242 | A small product editor hid the Gaussian width, radial scale and grayscale setting even when focused. Fit the factor editors and scroll focused preview controls into view. | [Finding the active field](docs/audit/evidence/2026-12-18-product-keyboard.md) |
| BUG-243 | All three product tabs had empty names and different products could read as Untitled. Name the two factors, their functions and the product preview. | [Expression and tab names](docs/audit/evidence/2026-12-18-product-keyboard.md) |
| BUG-244 | Loading documentation erased Help names in function and operation editors. Keep the name on the component while the document changes. | [Help panes](docs/audit/evidence/2026-12-18-product-keyboard.md) |
| BUG-245 | Convolve followed by FFT took 88.8 ms on a 640 × 480 grating. Splitting suitable axes into power-of-two blocks reduced the median to 34.0 ms. | [Rectangular images](docs/audit/evidence/2026-12-18-rectangular-fft.md) |
| BUG-246 | An impulse shifted by a quarter of the grid acquired rounding errors at exact quarter turns on mixed lengths. Keep those phases exact in the short final sum. | [Shift and spectrum](docs/audit/evidence/2026-12-18-rectangular-fft.md) |
| BUG-247 | A Data term without a file silently supplied zeros to linked calculations and sample exports. Wait for samples or removal, including inside a product. A file containing zeros is valid. | [Empty Data terms](docs/audit/evidence/2026-12-18-data-terms.md) |
| BUG-248 | Saving a project while Data was empty reached an invalid array index. Identify the source, channel and term to repair before writing any samples. | [Preserving a previous project](docs/audit/evidence/2026-12-18-data-terms.md) |
| BUG-249 | Enlarging a constant complex image replaced its perimeter with zeros, adding false peaks to its FFT. A grid with one row or column could disappear. Extend the nearest edge inside the fitted image and preserve deliberate zero padding. | [Resized Data and FFT](docs/audit/evidence/2026-12-18-sample-resize.md) |
| BUG-250 | Fractional Data sample positions lost precision even away from the border. Evaluate bilinear weights in double precision for fitted and cropped rectangles. | [Signed ramps and sample precision](docs/audit/evidence/2026-12-18-sample-resize.md) |
| BUG-251 | Reducing a tall image could turn alternating stripes solid white. Check both width and height when choosing how to fit the preview. | [Transposed stripes](docs/audit/evidence/2026-12-18-image-previews.md) |
| BUG-252 | Enlarged thumbnails showed a border of invented zero values. Extend the nearest edge during bilinear sampling. | [Library and expression edges](docs/audit/evidence/2026-12-18-image-previews.md) |
| BUG-253 | A 2 × 2 signal allocated about 102 MB to draw one 256-pixel plot in 16,384 tiny tiles. It now takes one tile and about 1.7 MB in the measured case. | [Small teaching matrices](docs/audit/evidence/2026-12-18-image-previews.md) |
| BUG-254 | The right half of the FFT peak at bin 4 read (5, 0). Center bars on their samples and fit both ends without labeling an extra bin. Histogram intervals keep their left edges. | [FFT bars and cursor](docs/audit/evidence/2026-12-18-sample-bars.md) |
| BUG-255 | A 0.00001 step shrank below one pixel after selecting Bar Plot and resizing. Apply a margin proportional to the displayed signal range. | [Small amplitudes](docs/audit/evidence/2026-12-18-sample-bars.md) |
| BUG-256 | When all values were above or below zero, sample numbers and vertical labels could disappear. Keep the marks at the visible edge and show two scale values beside the trace. | [Offset curves](docs/audit/evidence/2026-12-18-sample-bars.md) |
| BUG-257 | A product of a sum and C displayed A + B x C. Group the two linked operands so the displayed order matches the calculation. | [Nested expressions](docs/audit/evidence/2026-12-18-linked-labels.md) |
| BUG-258 | Linked input choices and library rows could share the name Operator System. Identify the operation and its direct inputs after editing. | [Accessible labels](docs/audit/evidence/2026-12-18-linked-labels.md) |
| BUG-259 | Repeatedly adding the same result to itself could make a copied signal impossible to save. Bound the generated formula and preserve every step of the editable project. | [Saving a copied result](docs/audit/evidence/2026-12-18-linked-labels.md) |
| BUG-260 | Search missed FFT, Difference and other names used in the app. Index whole phrases, words and familiar symbols while keeping the original choices first. | [Operation search](docs/audit/evidence/2026-12-18-find-operations.md) |
| BUG-261 | The Sine generator identified itself as Cosine. Keep their names distinct and explain full and partial cycles in the shared Help. | [Sine and Cosine](docs/audit/evidence/2026-12-18-find-operations.md) |
| BUG-262 | Case conversion in the search index differed from the input field on Turkish systems. Apply the same locale-independent conversion to both. | [Search language](docs/audit/evidence/2026-12-18-find-operations.md) |
| BUG-263 | Circular convolution and correlation could introduce full-height false signs at empty positions. Accumulate sparse contributions directly and preserve provably empty parts of a window. | [Impulses and short filters](docs/audit/evidence/2026-12-18-periodic-products.md) |
| BUG-264 | Dense products could introduce a channel that was absent or bury a weak component. Preserve absent planes and balance unequal scales during the transform. | [Complex filter precision](docs/audit/evidence/2026-12-18-periodic-products.md) |
| BUG-265 | Reverse Help described reversing the stored order. Explain reflection around zero and wrapping on the chosen grid. | [Reverse on four or five samples](docs/audit/evidence/2026-12-18-periodic-products.md) |
| BUG-266 | At period 4 the Sine and Cosine generators left 31 tiny residuals in 32 exact zeros. Compute the offset from the nearest quarter turn so Signum and Invert keep the zeros. | [Exact axis samples](docs/audit/evidence/2026-12-18-sinusoid-nodes.md) |
| BUG-267 | A stored period of zero could bypass the editor. Reject it in evaluation and project I/O, preserving the earlier file on a failed save. | [Invalid sinusoid period](docs/audit/evidence/2026-12-18-sinusoid-nodes.md) |
