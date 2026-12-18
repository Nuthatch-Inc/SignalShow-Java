package signals.gui.datagenerator;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;

import signals.functionterm.AnalyticFunctionTerm2D;
import signals.functionterm.ImageFunctionTerm2D;
import signals.gui.GUIDimensions;
import signals.gui.plot.InteractiveImageGraphic;

@SuppressWarnings("serial")
public class InteractiveFunctionTerm2DDisplay extends InteractiveImageGraphic implements AnalyticFunctionTerm2DEditor {

	private enum Guide {
		CENTER_X(true, false), CENTER_Y(false, false), WIDTH_X(true, true), WIDTH_Y(false, true);

		final boolean xAxis, extent;

		Guide(boolean xAxis, boolean extent) {
			this.xAxis = xAxis;
			this.extent = extent;
		}

		int pixel(MouseEvent e) {
			return xAxis ? e.getX() : e.getY();
		}
	}

	private static final Color WIDTH_COLOR = new Color(0, 154, 221);
	private static final Color WIDTH_HIGHLIGHT = new Color(0, 187, 255);

	private final EditAnalyticFunctionTerm2DInterface editor;
	private AnalyticFunctionTerm2D currentFunction;
	private Rectangle2D.Double centerBoxX, centerBoxY, widthBoxX, widthBoxY;
	private boolean linesOn;
	private Guide hover, drag;
	private int pressPixel, lastPixel;
	private double startValue;

	public InteractiveFunctionTerm2DDisplay(EditAnalyticFunctionTerm2DInterface editor) {
		super(GUIDimensions.largeImageThumbnailDimension);
		this.editor = editor;
		fitPreviewToEditor();
	}

	@Override protected void previewSizeChanged() {
		drag = hover = null;
		setDirty();
	}

	@Override public void createImageAxesPanel() {
		imageAxesPanel = new LinesImageAxesPanel();
		var mouse = new LinesMouseListener();
		imageAxesPanel.addMouseListener(mouse);
		imageAxesPanel.addMouseMotionListener(mouse);
	}

	@Override public void setIndices(int width, int height, boolean centered) {
		if (width != x_dimension || height != y_dimension || centered != zeroCentered) drag = hover = null;
		// The superclass refreshes the image once and calls setDirty for the new grid.
		super.setIndices(width, height, centered);
	}

	@Override public void setFunctionTerm(AnalyticFunctionTerm2D term) {
		if (currentFunction != term) drag = hover = null;
		currentFunction = term;
		setDirty();
		refreshView();
	}

	@Override public void removeNotify() {
		drag = hover = null;
		linesOn = false;
		super.removeNotify();
	}

	private double value(Guide guide) {
		double value = switch (guide) {
			case CENTER_X -> currentFunction.getCenterX();
			case CENTER_Y -> currentFunction.getCenterY();
			case WIDTH_X -> currentFunction.getWidth();
			case WIDTH_Y -> currentFunction.getHeight();
		};
		// ImageFunctionTerm2D places and crops whole pixels. Analytic shapes
		// accept fractional centers, half-extents and radii.
		return currentFunction instanceof ImageFunctionTerm2D ? (int)value : value;
	}

	@Override public void setDirty() {
		if (currentFunction == null || x_dimension <= 0 || y_dimension <= 0) return;
		double x = value(Guide.CENTER_X);
		double y = value(Guide.CENTER_Y);
		double width = currentFunction.hasWidth() ? value(Guide.WIDTH_X) : 0;
		double height = currentFunction.hasHeight() ? value(Guide.WIDTH_Y) : 0;
		if (currentFunction instanceof ImageFunctionTerm2D) {
			// Even pixel counts straddle the sample immediately below the
			// anchor and the anchor itself. Center the guides on that footprint.
			if ((int)width % 2 == 0) x -= .5;
			if ((int)height % 2 == 0) y -= .5;
			width /= 2;
			height /= 2;
		}
		double cx = sampleGrid.pixelX(x);
		double cy = sampleGrid.pixelY(y);
		centerBoxX = vertical(cx);
		centerBoxY = horizontal(cy);
		widthBoxX = currentFunction.hasWidth() ? vertical(cx + width * sampleGrid.xScale()) : null;
		widthBoxY = currentFunction.hasHeight() ? horizontal(cy - height * sampleGrid.yScale()) : null;
	}

	private Rectangle2D.Double vertical(double x) {
		return new Rectangle2D.Double(x - 4, 0, 8, plottingMath.getHeight());
	}

	private Rectangle2D.Double horizontal(double y) {
		return new Rectangle2D.Double(0, y - 4, plottingMath.getWidth(), 8);
	}

	@Override public void refreshView() {
		if (currentFunction != null && x_dimension > 0 && y_dimension > 0) {
			data = currentFunction.create(x_dimension, y_dimension, zeroCentered);
			display(data);
		}
	}

	private Rectangle2D box(Guide guide) {
		return switch (guide) {
			case CENTER_X -> centerBoxX;
			case CENTER_Y -> centerBoxY;
			case WIDTH_X -> widthBoxX;
			case WIDTH_Y -> widthBoxY;
		};
	}

	private Guide hit(MouseEvent e) {
		if (!linesOn || currentFunction == null) return null;
		Guide closest = null;
		double distance = Double.POSITIVE_INFINITY;
		for (Guide guide : Guide.values()) {
			var area = box(guide);
			if (area == null || !area.contains(e.getX(), e.getY())) continue;
			double offset = Math.abs(guide.pixel(e) - (guide.xAxis ? area.getCenterX() : area.getCenterY()));
			if (offset < distance) {
				closest = guide;
				distance = offset;
			}
		}
		return closest;
	}

	private class LinesImageAxesPanel extends ImageAxesPanel {
		@Override public void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (!linesOn || currentFunction == null) return;
			Graphics2D g2 = (Graphics2D)g;
			g2.setStroke(lineStroke);
			for (Guide guide : Guide.values()) {
				var area = box(guide);
				if (area == null) continue;
				boolean bright = guide == (drag != null ? drag : hover);
				g2.setColor(guide.extent ? (bright ? WIDTH_HIGHLIGHT : WIDTH_COLOR)
						: (bright ? Color.YELLOW : Color.ORANGE));
				if (guide.xAxis) {
					int x = (int)Math.round(area.getCenterX());
					g2.drawLine(x, 0, x, plottingMath.getHeight() - 1);
				} else {
					int y = (int)Math.round(area.getCenterY());
					g2.drawLine(0, y, plottingMath.getWidth() - 1, y);
				}
			}
		}
	}

	private void dragTo(MouseEvent e) {
		if (drag == null) return;
		int pixel = drag.pixel(e);
		if (pixel == lastPixel || pixel < 0 || pixel >= (drag.xAxis ? plottingMath.getWidth() : plottingMath.getHeight())) return;
		lastPixel = pixel;
		// Preserve the point where the student grabbed the line. A four-pixel
		// hit margin must not shift a fractional value on the first movement.
		double delta = (pixel - pressPixel) / (drag.xAxis ? sampleGrid.xScale() : -sampleGrid.yScale());
		boolean image = currentFunction instanceof ImageFunctionTerm2D;
		double next = startValue + (image && drag.extent ? 2 * delta : delta);
		if (image) next = Math.round(next);
		if (next == value(drag) || (drag.extent && next <= 0)) return;
		switch (drag) {
			case CENTER_X -> editor.setCenterX(next);
			case CENTER_Y -> editor.setCenterY(next);
			case WIDTH_X -> editor.setWidth(next);
			case WIDTH_Y -> editor.setHeight(next);
		}
	}

	private class LinesMouseListener extends MouseAdapter {
		@Override public void mouseMoved(MouseEvent e) {
			var next = hit(e);
			if (next != hover) {
				hover = next;
				repaint();
			}
		}

		@Override public void mousePressed(MouseEvent e) {
			if (e.getButton() != MouseEvent.BUTTON1 || e.isPopupTrigger()) return;
			drag = hit(e);
			if (drag != null) {
				pressPixel = lastPixel = drag.pixel(e);
				startValue = value(drag);
			}
		}

		@Override public void mouseDragged(MouseEvent e) {
			if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) dragTo(e);
		}

		@Override public void mouseReleased(MouseEvent e) {
			if (e.getButton() != MouseEvent.BUTTON1 || drag == null) return;
			try {
				// Swing may coalesce the final movement into this release.
				if (!e.isPopupTrigger()) dragTo(e);
			} finally {
				drag = null;
				hover = hit(e);
				repaint();
			}
		}

		@Override public void mouseEntered(MouseEvent e) {
			linesOn = true;
			repaint();
		}

		@Override public void mouseExited(MouseEvent e) {
			linesOn = false;
			hover = null;
			repaint();
		}
	}
}
