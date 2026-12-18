# When Enter changes a complex image

December 18, 2026. Mac desktop, packaged Java application and JDK 25.
The [earlier observation](2026-10-13-filtering.md) prompted a check of
the Constant image editor. Live edits passed the full angle along.
Pressing Enter in the underlying spinner published its formatted text
again. In the US, German and French tests, 0.927295218 became 0.927.

[ParameterEditor](../../../src/main/java/signals/gui/ParameterEditor.java)
now formats editable doubles with enough digits to read them back.
Very small and large numbers use scientific notation. The text field
still accepts localized groups, plain digits and decimal fractions.
German 0.125 can no longer become 125. For ambiguous grouped inputs
such as German 1.234, local grouping still takes precedence. Use the
local decimal mark to enter a fraction. Plot labels retain their own
display precision. Mouse handles that supply an already rounded value
are a separate question.

## Checks

1. The [numeric regressions](../../../src/test/java/signals/gui/ParameterEditorTest.java)
   cover French, German and US decimal formats, a second commit, strict
   integer bounds, signed zero, very small values and stepping from
   zero to 0.3 in tenths and back. Previously the third step returned
   no value. A separate seeded round-trip check used 10,000 finite values
   per locale in those three formats plus Italian, Swedish, Egyptian
   Arabic, Hindi and simplified Chinese. All 80,000 retained their value.
2. The [accessible edit](../../../src/test/java/signals/core/AccessibleCreationWorkflowTest.java)
   updated an existing Real operation on a 64 × 128 image. Changing between
   Magnitude and Phase retained both angles.
3. The [desktop check](../../../scripts/ImageDesktopCheck.java) selected
   the labeled amplitude in Edit Phase for a 128 × 64 library duplicate
   of a constant magnitude of five. It committed the angle of 3 + 4i,
   switched parts, linked Real and saved and reopened the project through
   the menus. It repeated the sequence with the reopened source and
   −3 + 4i. The maximum absolute component error across all input and
   result samples was 8.89 × 10⁻¹⁶ or less.
4. The package passed 2,121 tests with no skips or failures. The image
   probe used disposable files, application actions and Swing commit calls.
   Physical keyboard, speech and Windows checks remain open.
