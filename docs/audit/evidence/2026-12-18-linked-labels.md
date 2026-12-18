# Linked formulas, input names and copied samples

December 18, 2026. Generated complex inputs for headless and desktop comparisons. Graph, arithmetic and storage conventions remain unchanged.

## What a student sees

Use three matched signals with one nonzero sample at the origin. A = 1 + 2i, B = 3 − i, C = 2 + i. Select Sum for A and B, then use the linked result and C as the inputs to Multiply. The plot displayed `A + B x C`. Following that expression gives 8 + 3i. The calculation actually gives 7 + 6i, which agrees with the corrected label `(A + B) x C`.

The tests use Swing operation and input selectors, the plot's Equation field, project save/open, Copy Result to Library and saving a separate sampled copy. Both seven-sample curves and 7 × 5 images passed with matched centered and corner origins. Changing the reopened Sum to Difference updates the product to −7 + 4i. Changing the second operator and choosing the linked result with Enter gives `C - (A - B)` = 4 − 2i. Every other sample stays zero in each channel.

The library, expression cells and input picker used generic names such as “Operator System”. Their accessible names and the picker's tooltip now identify the operation and its immediate inputs, including after the upstream edit. The summary uses the final operation and count for a multi-step expression. It looks only at definitions. The existing eligibility check for an input still requires a usable result.

## How a copied answer could fail to save

Start from seven samples with an impulse of 1 + i at x = 0. At each step use the previous result in both slots of Sum. One editable definition is stored per step. The former generated label repeated the whole previous label twice. At step 15 the copied label exceeded the project format's 65,536-byte field limit, and Save Project rejected the copy. The original linked project remained usable.

| Additions | Editable project bytes, both builds | Old copied label length | New copied label length | Old copied project bytes | New copied project bytes |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 406 | 5 | 5 | 352 | 352 |
| 9 | 870 | 2,045 | 3,065 | 2,392 | 3,412 |
| 14 | 1,160 | 65,533 | 249 | 65,880 | 628 |
| 15 | 1,218 | 131,069 | 505 | Save failed | 916 |
| 17 | 1,334 | 524,285 | 2,041 | Save failed | 2,644 |

Grouping adds a few characters to ordinary equations. Above 4,096 Java text units, SignalShow replaces a generated result formula with its last operation and an ellipsis. Further operations can still show their surrounding structure. The linked project retains every step. A copied sample file contains the resulting samples and the displayed name. The reloaded 17-step copy gave 131,072 + 131,072i at x = 0.

User names and existing sample labels stay intact. Tests include a long Unicode title, a pass-through link and a historical sample label containing arithmetic. A previous-build project for each of the four grids and the 15-step chain opened with the expected values. Saving each editable project without edits yielded five byte-for-byte matches.

## Scope

Nine new cases failed on the prior sources. Applying the five-file patch to a clean private copy passed 791 targeted tests with zero skips in 15.804 seconds of Maven time. The 34 selected suites include project actions and persistence, calculation editing, expressions, library navigation, binary and unary arithmetic, and thumbnails. The test used a 512 MiB Java heap. The separate desktop exercise below checks the packaged application.

## Packaged desktop

A local Swing exercise opened each of the four earlier projects through
Open Project, selected Plot of Result, checked the visible equation and
every real and imaginary sample, then changed the first calculation
using the operation list. The input tooltip and its accessible name both
identified the new Difference. Saving and reopening the changed project
preserved the grouping and values on both grids. In the 7 × 5 corner
image, the origin was the lower left sample at array index 28.

With the earlier 15-step project, Copy Result to Library followed by
Save Project wrote 916 bytes. The copied result reopened with both
components at 32,768 and a shortened equation. The complete Java suite
passed 2,844 tests. These checks use Swing actions in one disposable
macOS window. Spoken VoiceOver output and physical input remain separate.
