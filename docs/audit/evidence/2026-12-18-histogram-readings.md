# Histogram readings for curves and images

December 18, 2026. Tested in Java on the M4 Pro with JDK 25.

## Reproduce

1. Make 32 samples alternating between 1 − 2i and 3 + 2i. Open Histogram.
2. Read both rows. For the real part the mean is 2 and the standard deviation is 1. For the imaginary part they are 0 and 2. Change from 30 bins to 10. The statistics should stay the same. The counts for each channel should still add to 32.
3. Try one sample. Its deviation is zero. Try a large image with small real amplitudes and a much larger imaginary part in an 800 × 600 window. All four readings should fit. Point to a reading for the complete value.

## What changed

The display used a sample estimate with divisor N − 1. For step 1 it gave approximately 1.016 and 2.032. Like Chirplet, the display now treats all values of a channel as its whole population. Each channel gets its own row and each value has a descriptive accessible name. Scaling before squaring keeps amplitudes of ±10⁻²⁰⁰ and ±10²⁰⁰ measurable. Correcting the residual mean also recovers a deviation of 1 for two consecutive doubles starting at 2⁵³.

Repeatedly adding a bin width could put 0.3 on the wrong side of the displayed boundary. The cursor, counts and assignments now use a shared set of edges. Each bin includes its left endpoint. The last bin includes both endpoints. Axis labels use compact exponents at extreme scales and the tick loop respects the visible right limit.

## Verification

- The initial checks failed on the divisor, spread, accumulated edge error and an interval wider than the largest double. Checked values immediately to each side of the decimal boundaries, the endpoints and four bins across [−10³⁰⁸, 10³⁰⁸]. The last check exercises arithmetic only.
- An independent comparison generated 624 channels with 91,056 values across 13 sizes, eight scales and six patterns. The Java and Chirplet means matched. Standard deviations differed by at most two units in the last place.
- The focused plot and cursor run passed 62 tests. The desktop exercise uses 32 levels, a 512 × 256 complex image and one sample. It checks channel counts, full accessible values and label bounds before and after changing the bin count.
- Build offline with `mvn -o -B -ntp -Djava.awt.headless=true package`. With a display and no other SignalShow instances, run `python3 scripts/check_desktop.py Histogram Cursor`.

## Cost

Median time and thread allocation for a new histogram panel, toolbar and initial plot after six warmups and 15 trials. The inputs were 32 alternating samples or Gaussian images from a fixed seed. Painting, application startup and file reads are excluded.

| Samples | Before | After | Bytes before | Bytes after |
| --- | ---: | ---: | ---: | ---: |
| 32 | 0.937 ms | 0.935 ms | 68,528 | 70,744 |
| 512 × 256 | 1.975 ms | 2.175 ms | 69,224 | 75,016 |
| 512 × 1024 | 5.976 ms | 6.690 ms | 69,304 | 75,184 |

The largest case took about 0.7 ms longer. The extra work preserves small differences and gives both channels complete readings. The checks covered finite inputs and this Mac layout.
