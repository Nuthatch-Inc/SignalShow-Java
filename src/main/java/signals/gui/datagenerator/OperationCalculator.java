package signals.gui.datagenerator;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.util.ArrayList;

import javax.swing.AbstractAction;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JPanel;

import signals.core.CombineOpsRule;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionProducer;
import signals.core.Operation;
import signals.core.Core;
import signals.core.Deconstructable;
import signals.core.OperatorSystem;
import signals.core.UnaryOperation;
import signals.gui.Function1DThumbnailGraphic;
import signals.gui.Function2DThumbnailGraphic;
import signals.gui.ThumbnailGraphic;
import signals.gui.VerticalThumbnailList;
import signals.gui.CalculatorListItem;
import signals.gui.IconCache;
import signals.gui.IconThumbnailGraphic;
import signals.operation.FourierTransformOp;
import signals.operation.PlusOp;

@SuppressWarnings("serial")
public abstract class OperationCalculator extends DataGeneratorCalculator implements Deconstructable {

	protected OperatorSystem system;

	@Override
	public void deconstruct() {
		system = null;
		super.deconstruct();
	}


	public void setSystem(OperatorSystem system) {
		this.system = system;
	}

	void setInputsAvailable(boolean available) {
		for (String name : new String[]{"new", "newUnary", "newBinary", "left", "right"}) {
			getActionMap().get(name).setEnabled(available);
		}
	}

	protected VerticalThumbnailList getLibrary() {
		return Core.getFunctionList();
	}

	boolean adjusting; 

	public OperationCalculator(GUIEventBroadcaster broadcaster) {
	
		super(broadcaster);
	}

	public JPanel getButtonPanel() { 

		JPanel buttonPanel = super.getButtonPanel(); 
		
		NewUnaryOperationAction newUnaryOperationAction = new NewUnaryOperationAction();
		NewBinaryOperationAction newBinaryOperationAction = new NewBinaryOperationAction();
		getActionMap().put("newUnary", newUnaryOperationAction);
		getActionMap().put("newBinary", newBinaryOperationAction);

		buttonPanel.add( new JButton( newUnaryOperationAction ));
		buttonPanel.add( new JButton( newBinaryOperationAction ));

		return buttonPanel; 
	}
	
	@Override
	public int getLeftParenCode() {
		return CombineOpsRule.LEFT_PAREN;
	}

	@Override
	public int getRightParenCode() {
		return CombineOpsRule.RIGHT_PAREN;
	}

	public int getListWidth() {

		return 500; 
	}
	
	public ArrayList<FunctionProducer> getFunctionList() {

		ArrayList<FunctionProducer> termList = new ArrayList<FunctionProducer>(); 

		//loop through the list and return all the function terms
		//skip over the first element in the list, which is always empty
		for( int i=1; i < list.getListSize(); ++i ) {

			Object item = ((CalculatorListItem)list.getItemAt(i)).getValue();
			if( item instanceof FunctionProducer) {

				termList.add((FunctionProducer)item);

			}
		}

		return termList;
	}
	
	public ArrayList<Operation> getOperationList() {

		ArrayList<Operation> termList = new ArrayList<Operation>(); 

		//loop through the list and return all the operations
		//skip over the first element in the list, which is always empty
		for( int i=1; i < list.getListSize(); ++i ) {

			Object item = ((CalculatorListItem)list.getItemAt(i)).getValue();
			if( item instanceof Operation) {

				termList.add((Operation)item);
				
			}
		}

		return termList;
	}

	@Override public final void createNewFunction() {
		if (!getActionMap().get("new").isEnabled()) return;
		FunctionProducer input = getLibrary().lastInput(system);
		if (input != null) insertInput(input);
	}

	private ThumbnailGraphic inputGraphic(FunctionProducer source) {
		var result = source.getFunction();
		if (result instanceof Function1D line) return new Function1DThumbnailGraphic(line);
		if (result instanceof Function2D image) return new Function2DThumbnailGraphic(image);
		// A linked calculation can be empty while it is being edited. Keep
		// its position and reference so the user can fix or replace it.
		return new IconThumbnailGraphic(IconCache.getIcon("/guiIcons/operator.png"),
				ThumbnailGraphic.getSmallDimension(), ThumbnailGraphic.getLargeDimension());
	}

	private void insertInput(FunctionProducer input) {
		list.insertAfterSelected(new CalculatorListItem(inputGraphic(input), CombineOpsRule.FUNCTION, input,
				ThumbnailGraphic.getSmallDimension(), ThumbnailGraphic.getLargeDimension()));
	}

	public void setFunction(FunctionProducer input) {
		var item = (CalculatorListItem) list.getSelectedItem();
		item.setGraphic(inputGraphic(input));
		item.setValue(input);
		list.repaint();
		broadcaster.broadcast(this, GUIEvent.Descriptor.NOTIFY);
	}

	protected class NewUnaryOperationAction extends AbstractAction { 

		public NewUnaryOperationAction() {

			super( "", IconCache.getIcon("/guiIcons/UnaryOp.png") );
			putValue(SHORT_DESCRIPTION, "New Unary Operation" );
		}

		public void actionPerformed(ActionEvent e) {
			if (!isEnabled()) return;
			FunctionProducer input = getLibrary().lastInput(system);
			if (input == null) return;

			if( list.isLastElementSelected() ) { 
				adjusting = true; 
				createNewUnaryOperation(); 
				addLeftParenSymbol(); 
				insertInput(input);
				addRightParenSymbol(); 
				list.selectPrev();
				list.selectPrev();
				list.selectPrev();
				adjusting = false; 

			} else { 

				createNewUnaryOperation(); 
			}
			
			broadcaster.broadcast(this, GUIEvent.Descriptor.NOTIFY); 
		}

	}

	protected class NewBinaryOperationAction extends AbstractAction { 

		public NewBinaryOperationAction() {

			super( "", IconCache.getIcon("/guiIcons/BinaryOp.png") );
			putValue(SHORT_DESCRIPTION, "New Binary Operation" );
		}

		public void actionPerformed(ActionEvent e) {
			if (!isEnabled()) return;
			FunctionProducer input = getLibrary().lastInput(system);
			if (input == null) return;

			if( list.isLastElementSelected() ) {

				if( list.getModel().getColumnCount() == 1 ) { //only cursor in list

					adjusting = true; 
					insertInput(input);
					createNewBinaryOperation(); 
					adjusting = false; 
					insertInput(input);
					list.selectPrev();

				} else {

					adjusting = true; 
					createNewBinaryOperation(); 
					adjusting = false; 
					insertInput(input);
					list.selectPrev();

				}

			} else {

				createNewBinaryOperation();
			}
			
			broadcaster.broadcast(this, GUIEvent.Descriptor.NOTIFY); 

		}

	}
	
	public void setList(ArrayList<FunctionProducer> inputs, ArrayList<Operation> operations, CombineOpsRule rule) {
		var sources = inputs.iterator();
		var ops = operations.iterator();
		for (int token : rule.getInfix()) {
			switch (token) {
				case CombineOpsRule.FUNCTION -> insertInput(sources.next());
				case CombineOpsRule.LEFT_PAREN -> addLeftParenSymbol();
				case CombineOpsRule.RIGHT_PAREN -> addRightParenSymbol();
				default -> list.insertAfterSelected(operationItem(ops.next()));
			}
		}
		int column = system == null ? -1 : system.getEditorColumn();
		if (column >= 0 && column < list.getListSize()) list.setSelected(column);
		else scrollToLeft();
		broadcaster.broadcast(this, GUIEvent.Descriptor.NOTIFY);
	}

	// The selection also determines where new terms are inserted. Let a
	// student explicitly move from either parenthesis to its unary operator.
	int groupOperatorColumn() {
		int column = list.getSelectedIndex();
		if (column <= 1) return -1;
		int depth = 0;
		for (int i = column; i > 1; i--) {
			int code = ((CalculatorListItem) list.getItemAt(i)).getCode();
			if (code == CombineOpsRule.RIGHT_PAREN) depth++;
			else if (code == CombineOpsRule.LEFT_PAREN) {
				if (depth <= 1) {
					var preceding = (CalculatorListItem) list.getItemAt(i - 1);
					return preceding.getValue() instanceof UnaryOperation ? i - 1 : -1;
				}
				depth--;
			} else if (depth == 0) break;
		}
		return -1;
	}

	private CalculatorListItem operationItem(Operation operation) {
		ImageIcon icon = operation.getOpIcon();
		Dimension size = new Dimension(icon.getIconWidth() + 20, getListHeight());
		return new CalculatorListItem(new IconThumbnailGraphic(icon, size, size),
				operation.getPriority(), operation, size, size);
	}

	private void insertOperation(Operation operation) {
		list.insertAfterSelected(operationItem(operation));
		broadcaster.broadcast(this, GUIEvent.Descriptor.NEW_SELECTED, operation);
	}

	public void createNewUnaryOperation() { insertOperation(new FourierTransformOp(null)); }

	public void createNewBinaryOperation() { insertOperation(new PlusOp(null)); }

	public void setOperation(Operation operation) {
		adjusting = true;
		try {
			list.removeSelected();
			list.insertAfterSelected(operationItem(operation));
		} finally {
			adjusting = false;
		}
		broadcaster.broadcast(this, GUIEvent.Descriptor.NOTIFY);
	}
	
	protected void updateDependents() {
		
		if( adjusting ) return; 
		
		//check to see if the currently selected function is a function1Dterm
		CalculatorListItem selectedItem = (CalculatorListItem) list.getSelectedItem();
		Object value = selectedItem.getValue();
		if( value instanceof Operation ) {

			broadcaster.broadcast(this, GUIEvent.Descriptor.EXISTING_SELECTED, value ); 
		

		} else if( value instanceof FunctionProducer ) {
			
			broadcaster.broadcast(this, GUIEvent.Descriptor.SELECTED_CODE1, value );
			
		} else {

			broadcaster.broadcast(this, GUIEvent.Descriptor.NON_SELECTED, value );
		}
	}
	
	public void GUIEventOccurred(GUIEvent e) {
		
		if( e.getSource().equals(this) ) return; 

		switch( e.getDescriptor() ) {

		case MODIFIED:

			Object value = e.getValue(0); 
			
			if( value instanceof FunctionProducer ) {
				 
				adjusting = true; 
				setFunction( (FunctionProducer)value ); 
				adjusting  = false; 
				
			} else if( value instanceof Operation ) {
				
				setOperation( (Operation)value );
			}
		
			break; 

		}
		
	}

}
