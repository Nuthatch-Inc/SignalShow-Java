package signals.gui.datagenerator;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;

import signals.core.BinaryOperation;
import signals.core.CombineOpsRule;
import signals.core.Core;
import signals.core.Deconstructable;
import signals.core.Function;
import signals.core.FunctionProducer;
import signals.core.Function2D;
import signals.core.FunctionFactory;
import signals.core.Operation;
import signals.core.OperatorSystem;
import signals.core.Savable;
import signals.core.UnaryOperation;
import signals.gui.ParameterEditor;
import signals.gui.ResizablePane;

@SuppressWarnings("serial")
public abstract class CreateOperationSystemPanel extends JPanel implements GUIEventListener, Savable, ResizablePane, Deconstructable {

	// broadcasts events for this part of the interface
	GUIEventBroadcaster broadcaster;

	CreateOperationPanel operationPanel;
	protected OperationCalculator calculator;

	CreateOperationPanel unaryOperationPanel, binaryOperationPanel;
	protected FunctionSelectorPanel functionSelectorPanel;

	protected CardLayout layout;
	protected static final String UNARY_PANEL = "unary";
	protected static final String BINARY_PANEL = "binary";
	protected static final String BLANK_PANEL = "blank";
	protected static final String FUNCTION_PANEL = "function";
	protected JPanel contentPanel;

	boolean initialized;

	OperatorSystem system;

	// Preview panel for showing operation output
	OperationPreviewPanel systemPreviewPanel;
	JButton saveButton;
	private final JLabel resultHint = new JLabel();
	private final JButton editGroup = new JButton("Edit operation");
	private Long previewId;
	private final JPanel startChoices = new JPanel(new GridLayout(0, 1, 0, 8));

	public CreateOperationSystemPanel(OperatorSystem system) {
		this(system, false); // Default to 1D mode
	}

	public CreateOperationSystemPanel(OperatorSystem system, boolean is2D) {

		// create the event broadcaster
		this.system = system;
		broadcaster = new GUIEventBroadcaster();
		broadcaster.addGUIEventListener(this);

		// create three panels for the content panel (use card layout)
		contentPanel = new JPanel();
		layout = new CardLayout();
		contentPanel.setLayout(layout);

		JPanel blankPanel = new JPanel(new GridBagLayout());
		blankPanel.add(startChoices);
		editGroup.setVisible(false);
		editGroup.addActionListener(event -> {
			int column = calculator.groupOperatorColumn();
			if (column < 0) return;
			calculator.list.setSelected(column);
			unaryOperationPanel.selector.textField.requestFocusInWindow();
		});
		blankPanel.add(editGroup);
		createUnaryPanel();
		createBinaryPanel();
		createFunctionSelectorPanel();

		// Wrap the function selector scroll pane in a fixed-width panel
		JScrollPane functionScrollPane = new JScrollPane(functionSelectorPanel);
		JPanel functionPanelWrapper = new JPanel(new BorderLayout()) {
			@Override
			public Dimension getPreferredSize() {
				return new Dimension(400, super.getPreferredSize().height);
			}

			@Override
			public Dimension getMaximumSize() {
				return new Dimension(400, Integer.MAX_VALUE);
			}

			@Override
			public Dimension getMinimumSize() {
				return new Dimension(400, 100);
			}
		};
		functionPanelWrapper.add(functionScrollPane, BorderLayout.CENTER);

		contentPanel.add(blankPanel, BLANK_PANEL);
		contentPanel.add((JComponent) unaryOperationPanel, UNARY_PANEL);
		contentPanel.add((JComponent) binaryOperationPanel, BINARY_PANEL);
		contentPanel.add(functionPanelWrapper, FUNCTION_PANEL);

		saveButton = new JButton("Copy Result to Library");
		saveButton.setToolTipText("Keep a separate copy of the current samples.");
		saveButton.addActionListener(event -> {
			finishEditing();
			Function result = getFunction();
			if (result != null) calculator.getLibrary().addItem(copySamples(result));
		});

		JButton clearButton = new JButton("Clear");
		clearButton.addActionListener(new ActionListener() {

			public void actionPerformed(ActionEvent e) {

				clear();

			}

		});

		createCalculator();
		// Present the same two starting actions as the calculator icons.
		var input = new JButton("Choose an input");
		input.addActionListener(event -> {
			calculator.getActionMap().get("new").actionPerformed(event);
			if (functionSelectorPanel.selectedButton != null)
				functionSelectorPanel.selectedButton.requestFocusInWindow();
		});
		var unary = new JButton("Choose a unary operation");
		unary.setToolTipText("Start with an operation on one input, such as FFT.");
		unary.addActionListener(event -> {
			calculator.getActionMap().get("newUnary").actionPerformed(event);
			unaryOperationPanel.selector.textField.requestFocusInWindow();
		});
		boolean hasInput = !functionSelectorPanel.buttons.isEmpty();
		calculator.setInputsAvailable(hasInput);
		if (!hasInput) {
			input.setEnabled(false);
			unary.setEnabled(false);
			String menu = is2D ? "2D" : "1D";
			String hint = "Create a signal in the " + menu + " menu, then return to this calculation.";
			// The input card can also appear for a retained link whose original
			// library entry has been removed. Its result can still be copied.
			for (var panel : new JPanel[]{startChoices, functionSelectorPanel}) {
				var message = new JLabel("<html><body width='180'>" + hint + "</body></html>");
				message.getAccessibleContext().setAccessibleName(hint);
				panel.add(message);
			}
		}
		startChoices.add(input);
		startChoices.add(unary);

		JPanel buttonPanel = new JPanel();
		buttonPanel.add(saveButton);
		buttonPanel.add(clearButton);

		JPanel upperPanel = new JPanel(new BorderLayout());
		upperPanel.add(calculator, BorderLayout.CENTER);
		upperPanel.add(buttonPanel, BorderLayout.SOUTH);

		// Create system-level preview panel
		systemPreviewPanel = new OperationPreviewPanel(is2D);

		// Share a single editorHolder between both operation panels.
		// updateEditor() writes to editorHolder, so both panels will
		// populate the same right-column area.
		JPanel sharedEditorHolder = new JPanel(new BorderLayout());
		unaryOperationPanel.editorHolder = sharedEditorHolder;
		binaryOperationPanel.editorHolder = sharedEditorHolder;

		// Right column: parameter editor on top, preview plots below
		JPanel rightColumn = new JPanel(new BorderLayout());
		var settings = new JPanel(new BorderLayout());
		settings.add(sharedEditorHolder, BorderLayout.NORTH);
		resultHint.setVisible(false);
		settings.add(resultHint, BorderLayout.SOUTH);
		rightColumn.add(settings, BorderLayout.NORTH);
		if (is2D) {
			// Keep the parameter editor visible while allowing access to both full
			// image previews when the window is too short to show them together.
			JScrollPane previewScrollPane = new JScrollPane(systemPreviewPanel) {
				@Override public Dimension getPreferredSize() {
					var size = super.getPreferredSize();
					// Reserve the vertical bar before measuring the two stacked images.
					// Otherwise showing it also cuts off the right edge of both scales.
					size.width = getViewport().getView().getPreferredSize().width
							+ getVerticalScrollBar().getPreferredSize().width;
					return size;
				}
			};
			previewScrollPane.setBorder(null);
			rightColumn.add(previewScrollPane, BorderLayout.CENTER);
		} else {
			rightColumn.add(systemPreviewPanel, BorderLayout.CENTER);
		}

		// Center area: selector content on left, right column on right
		JPanel centerArea = new JPanel(new BorderLayout());
		centerArea.add(contentPanel, BorderLayout.CENTER);
		centerArea.add(rightColumn, BorderLayout.EAST);

		setLayout(new BorderLayout());
		add(upperPanel, BorderLayout.NORTH);
		add(centerArea, BorderLayout.CENTER);
		setSystem(system);
		initialized = true;

		// Loading the expression suppresses selection events. Present its current
		// selection now, including the input picker and the result preview.
		calculator.updateDependents();

	}

	// A click can replace an editor before Swing sends its permanent focus loss.
	// Let the current operation publish its last change while its listeners still
	// invalidate the preview and any downstream results.
	void finishEditing() {
		if (initialized && operationPanel != null) finishEditors(operationPanel.editorHolder);
	}

	private static void finishEditors(Component view) {
		if (view instanceof ParameterEditor field) {
			field.finishEdit();
		} else if (view instanceof JSpinner spinner && spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
			try {
				spinner.commitEdit();
			} catch (ParseException invalid) {
				editor.getTextField().setValue(spinner.getValue());
			}
		} else if (view instanceof Container group) {
			for (Component child : group.getComponents()) finishEditors(child);
		}
	}

	@Override
	public void deconstruct() {
		finishEditing();
		initialized = false;
		system = null;
		calculator.deconstruct();
		functionSelectorPanel.deconstruct();
		systemPreviewPanel.clearPreview();
	}

	public void setSystem(OperatorSystem system) {

		this.system = system;
		calculator.setSystem(system);
		ArrayList<FunctionProducer> functionList = system.getInputList();
		ArrayList<Operation> operationList = system.getOpList();
		CombineOpsRule rule = system.getCombineOpsRule();
		calculator.setList(functionList, operationList, rule);
	}

	/** The editor publishes every change to its library system before previewing it. */
	public Function getFunction() {
		return system == null ? null : system.getFunction();
	}

	/** A one-input calculation can return its source directly. A new library
	 * entry must not share that source or the cached calculation's arrays. */
	private static Function copySamples(Function result) {
		double[] real = result.getReal().clone(), imaginary = result.getImaginary().clone();
		String label = result.getCompactDescriptor();
		return result instanceof Function2D image
				? FunctionFactory.createFunction2D(real, imaginary, image.isZeroCentered(), label,
						image.getDimensionX(), image.getDimensionY())
				: FunctionFactory.createFunction1D(real, imaginary, result.isZeroCentered(), label);
	}

	public abstract void createUnaryPanel();

	public abstract void createBinaryPanel();

	public abstract void createCalculator();

	public abstract void createFunctionSelectorPanel();

	public void clear() {
		calculator.removeAllItems();
		// Keep the library object and its downstream links attached to this editor.
		saveStateToModel();
	}

	public void setupCorrectPanel(Object newTerm) {

		if (newTerm instanceof UnaryOperation) {

			operationPanel = unaryOperationPanel;
			layout.show(contentPanel, UNARY_PANEL);

		} else if (newTerm instanceof BinaryOperation) {

			operationPanel = binaryOperationPanel;
			layout.show(contentPanel, BINARY_PANEL);

		}

	}

	public void setListExisting(Object value) {

		setupCorrectPanel(value);
		if (value instanceof Operation) {

			operationPanel.setListExisting((Operation) value);

		}
	}

	public void setListNew(Object value) {

		setupCorrectPanel(value);
		if (value instanceof Operation) {

			operationPanel.setListNew((Operation) value);

		}

	}

	public void saveStateToModel() {

		var inputs = calculator.getFunctionList();
		var opList = calculator.getOperationList();
		int[] rule = calculator.getCodeList();
		system.setEditorColumn(calculator.getSelectedIndex());
		editGroup.setVisible(calculator.groupOperatorColumn() >= 0);
		startChoices.setVisible(rule.length == 0);
		if (rule.length == 0) layout.show(contentPanel, BLANK_PANEL);
		unaryOperationPanel.editorHolder.setVisible(unaryOperationPanel.isVisible() || binaryOperationPanel.isVisible());
		// Selection events and leaving Edit also reach here. Replacing a list
		// evicts the cached result, even when the expression hasn't changed.
		if (!inputs.equals(system.getInputList()) || !opList.equals(system.getOpList())
				|| !Arrays.equals(rule, system.getCombineOpsRule().getInfix())) {
			system.setInputList(inputs);
			system.setOpList(opList);
			system.setCombineOpsRule(new CombineOpsRule(rule, opList));
			refreshLibrary();
		}
		// Still check for a new revision of a linked input.
		updateSystemPreview();
	}

	/** Refresh the desktop-owned library after publishing an edit. */
	protected void refreshLibrary() {
		Core.getFunctionList().refresh();
	}

	/**
	 * Updates the system preview panel with the current output
	 */
	protected void updateSystemPreview() {
		if (systemPreviewPanel != null) {
			resultHint.setVisible(false);
			try {
				Function output = getFunction();
				if (output != null && previewId != null && previewId == output.getID()) return;
				systemPreviewPanel.updatePreview(output);
				previewId = output == null ? null : output.getID();
				if (output == null) explainMissingResult();
				saveButton.setEnabled(output != null);
			} catch (Exception e) {
				// If we can't generate output, clear the preview
				previewId = null;
				systemPreviewPanel.clearPreview();
				saveButton.setEnabled(false);
			}
		}
	}

	private void explainMissingResult() {
		var rule = system.getCombineOpsRule();
		if (rule.getInfix().length == 0) return;
		String text = rule.getProblem();
		if (text == null && system.getUnavailableInput() != 0) {
			text = "Input " + system.getUnavailableInput()
					+ " has no result. Finish the linked calculation or choose another input.";
		}
		if (text == null && rule.getSizeMismatch() != null) {
			text = "Input sizes differ (" + rule.getSizeMismatch()
					+ "). Choose Align coordinates or match the sizes.";
		}
		if (text == null) return;
		resultHint.setText("<html><body width='212'>" + text + "</body></html>");
		resultHint.getAccessibleContext().setAccessibleName(text);
		resultHint.setVisible(true);
	}

	@Override
	public void sizeChanged() {
		// Propagate resize event to preview panel
		if (systemPreviewPanel != null) {
			systemPreviewPanel.sizeChanged();
		}
	}

	public void GUIEventOccurred(GUIEvent e) {

		if (!initialized)
			return;
		if (e.getSource().equals(this))
			return;

		switch (e.getDescriptor()) {

			case NEW_SELECTED: // comes from calculator

				finishEditing();
				setListNew(e.getValue(0));
				saveStateToModel();

				break;

			case EXISTING_SELECTED: // comes from calculator

				finishEditing();
				setListExisting(e.getValue(0));
				saveStateToModel();

				break;

			case NON_SELECTED: // comes from calculator

				finishEditing();
				layout.show(contentPanel, BLANK_PANEL);
				saveStateToModel();

				break;

			case SELECTED_CODE1:

				finishEditing();
				layout.show(contentPanel, FUNCTION_PANEL);
				functionSelectorPanel.setCurrentFunction((FunctionProducer) e.getValue(0));
				saveStateToModel();

				break;

			case NOTIFY:

				saveStateToModel();
				break;

			case PARAM_CHANGED:
				// Parameter controls edit an existing operation in place.
				system.freeMemory();
				refreshLibrary();
				saveStateToModel();
				break;

		}

	}

}
