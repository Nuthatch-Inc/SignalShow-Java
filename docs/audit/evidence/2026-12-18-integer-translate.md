# Translate in whole samples, 18 December 2026

**Scope.** `unary1DList:TranslateOp1D`, `unary2DList:TranslateOp2D`, `usage-2d-translation-options` and the translation step of `gui-2d-shift-scale-chain`. Isolated headless Swing and generated projects on Java `70d145e`.

## What changed

The Java operations store signed integer shifts, and projects restore the saved value exactly. The old arrow moved each field from 0 to 0.1 while applying 0. An entry of −1.9 was accepted while applying and saving −1. The old Help also promised automatic wrapping and a single axis choice, a discrepancy first noted in [the earlier native check](2026-10-13-shift-scale.md).

Both dimensions now use whole-sample steps. Positive X moves right and positive Y moves up. The normal new-calculation default is zero fill. Selecting **wrap around** returns samples at the opposite edge. The result names give the requested distance, direction and boundary choice, including shifts longer than the signal. These names apply to recalculation. Previously sampled results keep their labels.

With a committed value of 1, typing −1.9 one character at a time previews −1 midway. Swing's normal invalid Enter feedback now also restores the preceding value and plot. Escape and leaving the field restore them too. A whole-valued entry such as −1.0 is accepted. Opening an existing shift larger than the usual ±100,000 range now extends that control to the saved value. Other operation controls keep their fractional steps. No project format or shift interpolation changed.

## Checks

- [OperationEditingWorkflowTest](../../../src/test/java/signals/gui/datagenerator/OperationEditingWorkflowTest.java) exercises the real calculator's 1D and 2D selectors, spinner actions, Enter and Escape key bindings, invalid typing, focus loss, wrap checkbox, both channels, linked intensity, result text and a saved project before and after further edits. A separate reopen check covers 165432 and −204800. On the old build the larger controls threw during construction.
- [MathTranslationSamplesTest](../../../src/test/java/signals/core/MathTranslationSamplesTest.java) independently scatters samples across eight shapes, including 95 by 64 and 64 by 95, exact periods, signed direction changes, partial overlap, both fill modes and the signed integer limits. It also checks the Help lesson, generated labels and preserved sampled labels. On the prior implementation five of seven selected assertions failed and two controls threw. All 15 new tests and the full isolated suite of 2,299 passed, including the existing Phase Detour checks.
- Separate compatibility run with generated version 3 files from the prior build. All 72 linked projects preserved both channels and the chosen shifts, wrap and origin on reopen and another save, covering 583,680 channel values across 95 samples, 95 by 63 and 95 by 64. Eight additional sampled results retained their previous `translate(math fixture)` labels, with unchanged values in both dimensions and origins.

## Performance

Direct row copies replace expanded images, intermediate matrices and repeated wrap loops. A 512 by 256 complex shift of (13, −7) took 0.814 ms before and 0.060 ms after with zero fill. Wrapped timing went from 0.403 to 0.062 ms. Calling-thread allocations fell from 8.42 and 6.31 MB respectively to 2.10 MB. A preliminary candidate run gave 0.176 and 0.070 ms. These are local medians of 13 batches of three calculations following 12 warm batches on an M4 Pro with JDK 25. No native window, display latency or physical keyboard was tested here.

`mvn -o -B -ntp -Djava.awt.headless=true -Dtest=MathTranslationSamplesTest,OperationEditingWorkflowTest,MathCoordinates1DTest,MathCoordinates2DTest,MathHologramTest,SeededSignalWorkflowTest test`

## Package and Chirplet comparison

The [desktop check](../../../scripts/TranslateDesktopCheck.java) exercised a 95-sample curve and a 32 × 16 image in an 800 × 600 Swing window. It stepped each axis, typed −1.9, rejected the fraction and restored 1, inspected the calculated data with both boundary choices, opened the result plot, saved a calculation and edited it after reopening. [FFT, Rotate and Translate](2026-12-18-fft-rotate-labels.md) passed together in the package.

Choose **wrap around** for Chirplet’s Shift behavior on whole samples. Positive X moves right and positive Y moves up on screen. When comparing raw arrays, reverse the order of rows between Java’s top-first raster and Chirplet’s framebuffer. The coordinate printed on a particular row can depend on the origin and axis convention. Java Translate uses whole samples. Chirplet also offers Fourier interpolation for a fractional 1D delay.
