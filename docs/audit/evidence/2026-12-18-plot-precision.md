# Editing a small Gaussian

December 18, 2026. Local JDK 25 on a Mac with an M4 Pro.
The package passed 2,148 tests. The [focused cases](../../../src/test/java/signals/core/PlotPrecisionWorkflowTest.java)
exercise the plot window, spinner, equation and sampled result.

## How the sign changed

With 128 samples, center 0, b = 16 and n = 2, set the peak to 0.001.
The editor gave the curve a vertical range from −1 to 1.001. Its full
height was about 0.14 pixel. A drag from row 149 toward 40 percent of
the peak reached row 150. This corresponded to −0.003086 and the editor
rounded it to −0.003. A direct gesture value of 0.0004 became zero in
both a 1D term and a 2D aperture.

The window now uses padding relative to the signal for small values.
Zero stays visible, and extremely small spans have a floor to keep the
pixel conversion finite. Axis labels use scientific notation for very
small steps. Very small residuals can now be visible, so read the scale.
A gesture sends the numeric value to the field and the spinner. Testing
a step of 0.1 after setting 0.0004 gave 0.1004. Lateral motion along
the amplitude line leaves the value alone. Release applies any final
movement exactly once before fitting the plot.

## Desktop exercise

Compile [PeakDesktopCheck](../../../scripts/PeakDesktopCheck.java) with
ProjectDesktopCheck and WaveDesktopCheck against the offline jar. Run in
a disposable home with the jar and those classes on the classpath.
The exercise loads the editor and Gaussian Help, drags the actual plot
with component events, opens FFT, saves and reopens each project.
The movement from peak to target went from one pixel to 152 in the
positive 0.001 case.

| Entered amplitude | Value at the final pixel |
| ---: | ---: |
| 1 | 0.4007168458781363 |
| 0.001 | 0.0004007168458781362 |
| 0.000001 | 4.007168458781363 × 10⁻⁷ |
| −0.001 | −0.0004014336917562725 |
| 0, lateral movement only | 0 |

Every real and imaginary sample was checked before and after reopening.
Each complex FFT component agreed with direct negative-exponent sums
divided by √128 within 10⁻¹³ times the absolute peak. The zero case
was exact. The eight impulse projects and ImageDesktopCheck also passed
on this package. The 2D precision regression used an aperture editor
component. It did not exercise a physical pointer or a screen reader.

Next inspect the cursor readouts, including small nonzero results and
rectangular image padding. They use a separate display path.
