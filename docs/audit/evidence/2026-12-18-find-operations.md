# Finding a calculation by the name on its label

December 18, 2026. Open a mathematical system and choose a binary
operation. In the list, Minus subtracts B from A. Elsewhere the same
calculation is called Difference. Searching for Difference used to show
no matches. The unary list showed Fourier Transform and searching for
FFT had the same problem.

## Search and selection

The earlier index missed 12 of the 68 operation entries and 12 of the
68 function entries when given each item's own full display name.
Sine inherited the Cosine name. Its computation still evaluated sine.
Both have a shared lesson, now with a four-sample example and an
explanation of why an incomplete cycle can have a nonzero mean.

Search accepts each display name, its prefixes and individual words.
The original names retain priority over alternative search words.
Typing “d” still finds Divide first. Both dimensions also accept Add,
Subtract, Multiply, the arithmetic symbols, Convolution and Correlation.
Locale-independent case conversion keeps the search box and index in
agreement on systems with a Turkish language setting.

The search index no longer runs a text scanner for every class. In one
local comparison with 18 warmups and 71 observations per build, median
time to construct all eight lists and indexes went from 0.437 to
0.162 ms. Median allocation on the calling thread went from 837,680
to 331,824 bytes. These are constructor measurements on this Mac,
excluding window creation, class loading and the first use of Help.

## Verification

All 17 new tests failed on the earlier code. After the change the
selector checks searched all 136 display names and every prefix without
missing a class or repeating a result. The targeted run passed 369 tests.
The full package passed 2,861 tests. All 32 desktop checks passed.

A separate packaged Swing exercise typed “Difference -” and “FFT”
character by character in earlier curve and image projects with both
origins. It found the right list entries, applied the difference,
displayed the matching product and reopened each changed project. FFT
displayed its normalization lesson. The two sinusoid choices reported
different names, displayed the shared Help and reopened with the expected
period-four samples within 10⁻¹². The same exercise exposed nonzero
floating-point residuals at 31 of 32 expected zeros. Signum gave 15 false values on the real sine and 16 on the real
cosine. For a real cosine, Invert reached 1.63 × 10¹⁶ at a mathematical
zero. This is a separate numerical issue from the search corrections.

The check used an isolated macOS application with local Swing events.
Physical keyboard and speech checks remain separate.
