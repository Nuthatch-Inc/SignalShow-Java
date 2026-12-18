# Keep the last edit when saving a project or switching views

December 18. A visible preview and the values written into the project
could disagree. Generated inputs only, in disposable homes.

## Failures reproduced

- **Save Project** wrote the old Phase Detour seed 1 after the user typed 42.
  In Binomial Noise the file kept 100 trials when the field showed 20.
  In Scale, an unfinished imaginary entry of −4.25e saved the last valid
  prefix. A fractional seed could silently use the old value.
- **Cancel** could fill a blank field. A check of the Swing file chooser
  exposed a further macOS event sequence after the simulated tests passed.
  The window could clear global focus after the dialog had closed and
  apply the pending trial count even if replacement was declined.
- **Switching calculations** could leave a linked result stale after a late
  focus change. For 2 + 0.5i and real multiplier one, reverting an invalid
  imaginary multiplier to zero left a real result of 4.125 in place of 2.
  Plotting an incomplete operation could remove its active editor.
- **Switching views** could display the previous parameters. With 100
  trials and mean 50, typing 20 into Trials and selecting FFT still gave a
  mean of about 50.158 in one curve. The settled distribution has mean 20
  and zero standard deviation. A partially typed negative amplitude could
  also reverse the sign of a spectral peak.

## Behavior

Save waits for file and replacement approval. The worker checks that
the original selection, view and field still own the edit, then asks
the Swing event thread to validate and publish the model before writing.
An invalid field names the value to check. The original file stays intact.
Display-only controls, including nested grayscale controls, are excluded.
Project bytes and conventions are unchanged.

Transient chooser focus changes leave the entry pending. A permanent
transfer to another editor commits a valid value or restores the previous
one. Changes now settle before a listener detaches or a plot, FFT, Argand
diagram, profile, histogram or linked operation reads the calculation.
The tests also cover incomplete expressions, live negative numbers,
delayed blur, two channels, and saving immediately after a view change.

## Repeat the checks

The original code failed six temporary save checks, eight of eleven new
operation cases and 21 of 31 source-view cases. Three additional cases
simulate repeated global focus changes on valid, invalid and blank text.
The full offline package passed 2,601 tests, including all 53 new cases.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ProjectParameterWorkflowTest,OperationEditingWorkflowTest,PendingSourceViewWorkflowTest test
mvn -o -Djava.awt.headless=true package
python3 scripts/check_desktop.py Pending Project Fourier Pending
```

The [Pending check](../../../scripts/PendingDesktopCheck.java) ran first
and last around the other 25 packaged checks. All 27 runs passed. With the
field focused in the actual desktop window, the check invokes the Save
menu, cancels the chooser, declines replacement and then confirms.
The trial count stayed at 100 until confirmation. The reopened samples
were all 20. On a failed Scale save it compared the original file byte by byte
and checked focus, retried with −4.25 and recovered 20 − 85i in every
sample. The phase seed reopened at 42. Switching immediately to FFT
before saving also preserved the new count. These checks use Swing
menu actions and dialogs. Physical Command-S and screen reader speech
remain separate. Duplicate and sample export have their own entry points.
