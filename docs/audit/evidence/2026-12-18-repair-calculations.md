# Repair a linked calculation

December 18, 2026. Apple silicon Mac, JDK 25, baseline `3ef7b06`.
A student can leave a calculation unfinished and come back to it. The
editor now identifies the missing step and keeps the downstream link.

## BUG-125. An unfinished group still gave an answer

Create a mathematical system with two inputs in parentheses. Remove the
final closing parenthesis. The calculation previously ignored the opening
parenthesis. It kept showing a result even though Save Project rejected
the expression. A missing operator could also change how terms were paired.

[ExpressionSyntax](../../../src/main/java/signals/core/ExpressionSyntax.java)
now checks the sequence for both calculation and project I/O. An invalid
sequence stops before any input calculation. The editor explains which
input, operation or parenthesis needs attention. It keeps the tokens for
editing. Restoring the missing parenthesis brings the result back. Prefix
and postfix unary operations remain valid.

[Calculation tests](../../../src/test/java/signals/core/IncompleteCalculationTest.java)
check 11 incorrect sequences, cloning, preserving the previous file byte
for byte and repairing a grouped sum. For the two complex samples 1 + 2i
and 2 + 3i, the squared magnitudes of the doubled values were 20 and 52
after repair and again after a project round trip. A counted source was
read zero times before repair and once after, even though used twice.

## BUG-126. Returning to a calculation could fail after clearing its input

Use the result of one calculation in another. Clear the first and return
to the second. The 1D editor tried to read the length of a missing result.
The 2D thumbnail tried to read its width while painting. Both could fail
before a student could choose another input.

The strip now uses a placeholder when a linked calculation has no result.
The hint names the affected input. The student can fix the original
calculation or select a replacement. Copy becomes available again when
the calculation succeeds.

[Editor tests](../../../src/test/java/signals/gui/datagenerator/OperationEditingWorkflowTest.java)
exercise both dimensions, including small and large thumbnails, the
accessible repair message, blocked copies and replacement. The four new
editor cases originally reported two failures and two exceptions.
All 2,086 headless tests passed in the offline Maven package build.

The [packaged Swing exercise](../../../scripts/ProjectDesktopCheck.java)
adds a real 1D library round trip. It clears the upstream editor, returns
to the linked calculation, paints the frame, checks the visible hint and
both blocked export commands, then uses New Term in the upstream editor.
The downstream result and Copy became available with the same link.
The separate [image exercise](../../../scripts/ImageDesktopCheck.java)
also passed. Both ran in isolated temporary homes. These checks use Swing
actions within the test app. Physical input, speech and Windows need
separate verification.
