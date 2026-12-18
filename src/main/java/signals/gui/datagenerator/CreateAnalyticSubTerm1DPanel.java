package signals.gui.datagenerator;

import java.awt.BorderLayout;

@SuppressWarnings("serial")
public class CreateAnalyticSubTerm1DPanel extends CreateFunctionTerm1DPanel {
	public CreateAnalyticSubTerm1DPanel(GUIEventBroadcaster broadcaster, GUIEvent.Descriptor modifiedDescriptor,
			boolean editable) {
		super(broadcaster, modifiedDescriptor, editable);
	}

	@Override public void constructorLayout() {
		setLayout(new BorderLayout());
		var pane = new FunctionEditingPane(editable ? selector : docWrapperPanel, getEditor());
		add(CreateSeparableFunctionTerm2DPanel.inTab(pane), BorderLayout.CENTER);
	}

	public void setIndices(double[] indices) {
		editor.setIndices(indices);
	}

	/** A radial profile uses half the samples but starts with the full image's width setting. */
	public void setDefaultWidthDimension(int dimension) {
		editor.setDefaultWidthDimension(dimension);
	}

	@Override public void GUIEventOccurred(GUIEvent e) {}
}
