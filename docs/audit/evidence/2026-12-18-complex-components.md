# Reading real and imaginary values in both editors

December 18, 2026. M4 Pro, Java 25. A student using the Real operation saw Phase in
the expression. An absolute value applied separately to each channel used the same
symbol as the length of a complex number. There was no matching operation for the
signed imaginary coefficient. Four focused cases failed on the earlier version.

## Try one sample

Start with −3 + 4i. In a new 1D or 2D mathematical system, choose each unary
operation on this same source. The table gives the expected result.

| Choice | Result | What to look for |
| --- | --- | --- |
| Real | −3 | The negative sign stays. |
| Imaginary | 4 | Try 3 − 4i and read −4 on the real plot. |
| Conjugate | −3 − 4i | Only the sign of the imaginary part changes. |
| Magnitude | 5 | The distance from zero. |
| Squared Magnitude | 25 | The two squares add to 25. |
| Absolute Value | 3 + 4i | Each component becomes nonnegative. |
| Signum | −1 + i | The two signs remain separate. |
| Phase | 2.2143 radians | The point lies in the second quadrant. |

The operation name, expression, plot descriptor and Help now distinguish
these choices. Real and Imaginary produce a real signal on the source grid.
Projects containing a new editable Imaginary operation need this reader or
later. Previously sampled data retain their saved names.

## Comparison with Chirplet

Ran the corresponding eight 1D operations at `effabbf32` with real components
(−3, 3, −3, 3, −1, 0, 0, 0) and imaginary components (4, −4, −4, 4, 0, 1, −1, 0).
The results agree with the table and its sign changes. Phase has two conventions
worth knowing.

* For −1 + 0i Java shows −π. Chirplet shows π for positive zero and −π for
  negative zero. Those angles describe the same direction.
* Java sets each component with absolute value below 10⁻¹⁰ to zero before
  computing the displayed angle. At (10⁻¹¹, 10⁻¹¹), Java therefore shows 0
  while Chirplet gives π/4. Scaling a faint signal up before measuring it
  can recover the angle. The display rule does not apply to complex powers.

## Verification

`ComplexReadoutTest` covers signs, axes, quadrants and zero. It checks the
Swing HTML parser, both origins for the two extractions, clones, rectangular
images, file round trips and unchanged inputs. The complete offline Maven
package passed 2,353 tests with no skips. Eight checks passed against the jar
using `python3 scripts/check_desktop.py Components Fourier Circular Rotation Translate Project Image Wave`.

At 800 × 600, Components selected all eight choices in each packaged editor
and read the corresponding Help and results. It opened the plot, saved the
calculation, reopened independent inputs, checked all 32 + 128 coefficients
including a final negative one and returned to Imaginary in Edit. Each
window closed. Physical input, screen readers and Windows remain separate.
