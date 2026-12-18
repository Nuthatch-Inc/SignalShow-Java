# Editing imported samples and restored projects

On December 17, the focused headless suite passed all 292 checks with a 160 MiB
test heap. Twenty-three new regressions use synthetic signals and the plotting
and editing code. The tests run on macOS arm64 with JDK 25.0.1 and offline Maven
3.9.11. The heap cap bounds the test process and says nothing about the largest
image a desktop can edit.

## BUG-085 · A 2 × 2 image can freeze the editor

With either origin, the largest absolute coordinate of this preset is 1.
Rounding a quarter of it to an integer produced zero spacing. Event thread
samples repeatedly showed `PlottingMath.createTicksY` adding labels at one
position until the JVM ran out of memory.

Both indexed axes now use a minimum step of one sample. All four tick builders
stop when a step cannot advance by a pixel. `PlotTickTest` checks both
coordinates at either origin and a one-pixel panel during layout. Its formatter
limits the number of labels so a recurrence fails quickly.

## BUG-086 · Changing the origin could resize the signal

An imported 95 × 63 image displayed 2 × 2 in the editor. Toggling Zero-Centered
applied those values to the image and exposed BUG-085. A 95-sample curve also
lost its size. An odd centered axis spanning 95 samples mapped index +47 to
pixel 257.742 in a 256-pixel panel. The last pixel is 255.

The editor keeps the actual sizes in its selectors. Custom choices stay local
to the editor. The last axis index now follows from the first index and the
sample count. A single sample sits at the middle of the plot.

`ImportedSamplesEditingWorkflowTest` opens text samples and restored projects
in the Swing editors. It toggles both origins and compares both channels on
return for 95 samples and 95 × 63, 128 × 95 and 95 × 64 images. It checks
explicit changes back to presets, creation defaults and plot endpoints.

## BUG-087 · A renamed signal could retain its old label

Editing the Name field updated the descriptor but left the imported name in
the compact and long descriptions, a linked squared magnitude and the sample
export. The editor now discards a superseded label and invalidates cached
descriptions when the name changes. Assigning the same name keeps the current
version.

The workflow test renames both a curve and an image, reopens their text
exports and reopens projects containing the linked operation. It checks the
new labels and compares the exported real and imaginary channels.

## Verification boundary

The focused run also covered project I/O, sample and image files, creation
defaults, accessible controls, profile and Fourier views, principal square
root and operation editing. Rerun the new cases with
`mvn -o -Djava.awt.headless=true -DargLine=-Xmx160m -Dtest=ImportedSamplesEditingWorkflowTest,PlotTickTest test`.

The tests replace the desktop content and list-refresh callbacks. Check
native menus, focus, displayed labels and repainting on packaged macOS and
Windows builds. These checks cover editing and display of arbitrary sizes.
Fourier transform behavior at those sizes requires separate numerical tests.
