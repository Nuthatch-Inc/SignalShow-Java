# Choosing a family for a new 2D signal

December 18, 2026. Choosing a new image from Real and Imaginary Parts
opened a panel of five icon buttons. Every button had an empty accessible
name and no tooltip. The short captions are part of the picture. In an
800 × 600 window the first button measured 114 × 106 for a 120 × 120
image. The native control asked for 136 × 132.

[CreateFunctionPart2DPanel](../../../src/main/java/signals/gui/datagenerator/CreateFunctionPart2DPanel.java)
now describes both multiplication choices in words and names Noise,
Image and Aperture. Each tooltip uses the same name. The panel keeps its
large margins when space allows and gives that space to the icons first.

- [The headless regression](../../../src/test/java/signals/core/CreationDefaultsWorkflowTest.java)
  failed at the first unnamed button before the change. It checks all five
  names, focusability and the space available at three panel sizes.
- [The packaged desktop exercise](../../../scripts/ImageDesktopCheck.java)
  alternated between the real and imaginary and magnitude and phase menus,
  requesting 800 × 600 and 1280 × 720 windows. All five buttons fit at each
  size, offered an accessible action and created the expected kind of term.
  The image action starts with a zero image and the aperture with a cylinder.
- Mac, JDK 25, 2,122 tests passed. The test checked Swing visibility and
  actions. It did not measure speech, physical Tab navigation or Windows
  styling. Windows smaller than the tested sizes can still clip the grid.
