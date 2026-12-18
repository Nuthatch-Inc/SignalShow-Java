# Reaching the two factors and preview from the keyboard

December 18, 2026. Java SignalShow at `f812ea2`. Temporary generated signals and headless Swing.

At a 613×485 editor size, the 2D product editor placed its third parameter at x = 322 inside an area 283 pixels wide. The Gaussian width b and a radial chirp’s scale α each had a 0×0 visible area even after focus. At width 800 only 8 of the original 38 text pixels showed. The preview’s grayscale minimum was unreachable at the compact size.

The factors now use the same adaptive scrolling editor as ordinary 1D signals. At 613×485, b and α are fully visible at 40×16. The product preview can scroll to the entire 74×16 minimum field. Arrow keys still move between tabs. Control-Page Up and Control-Page Down continue to switch tabs while editing a number. Plain scrolling remains available.

Swing previously reported three empty tab names and 'Untitled' for every product in a Gaussian + cosine × constant expression. The tabs now name each factor and the preview, and each term’s accessible name includes its two functions. The visible mathematical symbols remain in the tab names and tooltips. HTML loading previously replaced the accessible context that held the Help pane name. The component now retains Function help or Operation help as its document changes.

The linked 2D complex chirp test uses the normal creation action and toolbar. The fixture supplies a content destination and a library repaint. At width 4 and second-factor amplitude 2, a sample one step right of the center gives 2 cos(π/16) + 2i sin(π/16). Both parts retain the settings after switching and returning. The equivalent editable Gaussian returns 2 exp(−π/16). The existing library refresh hook lets the test exercise the actual shared edits without opening a desktop window.

All eight new cases failed on the original code. The patch applied to a fresh copy and passed 561 tests in 22 suites, including operation editing, project and compound signal checks. VoiceOver, physical keyboard and Windows need separate checks. These results cover Swing’s component names, focus events, key maps, selected tabs, visible bounds and published values. The toolbar’s existing accelerator metadata was left untouched.

```sh
mvn -o -B -ntp -Djava.awt.headless=true -Dtest=ProductEditorKeyboardTest,AccessibleCreationWorkflowTest,AnalyticImageHandlesTest,CalculatorKeyWorkflowTest,ChirpEditingWorkflowTest,CompoundSelectionWorkflowTest,DataGeneratorSelectionTest,ImageEditingWorkflowTest,ImageInspectionWorkflowTest,ImageScaleReadoutTest,LibraryNavigationWorkflowTest,MathPolarCoordinatesTest,MathSampledPolarProfileTest,NoiseParameterWorkflowTest,OperationEditingWorkflowTest,ParameterEditorTest,PendingSourceViewWorkflowTest,PolarImageWorkflowTest,ProjectIOTest,ProjectParameterWorkflowTest,SincZeroWorkflowTest,TwoTermImageWorkflowTest test
```

For a packaged check, open the 2D XY Gaussian at 800×600. Focus the width, type 4, move to f(y) with Control-Page Down, set its constant to 2 and advance to the product preview. Focus the grayscale minimum, move back to f(y) and resize. Confirm the tab and setting survive. Repeat with the linked complex chirp and inspect f(r), f(θ), the product name and both expression channels. Check the operation Help name after switching from Fourier Transform to Threshold.

## Combined desktop build

After `0e93e73` the packaged build passed all 2,742 automated tests
and 29 desktop workflows. [ProductDesktopCheck](../../../scripts/ProductDesktopCheck.java)
opened an XY Gaussian and a linked complex chirp in one disposable
window. It went from a factor to the next tab, then to the grayscale
control and back via Swing’s own Control–Page Down and Control–Page Up
bindings. The active factor survived resizing from 800 × 600 to
1230 × 810 and back. Component names, visible bounds, the expression
row and the two numerical predictions above all passed. The Operation
help name also survived a change from Fourier Transform to Threshold.
The check calls Swing focus and keyboard handlers directly.
