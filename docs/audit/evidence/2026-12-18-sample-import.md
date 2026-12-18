# Loading samples in the Data editors

The local headless run on December 18 passed all 390 checks, including
38 new reader cases and eight new Swing cases. Fixtures use synthetic
numbers and images. This covers the selected file through the plot and
an editable project round trip. Native file selection, keyboard focus
and other operating systems still need a desktop pass.

## BUG-116 · A blank curve looked like a zero signal

The old reader returned one zero for an empty file. A word after two
readings raised an uncaught input mismatch. The reader now requires at
least one finite value. The editor identifies an invalid sample by its
one-based position and allows a retry without changing the term or
the last successful directory. Tests retain local number conventions,
including US and German grouping, decimal commas and signed exponents.

The Data editor still centers five values on eight stored samples.
Readings 1 through 5 become `0 1 2 3 4 5 0 0`. A factor of 1.5 around
position 1 on a centered 16-point grid reports 13 positions including
zeros. Choosing a span of five reports five. The separate complex file
format keeps its own header, dimensions, origin and two channels.

## BUG-117 · Invalid dimensions and pixel counts escaped detection

An empty image file raised a missing-token exception. A zero width
created a one-pixel image. A 2 × 2 text image with three pixels ran
past the end of the array and a fifth pixel disappeared silently.
The reader now checks positive dimensions, exact counts and the padded
allocation before updating the term. Both image loaders check the
square grid against Java array limits and a quarter of the maximum
heap in bytes, as in the complex reader. A 3 × 2 example preserves
top-first rows with a zero column on the right and a zero row above
and below. Grayscale samples keep their depth. Color uses red.

## BUG-118 · Reads blocked Swing

The two text loaders parsed the entire file as boxed doubles on the
event thread. Image decoding also ran there. A cancellable worker now
reads arrays away from the event thread. Text reads check interruption
between bounded chunks, image conversion between rows. A decoder can
finish an internal read after cancellation. The editor discards late
results, including those for a previously selected term.

A local probe read a single line of 131,071 values. For each integer i
from 0 through 131,070, append the decimal representation of
`(i % 13) - 6`, the string `.125` and a space. Compare Scanner, a boxed
list and centerAndPad1D with TextImport.read1D on the same file.
Both store 131,072 values. The medians below cover five complete reads
in each of three fresh JVMs per method, including each first read.

| Reader | Median elapsed | Median allocated per read |
| --- | ---: | ---: |
| Original | 83.90 ms | 448,909,216 bytes |
| New | 6.23 ms | 15,773,592 bytes |

System.nanoTime measured local reads and padding. ThreadMXBean counted
bytes allocated on the reading thread. These figures exclude file
selection, plotting and project I/O. Allocation differs from live heap.

## BUG-119 · Loading replaced edits and could leave the old plot visible

A new model replaced the selected term on success. Switching from a
loaded curve to an empty one could leave the previous plot in place.
Load now attaches samples to the same empty term and refreshes the
dependent controls. Tests change amplitude, center and span or factor
while a read is pending. A malformed 2D file followed by a retry retains
edits. Both text and color image workflows reopen with the stored
samples, parameters and evaluated arrays intact.

## Repeat the focused checks

macOS arm64, JDK 25.0.1, offline Maven 3.9.11.

```sh
mvn -o -Djava.awt.headless=true -Dtest=ImageImportWorkflowTest,ImportedImageEditingWorkflowTest,ImportedSamplesEditingWorkflowTest,MathSampledPlacementTest,ProfileWidthWorkflowTest,MathSampledPolarProfileTest,TextImportTest,SampleLoadWorkflowTest,ProjectIOTest,MathDataScalingTest,SampledImageOpeningWorkflowTest,ComplexDataWorkflowTest test
```
