# Mac desktop follow-up for BUG-060 through BUG-069

December 18, 2026. SignalShow-Java `a69e062`, executable JAR, JDK 25,
macOS arm64. The [image exercise](../../../scripts/ImageDesktopCheck.java)
runs inside the application process. It uses a visible Swing frame, a
temporary home and synthetic inputs. It installs known arrays and expressions
in the library so the components display independently checkable values.
It invokes visible Swing buttons, selects documents, operates a modal chooser,
waits for the actual worker and checks the output file independently. It
sends no external keystrokes or global mouse events.

| Issue | Observation in the packaged app |
| --- | --- |
| 060 | The quotient of a complex ramp multiplied by 2 + 3i and the original ramp gave 2 + 3i for all 512 samples, including 16 common zeros. |
| 061 | Raising −1 to power 256 gave 1 at all 512 positions. |
| 062 | A 128 × 64 image spanned −7 to −3 and −10 to −6. The enlarged Plot used both complete ranges and matched the expected grayscale at 16,384 positions to within just over one display level. |
| 063, 064 | The radial data covered radii 1 through 7. Opening Edit Real Part and using Duplicate kept two independent definitions with the expected linear ramp at 16,384 samples. |
| 065 | Load Image read a floating-point TIFF through a file chooser. Real and Threshold at 0.5 agreed with the signed fractional pixel formula and centered padding. Export Complex Samples produced both 128 × 128 channels. A separate text parser checked the dimensions, origin, row lengths and all 32,768 values. |
| 066 | On the wide corner-origin image the profile at y = 3 traced all 128 selected pixels within 1.5 display pixels. The plot contained exactly those row values. |
| 067 | The cursor followed Magnitude, Squared and Logarithm. Replacing the plot's source with a doubled grid in the same overview retained the correct reading. |
| 068 | A corner-origin impulse produced a centered 256 × 128 Phase Detour pattern. Each eight-column cell lit column four, indexed from zero. All 32,768 pixels matched. |
| 069 | Returning from a second image to the first restored the selected Histogram action and all 60 bin edges and counts. |

Two fixture corrections matter for reproduction. The rendered corner-origin
image has a displaced raster origin, so read each displayed pixel at its
scaled center including that displacement. A seven-sample span about 4
starts at 1, counting the center and three neighbors on either side.
The script uses the registered Real operation instance with its priority.

## Repeat

With the package already built and no other test instance running, use a
fresh destination for both command outputs. The Java source filenames are
independent of the package version. The following commands refer to the
local JAR name for this checkpoint.

```sh
classes=$(mktemp -d)
home=$(mktemp -d "$TMPDIR/swing-check-XXXXXXXX")
jar=target/signalshow-1.2.7.jar
javac -cp "$jar" -d "$classes" scripts/ProjectDesktopCheck.java scripts/ImageDesktopCheck.java
java -Duser.home="$home" -cp "$classes:$jar" ImageDesktopCheck
```

The shared launcher checks the disposable home before opening anything,
closes its own windows and fails on uncaught exceptions or a timeout.
Both the image check and the original project check passed separately.
Neither test process remained. These are in-process Swing checks. Physical
keyboard entry, accessibility services, monitor scaling and Windows remain
separate.
