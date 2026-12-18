# Use the last edit in Duplicate and sample exports

December 18. [Related project save checks](2026-12-18-pending-inputs.md).
Generated examples in a disposable app window.

A Binomial Noise source began with 100 trials and mean 50. Typing 20
and duplicating the signal before Return gave a first sample of 53.
The exported file also started at 53. The new distribution is constant
at 20 because the mean cannot exceed the trial count. In Phase Detour
a pending seed of 42 produced a duplicate and file using seed 1.
Typing −4.25e as the imaginary multiplier could also export a real
component of 9.5 for input 1 + 2i, using the valid prefix as a multiplier.

[Duplicate](../../../src/main/java/signals/action/DuplicateFunctionAction.java)
now commits the active field before copying. Both export actions validate
the entry before showing the file dialog. Cancel and declining replacement
leave the field pending. On approval the [export plan](../../../src/main/java/signals/gui/SaveFunctionDialog.java)
checks that the same document and field still own the operation and
settles the edit on Swing's event thread. Each part uses the same refreshed
calculation and the same destinations the student approved. The file worker
reads the arrays. Two images still share one intensity scale.

## Checks

A clean working copy based on `1d80bfe` passed 738 checks in 37 focused
suites. Regression cases include recipient and destination changes, stale
operation arrays, committing a source that retains its identity, two-part
images, input validation and retries. For the short run use the following.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ProjectParameterWorkflowTest,ExportOptionsTest,OutputFileTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Pending Export Project Image Pending
```

The [Pending workflow](../../../scripts/PendingDesktopCheck.java) uses
real modal dialogs and an active field. It tried an unfinished Scale entry
with both export actions and Duplicate. Each named the imaginary field,
retained the edit and left the library alone. For a 2D phase hologram,
editing seed 21 to 42 changed the samples. Both exported channels matched
the refreshed calculation. A duplicate of the next edit kept seed 9. In
the curve test, declining paired text export preserved the old bytes and
created no second file. The retry saved the new count of 10 in every
real sample. A subsequent edit and Duplicate yielded 5 throughout.
These checks use Swing controls. Native keyboard shortcuts, external
storage and screen reader feedback remain separate.

The release package passed 2,610 tests. Eleven distinct desktop workflows
passed, with the Pending check repeated at the end for 12 runs in all.
