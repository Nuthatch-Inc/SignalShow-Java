# Wait for a Data term's samples · December 18, 2026

A student can choose Data, cancel the file chooser and still see the unfinished term in the expression. In 81a89b6 that term silently contributed zeros to the full signal.

A generated signal of 3 + 4i gave intensity 25. Replacing its real term with Data before choosing any file changed the linked answer to 16. Both the curve and image paths made that number available for export. A local complex-sample write and read reproduced 16. Saving the project instead kept the prior file intact, but an array bounds exception led to a generic instruction to finish editing.

## Recovery

The existing incomplete-expression check now identifies a Data term awaiting samples. It also inspects the live horizontal, vertical, radial and angular children of products. The editor names the channel and term to load or remove, disables calculated views, and keeps editing available. An incomplete source cannot supply an export, a new operand or an old cached answer. A project save checks each distinct source during graph collection before serializing samples. A missing input names the affected channel, term and source when named. Complex text writes check readiness too.

An empty channel, an explicit Zero function, and a file of actual zeros still produce a valid signal. Successful loading or removing the term enables the views again. This changes no saved project fields or sample conventions.

## Local checks

On macOS arm64 with JDK 25.0.1, the clean applied patch passed 746 tests in 33 offline headless classes. The 14 additional cases all failed against the original source. The two focused classes passed 32 tests after the change.

- Selecting Data through both Swing palettes held Plot and FFT back. Loading generated zero samples or invoking the editor's Delete or Backspace binding restored them. Reopening those repaired projects reproduced zero.
- A saved source fed two levels of squared magnitude. After either source channel was replaced with an unloaded Data term the output, the source and its duplicate had no result. Failed replacement attempts preserved the earlier project and text bytes. The old project still gave 625. Loading real zeros or imaginary zeros restored the linked graph, with 256 or 81 after save and reopen.
- Tests include magnitude and phase labels, term 2 of a sum, all four product positions and a child replaced after computing the linked answer. Existing worker tests also cover cancellation, late completion, an invalid file and retry.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=SourceExpressionWorkflowTest,SampleLoadWorkflowTest test
```

## Desktop recovery

The full offline build passed 2,795 tests with none skipped. All 31
packaged desktop checks passed and the windows exited. In a
disposable 800 × 600 Swing window, select Data in the real channel,
choose Load Text File and cancel. Both Plot and FFT remained unavailable.
The editor named the term to load or remove. Saving over an existing
project after accepting the replacement warning gave the same repair
message and preserved every byte. Both sample export commands explained
that export was unavailable. Loading four actual zeros restored Plot
and FFT. Save Project and Open Project reopened the loaded Data term
with zeros intact. The same sequence passed for a 2 × 2 image.

Run `python3 scripts/check_desktop.py DataTerm` after packaging.
The check uses Swing actions in the running application and a temporary
folder. Physical input, speech and Windows remain separate.
