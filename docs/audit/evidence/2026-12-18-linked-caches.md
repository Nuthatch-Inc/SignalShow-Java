# Reading shared calculations and reclaiming samples

BUG-096 affected cached samples, linked output and repeated inputs. On
December 18 the full headless suite passed 1,736 checks in 31.053 seconds on
macOS arm64 with JDK 25.0.1, offline Maven 3.9.11 and a 512 MiB heap. Eleven
new cases exercise the correction.

## A cleared cache entry

The real, imaginary, magnitude, phase and linked output getters tested a soft
reference, then fetched its value a second time. A reference cleared between
those reads could return null. All five cases failed with a test reference
that clears itself after the first lookup. They now use the first value
directly. A later request rebuilds released data. The test models the timing
deterministically and makes no claim about garbage collector frequency.

## Reusing a result twice

Starting from the two-sample curve `[1, 1]`, each step added the preceding
result to itself. A counter around the source measured visits during an
initial calculation and again on each of ten cached reads. One request now
reuses the calculation for all references to it. A later request checks for
source edits again.

| Steps | Initial visits before | Cached visits before | Visits after, either case |
|---:|---:|---:|---:|
| 4 | 32 | 16 | 1 |
| 8 | 512 | 256 | 1 |
| 12 | 8,192 | 4,096 | 1 |
| 16 | 131,072 | 65,536 | 1 |

The retained test builds ten shared sums of a 2D input, checks the samples,
then edits the source and checks the new result. A temporary 96 MiB test JVM
also evaluated 24 successive negations of a 512 × 512 image and recovered
both original channels. The per-request lookup uses soft references so
earlier images can be reclaimed. A prototype that held all intermediate
images strongly exceeded this test heap.

## Reopening, editing and saving a shared calculation

A curve and a 2 × 2 image, each with both origins, were scaled and then
added to themselves. Reopening restored one shared input calculation
without evaluating it. Clearing the intermediate reference caused a
recalculation that preserved both channels. Editing the scale from 2 to −3
and changing the first source sample from 1 to 9 produced −54 in the
final real channel. A second save and reopen preserved the edited result.
Previously retained results and the original source remained unchanged.

The four reopening cases, seven other cache regressions, 110 project
checks and two temporary probes also passed together with a 96 MiB heap.

Run `mvn -o -Djava.awt.headless=true -Dtest=SampleCacheWorkflowTest,OperationEditingWorkflowTest,ProjectIOTest test`.
These checks cover the model and Swing components. Native repaint latency,
maximum project sizes and the length of generated equations remain outside
the measured scope.
