# Poisson Noise from zero to 100,000

December 18, 2026. M4 Pro, JDK 25. All 2,188 tests and the packaged
noise, cursor and image desktop checks passed.

## What a student can try

Choose Poisson Noise in the real part of a new 128-sample function.
Set Seed to 7329. At a mean of zero, Histogram now shows a single bar
of height 128 centered on zero. Move the guide away from zero in Data
or Histogram. Set the mean to 4, then try 1,000 and 100,000. The
individual counts are whole numbers. A fractional mean is valid too.

The [desktop check](../../../scripts/NoiseDesktopCheck.java) opened the
lesson and exercised both tabs. It checked the one-bar geometry and
counted all 128 samples independently in every bin at means 0.0004,
4, 709, 1,000 and 100,000. It also compared the DC coefficient to
the sum divided by the square root of the length and reopened the
brightest project. Both dimensions use the same scalar algorithm. The [component tests](../../../src/test/java/signals/core/PoissonNoiseWorkflowTest.java)
also edit a 64 × 32 image and check project validation in both dimensions.

## Earlier behavior and compatibility

The old generator multiplied by exp(λ) and built a sum from the smallest
count for each sample. At λ = 709 an intermediate product overflowed.
The largest count in 65,536 samples was 663. At 1,000 both sides of the
loop comparison became infinite. A separate process given a single
sample failed to finish within 2.4 seconds.

The [generator](../../../src/main/java/signals/functionterm/PoissonNoiseFunctionTerm1D.java)
now builds one cumulative table per call. A weight of one at the mode
keeps the recurrence finite. Successive ratios decrease in each tail,
so a geometric sum bounds the discarded weight. A binary search uses
one uniform draw per sample. This follows the same probability law as
Chirplet. Their random streams differ.

The old and new counts agreed for 4,096 draws at each of eight means
between 0 and 700. High means where the old routine overflowed can
change when a project recalculates. Rates outside 0 through 100,000
are rejected, including in old projects. A failed save leaves the
prior file intact. This change applies to Poisson Noise. The separate
Poisson Process generates occupancy.

The editor now uses the same parameter path for plot drags and numeric
fields. The mean stays within bounds, including on release. The equation
shows 0.0004 accurately. A single observed integer formerly failed when
drawing tried to measure a gap from the missing second bin.

## Local timing and numerical checks

Fresh headless Java processes, seed 7329, two warmups per setting.
Median elapsed milliseconds for generating 65,536 doubles, including
table construction. The runs overlapped other tests on the Mac.

| Mean | Runs | Before | After | New sample mean | New sample variance |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 4 | 15 | 1.16 | 1.38 | 4.010 | 3.985 |
| 50 | 9 | 11.69 | 1.83 | 50.039 | 49.668 |
| 500 | 5 | 110.22 | 2.54 | 500.14 | 496.34 |
| 709 | 5 | 146.55 | 2.60 | 709.17 | 703.76 |
| 1,000 | 9 | single sample timed out | 2.56 | 1,000.20 | 992.44 |
| 100,000 | 9 | omitted due to overflow | 3.58 | 100,001.97 | 99,218.20 |

At mean 4 the small extra cost varied across runs. No speedup is
claimed there. At 100,000 the generating thread allocated 46,944 bytes
for a call returning 128 samples. A 1024 × 1024 run at the same mean
took 57.0 ms median across seven calls and allocated 8,434,472 bytes
including the 8 MiB output. Its sample mean was 100,000.33 and variance
100,053.57. Allocations are per call from the thread allocation counter,
not retained memory. The component tests check the count support,
mean and variance on 131,072 samples at six rates.

Compile NoiseDesktopCheck with ProjectDesktopCheck, ImageDesktopCheck
and WaveDesktopCheck against the packaged JAR, then run it with those
classes and JAR in a disposable home. It uses Swing actions and local
pointer events. Hardware input, Windows and spoken feedback remain open.
