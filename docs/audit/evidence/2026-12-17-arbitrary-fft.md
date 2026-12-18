# Imported signals and Fourier transforms · December 17, 2026

SignalShow now transforms the original sample grid of an imported curve or
image. The output retains both channels, dimensions and the selected origin.
The local headless suite passed 1,585 tests on macOS arm64 with JDK 25.0.1
and offline Maven 3.9.11. Packaged application and Windows checks remain open.

## BUG-088 · Imported lengths could stop the FFT

At `23e18e737342`, transforming a 95- or 96-sample curve or a 95 × 63 or
95 × 64 image read beyond the radix-2 coefficient table. A centered
one-sample transform also lost its sample in a half-array exchange.

Power-of-two axes keep the radix-2 transform. Other lengths use Bluestein's
algorithm. Only the internal convolution is padded. The transform reuses the
work arrays and transformed convolution kernel across one axis. Square images
can reuse them for the other axis too. Shared radix-2 tables store each root
once and use a concurrent cache. Each transform keeps its own scratch space.

## BUG-089 · The centered spectrum could have the opposite sign

A unit impulse at the origin of a centered 2 × 8 image gave −1 at every
unscaled frequency. The correct value is +1. Checkerboard multiplication
before and after the transform introduced a global sign when only one axis
had length two. Each axis now starts at coordinate zero and puts the output
back in physical order. The origin of a centered axis is sample ⌊N/2⌋
counted from the left or bottom. Image arrays remain top row first.

## Verification

- `ImportedFftWorkflowTest` writes and reads complex sample files, transforms
  a pair of impulses and checks each bin against the expected phase ramp.
  It saves and reopens the result and checks the inverse at both origins.
  A separate 65,537-sample delay checks the chirp calculation beyond the
  32-bit square limit.
- `MathSpectralOperationsTest` checks direct spatial sums for convolution,
  correlation and autocorrelation and independent Fourier sums for both
  directions and all three normalization settings. Cases include prime and
  composite lengths, singletons, mixed axes and short centered rectangles.
- `FourierViewWorkflowTest` switches between Plot and FFT in Swing. It checks
  the four displayed channels and frequency positions of a delayed 1D impulse.
  Editing both image channels updates the linked intensity and all four FFT
  channels on odd and mixed-size rectangles.
- A temporary direct-sum sweep used complex components drawn from [−1, 1)
  with `java.util.Random(6177 + sampleCount)`. It checked each length 1–191
  and all rectangles of width 1–17 and height 2–17 in both directions and
  origins, unscaled. Maximum absolute complex error across 1,852 transforms
  was 5.02 × 10⁻¹⁴.

The seven focused classes passed 172 tests in the same build.

```sh
mvn -o -Djava.awt.headless=true \
  -Dtest=ImportedFftWorkflowTest,MathSpectralOperationsTest,MathSpectralKernelsTest,FourierViewWorkflowTest,FilteringChainWorkflowTest,ComplexDataWorkflowTest,OperationResizeWorkflowTest test
mvn -o -Djava.awt.headless=true test
```

## Local performance

A temporary harness measured centered, unscaled forward transforms on an
Apple M4 Pro. Three pairs of JVMs ran the old and updated code with
`-Xms512m -Xmx512m`. Each run discarded 15 warm-up batches and measured 21.
Times are medians of the three run medians. Allocation uses the current
thread's allocated bytes divided by calls. The harness consumed a complex
output sample on every call. It excluded file I/O and painting.

| Samples | Calls per batch | Before, ms | After, ms | Allocation per call, bytes |
| --- | ---: | ---: | ---: | ---: |
| 1,024 | 128 | 0.01152 | 0.00889 | 49,378 → 32,952 |
| 128 × 64 | 8 | 0.13856 | 0.08331 | 811,736 → 134,408 |
| 512 × 256 | 1 | 2.43121 | 2.26517 | 12,716,312 → 2,109,752 |
| 95 | 128 | failed | 0.00558 | 11,528 |
| 96 | 128 | failed | 0.00455 | 11,560 |
| 95 × 63 | 8 | failed | 0.26714 | 111,112 |
| 95 × 64 | 8 | failed | 0.18932 | 108,392 |
| 511 × 257 | 1 | — | 9.46529 | 2,179,592 |
| 65,537 | 1 | — | 19.13671 | 10,486,088 |

The 512 × 256 medians ranged from 2.251 to 2.604 ms after the change
and 2.430 to 2.439 ms before it. The allocation saving there is clearer
than the speed difference. The next desktop check is to import a 95 × 63
image, switch origins, inspect FFT and reopen the saved result on both
packaged platforms. These measurements do not establish a maximum safe
file size or a frame rate.
