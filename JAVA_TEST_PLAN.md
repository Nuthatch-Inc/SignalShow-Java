# SignalShow Java audit

## Current release

[SignalShow 1.3.0](https://github.com/Nuthatch-Inc/SignalShow-Java/releases/tag/v1.3.0)
was published on December 28, 2026 from `92a55a9`. The [release notes](docs/releases/1.3.0.md)
describe the new features and mathematical changes since 1.2.7. The
[release verification](docs/audit/evidence/2026-12-28-release.md) covers the
2,918 local tests, both installer builds, five sample exchanges with Chirplet
and all four public downloads. The release tag stays on the tested source.

The two remaining platform scenarios require interactive testing on Windows.
At the next code audit, compare the limits shown in numeric editors with the
values retained after saving and reopening a project.

## December 17–18 audit

The audit started at `23e18e7` and covered usability, performance, mathematics
and comparisons with Chirplet. The team kept these changes on main for testing
until the December 28 release.

The [first project build](docs/audit/evidence/2026-12-18-projects.md) at
`0c4389e` passed 1,802 tests. The [second local build](docs/audit/evidence/2026-12-18-division-cepstrum.md)
at `626c149` passed 1,930 tests and its separate packaged Swing test.

The [third local build](docs/audit/evidence/2026-12-18-alignment-and-samples.md)
passed 2,053 tests plus the desktop test. Version 3 reopened five earlier
files. The [14 comparisons](docs/audit/index.html#chirplet-differences)
now cover the alignment, spacing, rotation, aperture, signed Bessel,
Poisson, phase, division and cepstrum choices. The testing matrix at that point tracked
133 registered entries and 166 scenarios, 162 checked.

The [packaged Mac image check](docs/audit/evidence/2026-12-18-image-desktop.md)
passed for BUG-060–069, including the floating-point TIFF chooser and an
independent read of the thresholded export. Both desktop tests exited.
The [calculator repair](docs/audit/evidence/2026-12-18-repair-calculations.md)
and [correlation benchmark](docs/audit/evidence/2026-12-18-image-correlation-memory.md)
at `9cadb8b` passed 2,086 tests and both desktop checks.
The [source editor repair](docs/audit/evidence/2026-12-18-repair-source-signals.md)
at `cf2bde1` passed all 2,095 tests and both desktop checks.
The [library previews and 2048 × 1024 desktop example](docs/audit/evidence/2026-12-18-library-repaint.md)
passed 2,114 tests and three packaged desktop exercises. The matrix
at that point tracked 169 scenarios, 166 checked. [File recovery](docs/audit/evidence/2026-12-18-memory-recovery.md)
passed with 128 and 160 MiB test heaps. The package passed 2,116 tests.
That checkpoint covered 167 of 169 scenarios. [Editable numbers](docs/audit/evidence/2026-12-18-parameter-precision.md)
kept the same complex samples on commit and reopen. All 2,121 tests and
the extended image desktop check passed. The five [new image choices](docs/audit/evidence/2026-12-18-image-choices.md)
now have names and fit the tested compact windows. The package passed
2,122 tests and the revised desktop check. [Square Wave](docs/audit/evidence/2026-12-18-square-wave.md)
now returns zero at a transition. The package passed 2,128 tests and
the waveform and image desktop checks. The [impulse checks](docs/audit/evidence/2026-12-18-impulses.md)
covered the four generators through Help, pointer edits and project reopen.
The local package passed 2,136 tests. [Small plots](docs/audit/evidence/2026-12-18-plot-precision.md)
now preserve the position of a dragged peak. The package passed 2,148
tests. The [cursor and keyboard checks](docs/audit/evidence/2026-12-18-cursor-readings.md)
cover both origins, all four panels, padded image boundaries, small
values and changing the bin count. All 2,161 tests passed in the package.
The [overview and view changes](docs/audit/evidence/2026-12-18-overview-lifecycle.md)
passed in both window sizes, with 2,164 tests and three native checks.
The [Poisson Noise checks](docs/audit/evidence/2026-12-18-poisson-noise.md)
covered zero counts, bright exposures, repeatability and both noise tabs.
All 2,188 tests and the noise, cursor and image desktop checks passed.
[Binomial Noise and compact editors](docs/audit/evidence/2026-12-18-binomial-and-compact.md)
passed with 2,220 tests, five earlier projects and five native checks.
[Image guides and compact apertures](docs/audit/evidence/2026-12-18-image-guides.md)
passed with 2,255 tests and four native checks. [Six distributions](docs/audit/evidence/2026-12-18-six-distributions.md)
passed in both editors with 2,284 tests, 60 prior projects and the
extended desktop noise check. [Image rotation and compact previews](docs/audit/evidence/2026-12-18-rotation-and-previews.md)
passed with 2,302 tests, 15 earlier projects and ten packaged checks.
[FFT labels](docs/audit/evidence/2026-12-18-fft-rotate-labels.md) and
[Translate](docs/audit/evidence/2026-12-18-integer-translate.md) passed
with 2,331 tests, 80 earlier files and six desktop checks.
[Operation revisits](docs/audit/evidence/2026-12-18-operation-revisits.md)
and [circular products](docs/audit/evidence/2026-12-18-circular-products.md)
passed with 2,346 tests, 168 earlier files and thirteen desktop checks.
[Real and imaginary coefficients](docs/audit/evidence/2026-12-18-complex-components.md)
passed with 2,353 tests and eight desktop checks. Open projects using the
new Imaginary operation in this reader or later.
[Running sums and first differences](docs/audit/evidence/2026-12-18-discrete-calculus.md)
passed with 2,375 tests and six desktop checks. In 96 previous projects,
376 comparisons at 0.5 changed after recalculation. Reopening the saved
results again preserved the corrected samples.
[Convolution and correlation demos](docs/audit/evidence/2026-12-18-filter-demonstrations.md)
passed with 2,396 tests and fifteen packaged checks after fixing the Help test.
[Centering signals and editing coefficients](docs/audit/evidence/2026-12-18-pointwise-edits.md)
passed with 2,412 tests, ten packaged checks, decimal point and comma
entry, and 112 earlier files. Signum after centering a constant now
returns zero. Reopening an operation can change comparisons with zero.
[Sampling and odd filter sizes](docs/audit/evidence/2026-12-18-sampling-boundaries.md)
passed with 2,437 tests and ten packaged desktop exercises. At period one
the demo keeps the last frequency at its original strength.
[Portable text exports and faster project files](docs/audit/evidence/2026-12-18-file-fidelity.md)
passed with 2,443 tests and ten packaged checks. Existing bare 1.234 in
a German text file still means 1234. New TXT exports encode the decimal
as 1.2340. Reopening project files preserves the original bits.
[Frequency displays and controls](docs/audit/evidence/2026-12-18-frequency-displays.md)
passed with 2,463 tests and eleven packaged desktop exercises. DC is
independent of the low band on odd images. The ideal control names its
half-width and a Gaussian scale must be positive.
[Histogram readings](docs/audit/evidence/2026-12-18-histogram-readings.md)
passed 2,469 tests and eleven packaged desktop checks. Both channels use
the population deviation and keep their full counts when changing bins.
[Sinc zeros](docs/audit/evidence/2026-12-18-sinc-crossings.md)
passed 2,474 tests and ten packaged desktop checks. Width edits and
reopened reciprocals retained all 15 zeros at b = 16 on 256 samples.
[Chirp phase](docs/audit/evidence/2026-12-18-chirp-phase.md)
passed 2,488 tests and twelve desktop checks. Both channels kept their
signs on quarter turns, including old saved calculations.
[Fractional Delay](docs/audit/evidence/2026-12-18-fractional-delay.md)
passed 2,507 tests and thirteen desktop checks. For Chirplet's 1D Shift,
choose this operation. For whole offsets with zero fill use Translate.
[Compound expressions](docs/audit/evidence/2026-12-18-compound-selection.md)
passed 2,528 tests and fifteen desktop checks. Moving cells leaves the
source and its links intact. Incomplete fields revert on the original term.
[Expression keys](docs/audit/evidence/2026-12-18-calculator-keys.md) passed
2,548 tests and all 25 packaged desktop checks. Both deletion keys and
keypad arithmetic act on the selected row. Numeric fields retain their keys.
[Pending inputs](docs/audit/evidence/2026-12-18-pending-inputs.md)
passed 2,601 tests and all 26 desktop workflows. The new focused-field
workflow passed twice, before and after the other 25. Save validates a
pending field after approval. Immediate plots and links settle their edits.
[Duplicate and sample exports](docs/audit/evidence/2026-12-18-copy-export.md)
passed 2,610 tests and 12 packaged desktop runs, including the Pending
check twice. A pending seed and trial count reached both channels.
[Profiles](docs/audit/evidence/2026-12-18-image-profiles.md) passed 2,627
tests and all 27 packaged desktop checks. An out-of-bounds line produces a
zero curve. Back inside the grid the resized guide and the exported complex
samples matched the chosen cut.
[Spectrum previews](docs/audit/evidence/2026-12-18-spectrum-previews.md)
passed all 2,661 tests and 28 packaged desktop checks. A bright bin now
remains visible when the image is shrunk. Real, imaginary, magnitude
and phase report the same frequency when bins share a screen pixel.
[Measured images](docs/audit/evidence/2026-12-18-portable-images.md)
passed 2,687 tests and ten packaged desktop workflows. The six portable
formats and higher precision red channel retained the expected values.
A separate Swing check opened six Chirplet downloads and saved and
reopened three of them as Java projects.
[Frequency demo peaks](docs/audit/evidence/2026-12-18-frequency-peaks.md)
passed 2,711 tests and all 28 desktop checks. The same bin now supplies
the peak, red gain and band tint. Choosing a complementary filter keeps
the current settings.
[Numeric file ranges](docs/audit/evidence/2026-12-18-sample-ranges.md)
passed 2,734 tests and nine desktop checks. Overwrite confirmation for
a nonfinite result kept the old bytes. A corrected export succeeded.

[Product editor access](docs/audit/evidence/2026-12-18-product-keyboard.md)
passed 2,742 tests and 29 packaged desktop checks. The named factors and
product preview followed the keyboard at 800 × 600.

[Rectangular FFTs](docs/audit/evidence/2026-12-18-rectangular-fft.md)
passed 2,781 tests and 30 packaged desktop checks. Convolve followed by
FFT fell from 88.8 to 34.0 ms on a 640 × 480 grating.

[Unfinished Data terms](docs/audit/evidence/2026-12-18-data-terms.md)
passed 2,795 tests and 31 packaged desktop checks. Canceling a sample
load leaves the editor ready to repair. Save and Export explain the
problem and actual zero samples reopen correctly.

[Resized complex samples](docs/audit/evidence/2026-12-18-sample-resize.md)
passed 2,809 tests and 32 packaged desktop checks. Enlarged constants
have just a DC peak. An older project reopened with the corrected
calculation and saved identical bytes.

[Image previews](docs/audit/evidence/2026-12-18-image-previews.md) passed
2,816 tests and 32 packaged desktop checks. A separate desktop comparison
found zero mismatched pixels in transposed previews, down from 7,482.

[Reading indexed bars](docs/audit/evidence/2026-12-18-sample-bars.md)
passed 2,835 tests and 32 packaged desktop checks. The correct peak
and magnitude appeared on both sides of the bar. Fitted and scaled
data agreed with 24 direct Fourier comparisons.

[Linked formulas](docs/audit/evidence/2026-12-18-linked-labels.md)
passed 2,844 tests and 32 packaged desktop checks. Four previous
projects and a copied result with many repeated additions also passed
on the desktop.

[Search by name](docs/audit/evidence/2026-12-18-find-operations.md)
passed 2,861 tests. Every displayed name finds the right entry, and
Difference and FFT worked in packaged searches on both grids. A separate
exercise found 31 residuals in 32 expected zero components of a sine
and cosine pair.

[Periodic products](docs/audit/evidence/2026-12-18-periodic-products.md)
passed 2,904 tests. All five earlier projects held their expected values
through Plot, Save Project and reopening. In 832 matched Java and Chirplet
chains, the Java two-tap product left no false peaks. All 32 packaged
desktop checks passed on this version.

[Sinusoidal zeros](docs/audit/evidence/2026-12-18-sinusoid-nodes.md)
passed 2,918 tests. Four earlier projects verified Sine and Cosine under
Signum and Invert before the switch to background checks. The inventory
covers 216 of 218 scenarios and all 136 numerical entries within the
stated scopes. Next compare editable numeric limits with stored values.

To check the packaged app on a display, close other instances and run
`mvn -o -Djava.awt.headless=true package`, then
`python3 scripts/check_desktop.py Rotation Project`. Named checks run
one at a time in disposable homes and never take over an existing window.
Physical keyboard, VoiceOver and Windows remain separate.

## Earlier scopes

November 5: Juliet requested a **code-only mathematical audit**, using audited
Chirplet code for comparison where the contracts match. Use synthetic signals
and images, analytic expectations, actual production operators and headless tests.
Do not launch a desktop app. After the mathematical pass, continue with other
code-only or synthetic-data checks. No new publication requested. This audit
starts from clean main at `081b04d`; preserve the released 1.2.7 checkpoint.
Keep Java conventions, including array-slot alignment when input origins differ.
Maintain a [running list of differences](docs/audit/index.html#chirplet-differences)
in the canonical matrix. Proceed without questions while Juliet is asleep.
November 5 checkpoint: **1,324 tests pass** in the clean local package. See the
[code-only audit and next action](docs/audit/evidence/2026-11-05-code-math.md#checkpoint-and-reproduction).
The 14 comparison notes link to pinned Chirplet source. Exact transformed-edge
clipping, additional displayed equations and native acceptance remain separate.
`check_usage: true`; weekly 78% remaining at resumption, 76% at handoff.


On October 15, GitHub published **1.2.7** from main,
including BUG-060–070. The clean local package passes 1,256 tests; both platform
CI builds and extracted installer payloads pass. All four public assets, hashes
and the latest-release link are verified. See
[release evidence](docs/audit/evidence/2026-10-15-release.md).
Further audit work remains scoped to ordinary creation/chains and major errors;
Windows interactive acceptance and broader native Mac follow-up remain pending.

The preceding October 14 post-release audit worked on main from `3437460`.
Juliet requested more basic 2D creation/operation chains and major mathematical
errors. After a few ordinary workflows pass, expand into meaningful mathematical
edge cases. Compare actual Java paths with Chirplet and independent external
solutions where useful. The October 15 request now authorizes publication of this work.
`check_usage: true`; latest October 15 checkpoint: weekly 97% remaining.
The released code passes 1,256 tests locally. Nineteen native typing/paste entries
pass through ordinary creation, Threshold → Real, reopening and controlled restart.
Four exports pass independent sample verification. Use confirmed focus and exact
readback before committing each edit. Direct native setValue and in-process focus
recovery after hiding remain unsupported/unresolved; restart recovery is verified.
See [the current evidence and procedure](docs/audit/evidence/2026-10-15-native-input.md).


Juliet authorized Continuous Audit on October 12, 2026. Prioritize ordinary
2D creation, editing and operations that crash or produce wrong/stale results.
Reproduce the failure, inspect its actual owner and callers, fix it, verify the
affected workflows, record the evidence and continue with the next useful gap.
Roger's platform is believed to be Windows and still needs confirmation.

The first milestone is reliable existing workflows. Chirplet provides a model
for coverage and a comparison implementation; agreement with it alone is not a
mathematical oracle. Feature parity and architectural changes follow stabilization.
Record genuine memory/capability limits now; do not use historical limits to
excuse ordinary failures. Juliet requested removal of the obsolete 2 GiB heap cap.

`check_usage: true` for this new SignalShow run. Follow
[Continuous Audit usage monitoring](/Users/julietfiss/src/nuthatch-desktop/.github/skills/continuous_audit/continuous_audit.md#monitor-usage).
The Chirplet-specific `false` override does not apply to this run. Last reading:
October 15 continuation, weekly window 98% remaining; no other applicable window reported.
On October13 Juliet authorized local commits and preparation of1.2.5. She then
explicitly authorized merging into main and publishing1.2.5 on GitHub as the latest
release. Publication is complete; both finished installer payloads were verified
to exclude old builds and tests. Native keystrokes remain authorized when the Java window is
focused; verify the target field and readback before submitting.

October 14 continuation: Juliet explicitly requested Continuous Audit to find and
fix more bugs and authorized comparison with Chirplet. Continue the major-error
queue using independent mathematical references and production Java callers.
[Continuation evidence](docs/audit/evidence/2026-10-14-math-continuation.md) records
verified batches. The source-led continuation is now verified through all
registered ordinary computation paths: nine additional fixes and 333 new cases,
with the full 997-test package passing. No confirmed major defect from this
bounded survey remains unfixed. Broader native/parameter coverage and recorded
convention differences remain follow-up work. These fixes and the subsequent native
calculator/creation fixes are now published in 1.2.6.

## Standing testing priority and suite plan

Juliet clarified on October 12: **ordinary usage comes first**. People must be
able to create images with normal parameter values and combine them in operation
chains without crashes, frozen controls, stale results or broken layouts.

Build toward hundreds of distinct scenarios covering how functions and operations
work together. Organize them by creation family (Cartesian, polar, image, noise,
aperture), representation (real/imaginary and magnitude/phase), normal parameter
edits, operation chains (arithmetic, threshold, real-part extraction, transforms,
rotation and filtering), source/operand replacement, duplication, view changes,
and save/reopen/export. Include short multi-step tasks and longer compositions.
Choose meaningful combinations rather than inflating counts with repeated checks.

Each scenario should state its starting data, normal parameter values, user
steps, expected visible behavior, production-path checks and saved-result checks.
Record actual desktop evidence separately from model and component tests.
Mathematical accuracy has its own matrix; do not let tiny numerical discrepancies
or rare edge cases displace ordinary usage fixes. Zero-sized images, unusual
inputs and capacity extremes are low priority while these workflows are unstable.

**Released audit scope (October 14, superseded by the active scope above):** Juliet requested automated, source-led mathematical
testing of Java SignalShow. Check the actual creation and operation paths for
major errors with ordinary inputs: complex channel loss, shifted origins, reversed
axes, transform signs/scales and incorrect operation composition. Establish
independent mathematical expectations; Chirplet agreement and test-only formulas
are not sufficient. Fix demonstrated defects and record bounded evidence. Juliet subsequently confirmed desktop availability for bounded native follow-up.
Rare inputs and tiny numerical discrepancies remain outside this round.
Juliet subsequently authorized publication of this work as 1.2.6 and requested
future development directly on main. The release is complete; see the
[release verification](docs/audit/evidence/2026-10-14-release.md).

The first automated math pass is complete: 52 new production-path cases cover
coordinates, spectral operations, complex arithmetic/composition and selected
analytic image creation. BUG-046 (vertical reversal shifting the origin by two
pixels) was fixed in that batch. All 664 tests and the executable package pass.
[Evidence and limits](docs/audit/evidence/2026-10-14-math.md) remain distinct from
native GUI acceptance and the published release.

October13 resumption: Juliet requested more ordinary **Mac** 2D creation and
operation chains; check Windows later. The chirp/aperture/conjugation/intensity and
offset/clipping/square-root batches passed their scoped checks. Directional operations and exported-result reuse passed after fixing empty first-open
sampled-data editors. Noise creation and mean/intensity chains passed. Polar
creation with division/subtraction passed after correcting corner-origin angular
coordinates. Magnitude/phase creation and extraction passed. Signed
images with absolute value and reversal passed. Complex
powers and reciprocals passed after fixing lost input phase. Annular aperture masking
and diffraction intensity passed. Fourier basis editing
and frequency-domain chains passed. Spatial autocorrelation
and extraction passed. Multi-term image composition, grouping and independent
copy edits passed. Windowed signed images
and operation chains passed. Resizing a source through128×64,256×128 and64×256
with an existing FFT→inverseFFT→Magnitude chain passed all12 saved-array checks.
This Mac round is complete. Release verification exposed BUG-044: dots in parent
folders redirected saves. Its shared path fix passes four new regressions and the
native packaged save retest. SignalShow 1.2.5 was published on October 13 as the latest GitHub
release with Windows MSI, Apple Silicon Mac DMG and portable JAR downloads. Both
finished installers passed payload inspection. CI also exposed BUG-045: TIFF/BMP
export handles now close before returning. All 612 automated tests pass on Mac
and Windows, including the Windows file-handle regressions.
Windows interactive usage remains pending.
Further usage and mathematical tests precede future Chirplet parity work. Prior
checked rows remain bounded evidence, not certification of every combination.

## Authoritative matrix

- [Read-only report](docs/audit/index.html)
- [Coverage data](docs/audit/signalshow-coverage.json)
- [Current evidence and handoff](docs/audit/evidence/2026-11-05-code-math.md#checkpoint-and-reproduction)

The JSON owns statuses, evidence, limitations and the ordered queue. The report
is generated from it. Its 130 initial mathematical entries come from the actual
registered 1D/2D generator and operation lists. Special creation menus, editing,
views and demonstrations also need workflow coverage; the registry is not an
exhaustive inventory of every application behavior.

Mathematical checks track Definition, Equations, Numerics, Parameters and
Handbook independently. A numerical pass applies to its written fixture and
caller, not every parameter, view or platform. Reconcile each affected dimension
and consumer when correcting a shared implementation.

Workflow scenarios cover usage, files, platforms and memory. Use bounded rows:
Checked, Needs check, Known bug, Needs scoping or Deferred with a reason. Split a
completed model/component check from a pending native interaction check. Preserve
reported defects until reproduced or resolved, and distinguish historical reports
from current observed failures. Counts are not whole-application certification.

## Verification and maintenance

```sh
# Focused real-model and Swing-control checks
mvn -B -ntp -Djava.awt.headless=true -Dtest=BasicWorkflowTest test

# Full regression suite and executable JAR
mvn -B -ntp -Djava.awt.headless=true package

# After editing audit JSON
python3 scripts/signalshow_audit.py
python3 scripts/signalshow_audit.py --check
```

Use `-o` when Maven dependencies are already cached and an offline run is useful.
The audit validator checks registry completeness, IDs, status values, evidence
references, source paths, active/next queues and generated-report freshness. It
does not execute or certify the application.

At each batch boundary:

1. Save precise actions/inputs, environment, observed failures and expected
   behavior before changing code. Keep complete logs in `docs/audit/evidence/`.
2. Reproduce through production classes and actual native callers. Use independent
   expected values; do not substitute test-only math for application behavior.
3. Verify the correction and structural equivalents. For visible behavior,
   inspect a short native workflow and captured stderr; a headless pass alone
   is insufficient. Keep Windows and macOS evidence distinct.
4. Update affected matrix rows and known limitations. Empty `activeIds` when no
   check is running and maintain a short ordered `nextIds` queue.
5. Regenerate/check the report, update the compact handoff and continue within
   the authorized scope. Check usage at batch boundaries under the active flag.

Reuse valid results rather than rerunning passing suites for tracking-only edits.
Normal creation, editing, computation and save/reopen precede deliberately
exhausted memory, corrupted files or long endurance tests. Long soak tests remain
manual unless specifically requested. Memory measurements must identify heap
settings, dimensions, channels, operations, retained documents and hardware.

## October 14 follow-up

Juliet published the math-audit branch at `a576f27` on October 14. The subsequent
follow-up corrects Clear/rebuild ownership, group boundaries and consecutive
unary operators (BUG-056–058), plus rectangular creation defaults and cross-
dimension origin settings (BUG-059). All **1,130 tests pass**, including 133 new
cases relative to the published 997-test baseline. Native Mac follow-up verifies
these fixes through real controls and 12 saved complex-data outcomes. See the
[October release checkpoint](docs/audit/evidence/2026-10-14-checkpoint.md).

No confirmed crash or major wrong-result defect from this follow-up remains
unfixed. The targeted source/creation/calculator queue is complete. Broader
parameter combinations, lower-priority labels, and Windows interactive testing
remain distinct follow-up work. No test app is open and no audit process is
running; existing user servers are preserved. The fixes are committed on main and
published as version 1.2.6 with clean Mac/Windows installers and a JAR.
All 1,130 tests pass locally and in both platform builds; public downloads and
checksums were verified. Develop directly on main for subsequent work.

## Earlier test results through version 1.2.6

The original 195 tests passed on macOS/JDK 25. Thirty new checks of actual
FunctionFactory/operation classes and Swing parameter editors exposed six failing
cases caused by reversed threshold outputs and parameter bindings. After the
threshold correction, all 225 tests passed. Subsequent search, generator and
image-editing and operation-layout batches reached 606 tests. Release 1.2.5
passed 612 on Mac and Windows CI. The 1.2.6 release package passes
1,122 tests on macOS, including 385 new math cases from the first passes and 125
new calculator/editing cases after Juliet published that baseline. The authoritative matrix records each batch's scope and before/after
evidence; native acceptance remains separate.

The new fixtures cover 1D eight-sample signals and 4×2 complex images, both origin
modes, arithmetic with nonzero denominators, threshold boundaries, source
preservation and cache regeneration. They do not certify the full native editor,
rendered plots, files, larger workloads or Windows. The old assertion that signal
class tests were unnecessary because of GUI initialization has been superseded:
the tests initialize non-window Core services and exercise real production models.

All maintained launcher settings now omit `-Xmx2g`. JVM default sizing still
imposes a runtime-specific heap budget; this Mac reports an estimated 6 GiB.
The built-in size picker still stops at 4096, and dense source/channel/result
arrays can require substantial memory. An ordinary three-source/two-operation workload has been measured through
1024 square, with two retention paths corrected. This does not establish a
universal safe size or large-image capacity; see the measured matrix row.

## Initial example supplied by Juliet

The initial scenario was to reproduce the nine-step circular-resolution target in the supplied
`/Users/julietfiss/Documents/SignalShow Tests/Step by Step.pdf`, compare with
the two supplied TIFFs and fix the operation-preview layout while retaining
visible Threshold inputs. Its native walkthrough and preview-layout evidence are now recorded separately
from model/component regressions in the matrix. The historical TIFF is not a
mathematical oracle. Continue with varied ordinary usage scenarios under the
active queue; this example is one class of tests, not the sole acceptance test.
