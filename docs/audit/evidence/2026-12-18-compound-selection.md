# Switching terms in compound signals

December 18, 2026. JDK 25 on the M4 Pro.

## Reproductions and corrections

* A modifier-click on a selected cell could leave the calculator without an insertion point. Delete then failed on column −1. Inserting an operator placed it ahead of the initial equals sign, turning a valid expression into a sequence starting with token 0. The expression table keeps a single selected cell when toggled and guards explicit empty selections. Other lists are unchanged.
* The expression A + B × C used a Gaussian with amplitude 2, a cosine with amplitude 3 and a constant 4. Its center was 14. Typing 7.2500 for A, selecting B, then delivering the first field's focus loss changed both A and B to 7.25, so the result became 36.25 instead of 19.25. Selecting the plus could insert a fourth term into a three-term expression. In a Binomial example the same sequence applied 25 trials to the cosine center.
* An unfinished entry such as 7.2500e could leave the 2D sample at 19.25 when the equation had reverted to 14. A late 1D focus event could throw after the toolbar closed. Pending entries now settle against their own controls before replacement, channel switching or close. Detached fields cannot update the new selection. Both desktop release orders are covered.
* Selection events discarded unchanged source samples and every linked result. Comparing the displayed token sequence with the current channel now preserves linked results during navigation. Insertions, removal of the last term, actual edits, dimension and origin changes still invalidate the calculation.

## Verification

On the original Java source, 15 assertions failed and four cases threw in the 21 new tests. All 21 passed after the changes. Clean Java 4bd5117 plus the patch passed 427 focused tests without skips. Run `mvn -o -B -ntp -Djava.awt.headless=true -Dtest=CompoundSelectionWorkflowTest test`.

The Swing tests use actual controls and replay JTable selection, arrow, Escape, Delete and formatted-field focus events on the event thread. They cover both calculator dimensions, an operation strip, odd lengths, a rectangular image, clearing a channel, entering new terms, grouping and saving linked Squared Magnitude projects. After resizing, 6.5 + 0.25 × 2 gave 7. Grouping the first sum gave 13.5 and its reopened linked result was 182.25. Escape restored the active numeric field. These checks preserve the existing expression editing model, with no new document-wide Undo. Chirplet's shared signal editor similarly separates cursor movement and insertion from calculation changes.

A local headless probe navigated six consecutive cells of the expression and requested source samples and the linked FFT at each stop. Median of 21 traversals after ten warmups, with the desktop library refresh replaced by a counter.

| Input | Median before → after | Allocated bytes before → after |
|---|---:|---:|
| 4,096 samples | 5.46 → 3.42 ms | 2,635,104 → 457,384 |
| 256 × 128 image | 9.83 → 7.72 ms | 11,679,256 → 2,087,784 |

Both paths went from six invalidated source arrays, six new linked calculations and six refresh calls to zero. Selection still rebuilds the selected term editor. This is a component benchmark.

## Desktop check

The original calculator and the library had the same trash icon and the same Delete tooltip. A test selecting that description in the whole window removed the disposable library item first. The library action now has a distinct tooltip and accessible name, Remove from library. Both library actions have accessible names.

With the offline package built and no other SignalShow instances running, use `python3 scripts/check_desktop.py Compound Project`. The isolated window opens a duplicate expression with three terms on a 95-point curve and a 33 × 19 image. Each selection retains the source array. Typing 7.2500, changing cells and delivering focus loss leaves 19.25 at the center. Starting 9.25e and moving to the plus restores the previous value.

The test reopens a saved copy and toggles the last cell. Deleting its last term leaves an incomplete expression without a result. Deleting the trailing multiplication sign gives 10.25. The library count stays fixed until Remove from library, and the original still gives 19.25. These actions use Swing components and delivered focus events. They do not measure physical keystrokes or screen reader speech.
