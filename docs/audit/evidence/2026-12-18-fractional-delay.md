# Delaying a signal by part of a sample

December 18, 2026. Implemented in the Java checkout after `00442a6` for comparison with Chirplet’s 1D Shift using the same periodic boundary and negative Nyquist convention. All checks use generated data.

## Try it in SignalShow

1. Make a real 32-sample cosine of period 8. Choose New 1D Mathematical System → Choose a unary operation → Fractional Delay.
2. Start with 0.5. The samples on either side of the new peak both read about 0.92388. Two delays of 0.5 move the peak by one index.
3. Try −2.75. Save Project, open that copy and enter 1. Check that the first calculation keeps its own value.
4. For the alternating sequence 1, −1, 1, −1, keep the default 0.5 and inspect the imaginary channel. It reads 1, −1, 1, −1. The real part is zero.

Whole distances use the existing circular permutation. Fractional distances rotate each Fourier coefficient by −2πfd for f in cycles per sample and delay d. The even grid has just one endpoint, at f = −0.5. Its sine term couples the real and imaginary channels. Keeping the other frequencies separate prevents a large signal in one channel from obscuring a weak one in the other. The sign of the delay agrees with both origin settings. Translate retains its whole-sample control, zero-fill default and wrap option for 1D and 2D. The new operation uses the existing 1D menu, parameter editor and project settings.

## Evidence

- The time-domain check uses the closed form of the periodic interpolation kernel, independently of the FFT. It covers ten sizes from one sample through 256, both origins, forward and backward shifts, integer equivalence and inverse pairs. A separate check follows a 10³⁰⁰ channel alongside a 10⁻²⁹⁰ channel. Repeated transforms can pass a rounding residual at the Nyquist frequency to the other channel.
- Direct comparison with Chirplet on 17 lengths from 1 to 4,096, six input families and 11 signed shifts covered 1,122 records and 874,104 real or imaginary values. All 238,392 whole-shift values matched exactly. The largest absolute difference divided by the largest input or reference component in its record was 1.99 × 10⁻¹⁵ or less. This measures record-relative error, not relative error at an isolated zero.
- The editor check selects the operation, changes the sign, checks Intensity after each edit, saves and reopens, then sets delay to zero. The packaged desktop check uses an 800 × 600 window and follows steps 1, 3 and 4 including result labels and Help.

## Timing

JDK 25 on M4 Pro with a 512 MiB heap. Median of 19 batches after 14 warmups. Each batch used max(1, floor(32768 / length)) delay calculations on a fixed random input. Times include the Fourier setup and output buffers and exclude drawing. The first pass used a separate inverse plan. The final pass reuses a forward transform of the conjugated spectrum and takes the real part.

| Complex samples | First pass | Final | First bytes | Final bytes |
| ---: | ---: | ---: | ---: | ---: |
| 95 | 0.018 ms | 0.016 ms | 23,872 | 13,912 |
| 4,096 | 0.193 ms | 0.180 ms | 295,344 | 229,672 |
| 8,192 | 0.421 ms | 0.495 ms | 590,256 | 459,048 |
| 65,535 | 57.93 ms | 45.28 ms | 13,107,776 | 7,864,664 |
| 65,536 | 6.78 ms | 6.81 ms | 4,719,024 | 3,670,312 |

Allocation fell at all five lengths. Timing varied, especially at powers of two. The 65,535-point example requires Bluestein convolution. A whole shift there took 0.077 ms.

Run `mvn -o -B -ntp -Djava.awt.headless=true package`. With a display and all other SignalShow windows closed, run `python3 scripts/check_desktop.py Delay Translate`.
