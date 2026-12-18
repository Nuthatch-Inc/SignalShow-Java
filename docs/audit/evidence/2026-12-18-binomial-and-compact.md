# Count distributions and compact editors

December 18, 2026. Local build from `584e007`, M4 Pro, JDK 25.

## Eight tosses per sample

Binomial Noise now shows **Mean (μ)**, **Trials (n)** and **Seed**.
At eight trials and mean two the probability is 0.25 and the variance is
1.5. The equation preserves that probability. Before the repair a student
could enter zero trials or a mean above the number of attempts. This could
produce a division by zero or a graph full of identical values with no
valid interpretation. The equation also rounded small probabilities away.

Set 100 trials and a mean of 50. Typing 250 now leaves the original samples
alone through all three digits. Committing makes one change, with mean 50
and probability 0.2. Reducing Trials to 20 then lowers the mean to 20.
The controls, histogram and samples agree. Counts outside 1 through 100000
trials and means outside 0 through n are rejected in project files.

[BinomialNoiseWorkflowTest](../../../src/test/java/signals/core/BinomialNoiseWorkflowTest.java)
compares all 4096 samples against independent Bernoulli trials or repeated
convolution of two-point distributions. Cases cross the change of method at
32 to 33 trials. Separate moment checks go through 100000 trials and test
both deterministic endpoints. Four invalid definitions left a good file intact.

## What a project will reopen

Through 32 trials the generator keeps the direct trial sequence. For larger
new examples it builds cumulative probabilities by the ratios on either
side of the mode, then searches the same table for each uniform draw.
No factorials or powers of tiny probabilities are needed. Poisson uses
the same bounded tail calculation.

For the compatibility exercise the earlier packaged build wrote five
projects with 1, 32, 33, 250 and 10000 trials, seed 7329, probability 0.25.
The new packaged reader opened, cloned, saved and reopened each one. All
128 values per project matched the earlier arrays. Older high-trial
examples retain the earlier method and its cost. New examples above 32
trials save a distinct built-in generator name within the existing project
format. Older builds will reject that name. Use the updated SignalShow
to edit them or export samples to exchange numerical results.

## Generation time

Local medians in milliseconds. Two warmups per case, one CPU thread,
seed 7329, probability 0.25. Timed the generator call through the returned
array. These measurements exclude repainting and file I/O.

| Samples | Trials | Earlier | New |
| ---: | ---: | ---: | ---: |
| 128 | 100000 | 100.030 | 0.407 |
| 4096 | 1000 | 33.846 | 0.688 |
| 4096 | 100 | 3.246 | 0.123 |
| 4096 | 8 | 0.284 | 0.289 |
| 65536 | 1000 | 542.371 | 1.883 |

For the last case thread allocations increased from 524360 to 526336
bytes. The eight-trial output was identical. New high-trial examples
preserve the distribution and use a different sequence.

## Coordinates and window size

At 800 × 600 the fixed Help and list area could push every parameter past
the right edge. A first layout change still cropped 18 pixels of the 1D
data plot. The two noise tabs now fit their available space, Help stacks
below the list and smaller editors have a scroll fallback. Narrow toolbars
keep all action names. The 2D name field, axes, grayscale limits and
parameters are visible together. Only the preview changes scale.

A 256-sample centered axis could mark +128 when the last sample was +127.
Floating-point stepping could also miss an endpoint. Six new cases in
[PlotTickTest](../../../src/test/java/signals/gui/plot/PlotTickTest.java)
failed before the repair. The indexed axes now choose labels within the
data first, then map them to pixels. The tests cover both origins, both
axes, two paddings and three preview sizes on eight grids from 1 to 1024.
The compact view leaves room between neighboring labels.

## Acceptance

All 2220 tests passed in the offline package. Five desktop checks ran in
separate disposable homes, one at a time. The [noise check](../../../scripts/NoiseDesktopCheck.java)
compared visible bounds with actual control rectangles at 800 × 600,
1024 × 800 and 1280 × 800. Both tabs, the typed edits, trial limits,
FFT and project reopening passed. Enlarging and shrinking the image
kept both custom grayscale limits and all 65536 Gaussian samples.
Image, cursor, peak and impulse checks passed again. These exercises
use component events, an Enter binding check and explicit commit.
Physical keyboard delivery, VoiceOver, other look and feels and Windows
remain separate. Next check image handle movement through release.
