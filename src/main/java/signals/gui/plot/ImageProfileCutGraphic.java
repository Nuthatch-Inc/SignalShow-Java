package signals.gui.plot;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;

@SuppressWarnings("serial")
public class ImageProfileCutGraphic extends ImageCursorGraphic {

	Line2D.Double line;
	private boolean alongX;
	private int slope;
	private int interceptIndex;

	public ImageProfileCutGraphic(Dimension displayDimension) {
		super(displayDimension);
		lineStroke = new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
	}

	public void setYLine(int rise, int yIndexAtZero) {
		setLine(true, rise, yIndexAtZero);
	}

	public void setXLine(int run, int xIndexAtZero) {
		setLine(false, run, xIndexAtZero);
	}

	private void setLine(boolean alongX, int slope, int interceptIndex) {
		this.alongX = alongX;
		this.slope = slope;
		this.interceptIndex = interceptIndex;
		previewSizeChanged();
	}

	@Override protected void previewSizeChanged() {
		line = sampleGrid == null ? null : cut();
		repaint();
	}

	/** Clip the equation to the edges of the fitted cells, with the same centers as the cursor. */
	private Line2D.Double cut() {
		var grid = sampleGrid;
		double start = (alongX ? grid.firstX() : grid.firstY()) - .5;
		double end = start + (alongX ? grid.columns() : grid.rows());
		int span = alongX ? grid.rows() : grid.columns();

		if (slope == 0) {
			if (interceptIndex < 0 || interceptIndex >= span) return null;
		} else {
			double edge1 = (-.5 - interceptIndex) / slope;
			double edge2 = (span - .5 - interceptIndex) / slope;
			start = Math.max(start, Math.min(edge1, edge2));
			end = Math.min(end, Math.max(edge1, edge2));
			// A steep cut can cross the image between samples and select no pixels.
			if (Math.ceil(start) > Math.floor(end)) return null;
		}

		double intercept = (double)interceptIndex + (alongX ? grid.firstY() : grid.firstX());
		double a = slope * start + intercept;
		double b = slope * end + intercept;
		return alongX
				? new Line2D.Double(grid.pixelX(start), grid.pixelY(a), grid.pixelX(end), grid.pixelY(b))
				: new Line2D.Double(grid.pixelX(a), grid.pixelY(start), grid.pixelX(b), grid.pixelY(end));
	}

	@Override public void createImageAxesPanel() {
		imageAxesPanel = new ImageProfileCutPanel();
	}

	public class ImageProfileCutPanel extends ImageAxesPanel {
		@Override public void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (line == null) return;
			Graphics2D g2 = (Graphics2D)g.create();
			try {
				// The sample grid numbers pixel centers from zero. Java2D numbers their edges.
				g2.translate(.5, .5);
				g2.setStroke(lineStroke);
				g2.setColor(new Color(0, 187, 255));
				g2.draw(line);
			} finally {
				g2.dispose();
			}
		}
	}
}
