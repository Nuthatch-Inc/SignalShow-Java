package signals.action;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;

import javax.swing.AbstractAction;

import signals.core.Core;
import signals.gui.SaveImageDialog;
import signals.io.ResourceLoader;

@SuppressWarnings("serial")
public class ScreenShotAction extends AbstractAction {
	
	static final String description = "Save Screen Shot…";
	static int numshots; 
	
	public ScreenShotAction() {
		
		 super( description, ResourceLoader.createImageIcon("/guiIcons/screenshot.png") );
	}

	public void actionPerformed(ActionEvent arg0) {

		Component content = Core.getGUI().getContent();
		if (content == null || content.getWidth() == 0 || content.getHeight() == 0) return;
		BufferedImage screenshot = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics graphics = screenshot.getGraphics();
		try {
			content.paint(graphics);
		} finally {
			graphics.dispose();
		}
		new SaveImageDialog(Core.getFrame(), "Save Screen Shot", screenshot, "screenshot" + ++numshots).display();
	}
}
