package signals.gui;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

import javax.swing.Action;
import javax.swing.JFrame;

import signals.io.ImageWriter;
import signals.io.ImageWriter.ImageType;
import signals.io.OutputFile;

@SuppressWarnings("serial")
public class SaveImageDialog extends SaveDialog {

	private BufferedImage image;

	public SaveImageDialog(JFrame frame, String title, BufferedImage image, String defaultName) {
		super(frame, title, defaultName, false, formats());
		okAction.putValue(Action.NAME, "Save");
		this.image = image;
	}

	static ImageType[] formats() {
		return new ImageType[] { ImageType.PNG, ImageType.TIFF, ImageType.JPG, ImageType.BMP };
	}

	@Override
	List<OutputFile> outputs() throws IOException {
		return List.of(ImageWriter.imageOutput(options.destination(null), image, options.type()));
	}

	@Override
	public void dispose() {
		super.dispose();
		image = null;
	}
}
