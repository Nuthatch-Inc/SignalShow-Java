package signals.core;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import signals.gui.GUIDimensions;
import signals.gui.IconCache;
import signals.gui.IconThumbnailGraphic;
import signals.gui.ThumbnailProducer;
import signals.gui.datagenerator.OperatorSystemToolBar;

/**
 * A series of operations and input functions combined together in an equation 
 * Analogous to a "Function" made of many "function terms" 
 * @author Juliet
 *
 */
public abstract class OperatorSystem implements ThumbnailProducer, FunctionProducer, Showable {

	private static final int MAX_GENERATED_EQUATION = 4096;

	//input functions
	ArrayList<FunctionProducer> inputList;

	//list of operations
	ArrayList<Operation> opList; 
	
	ArrayList<Long> inputID; 
	
	//rule dictating how to combine operations to produce the correct output
	CombineOpsRule combineOpsRule;
	
	IconThumbnailGraphic graphic; 
	
	SoftReference<Function> output;
	
	String showState;

	// Like the active tab, the insertion point belongs to this open editor.
	// A project on disk still opens with the cursor at the end of its expression.
	private int editorColumn = -1;

	public int getEditorColumn() { return editorColumn; }
	public void setEditorColumn(int column) { editorColumn = column; }

	
	/**
	 * @param combineOpsRule
	 * @param inputFunction
	 * @param opList
	 */
	public OperatorSystem(CombineOpsRule combineOpsRule, ArrayList<FunctionProducer> inputList, ArrayList<Operation> opList) {
		super();
		this.combineOpsRule = combineOpsRule;
		this.inputList = inputList;
		this.opList = opList;
		inputID = new ArrayList<>();
		graphic = new IconThumbnailGraphic( IconCache.getIcon("/guiIcons/operator.png"), 
				getSmallThumbnailSize(), getLargeThumbailSize() );
		showState = OperatorSystemToolBar.EDIT; 
	}
	
	public abstract OperatorSystem clone();

	protected ArrayList<Operation> copyOperations() {
		ArrayList<Operation> copies = new ArrayList<>();
		for (Operation operation : opList) copies.add(operation.clone());
		return copies;
	}

	
	public void setDirty() {
		
		graphic.setDirty(); 
	}
	
	public void freeMemory() {
		
		output = null; 
	}
	
	public OperatorSystem() {
		
		super(); 
		inputList = new ArrayList<FunctionProducer>(); 
		inputID = new ArrayList<Long>(); 
		opList = new ArrayList<Operation>(); 
		int[] empty = {}; 
		combineOpsRule = new CombineOpsRule(empty, opList); 
		graphic = new IconThumbnailGraphic( IconCache.getIcon("/guiIcons/operator.png"), 
				getSmallThumbnailSize(), getLargeThumbailSize() );
		showState = OperatorSystemToolBar.EDIT; 
	}

	// Library cells and input choices are measured before samples are painted.
	// Describe just the last step and its direct inputs, without visiting the graph.
	private String operationName() {
		if (!combineOpsRule.complete(inputList.size())) return "Incomplete calculation";
		var steps = combineOpsRule.postfixOps;
		return steps == null || steps.isEmpty() ? "Linked input" : steps.getLast().getTypeModel().getName();
	}

	private static String inputName(FunctionProducer input) {
		if (input instanceof OperatorSystem link) return link.operationName();
		String name = input instanceof Function signal ? signal.getCompactDescriptor() : null;
		if (name == null || name.isBlank()) return "Untitled signal";
		if (name.codePointCount(0, name.length()) <= 32) return name;
		return name.substring(0, name.offsetByCodePoints(0, 32)) + "…";
	}

	public String getCompactDescriptor() {
		String name = operationName();
		if (!combineOpsRule.complete(inputList.size())) return name;
		if (opList.size() > 1) return name + " (" + opList.size() + " operations)";
		String first = inputName(inputList.getFirst());
		String second = inputList.size() == 2 ? ", " + inputName(inputList.getLast()) : "";
		return name + " (" + first + second + ")";
	}

	public String getLongDescriptor() {
		return getCompactDescriptor();
	}

	public String getShowState() {
		return showState;
	}

	public void setShowState(String showState) {
		this.showState = showState;
	}

	public Dimension getLargeThumbailSize() {
		return GUIDimensions.largeImageThumbnailDimension; 
	}

	public Dimension getSmallThumbnailSize() {
		return GUIDimensions.smallImageThumbnailDimension; 
	}

	public void paintLargeGraphic(Graphics2D g) {
		
		Function out = getFunction(); 
		if( out != null ) out.paintLargeGraphic((Graphics2D)g); 
		graphic.paintSmallGraphic((Graphics2D)g); 

	}
	
	public void paintGraphic( Graphics2D g, int w, int h ) {
		
		Function out = getFunction(); 
		if( out != null ) {
			out.paintGraphic((Graphics2D)g, w, h); 
		}
		graphic.paintGraphic(g, w, h);
	}
	
	public void checkDirtyInputs() {
		if (output != null) currentOutput(new IdentityHashMap<>(4));
	}

	private Function currentOutput(IdentityHashMap<FunctionProducer, SoftReference<Function>> resolved) {
		var reference = output;
		Function cached = reference == null ? null : reference.get();
		if (cached == null || inputID.size() != inputList.size()) {
			output = null;
			return null;
		}
		for (int i = 0; i < inputList.size(); i++) {
			Function input = resolve(inputList.get(i), resolved);
			if (input == null || inputID.get(i) == null || input.getID() != inputID.get(i)) {
				output = null;
				return null;
			}
		}
		return cached;
	}

	public Function getFunction() {
		return resolve(this, new IdentityHashMap<>(4));
	}

	/** Reuse shared inputs within one request, checking for edits again on the next request. */
	private static Function resolve(FunctionProducer source,
			IdentityHashMap<FunctionProducer, SoftReference<Function>> resolved) {
		if (source instanceof Function signal) return signal.getFunction();
		var previous = resolved.get(source);
		if (previous != null) {
			Function retained = previous.get();
			if (retained != null) return retained;
		} else if (resolved.containsKey(source)) {
			return null; // An incomplete circular link has no value.
		}
		resolved.put(source, null);
		// Keep only soft references so long image chains can release intermediate results.
		if (source instanceof OperatorSystem system) {
			Function result = system.evaluate(resolved);
			if (result != null) resolved.put(source, system.output);
			return result;
		}
		Function value = source.getFunction();
		if (value != null) resolved.put(source, new SoftReference<>(value));
		return value;
	}

	// Zero indicates no unavailable input. Use one-based indices for the editor.
	private int unavailableInput;

	public int getUnavailableInput() { return unavailableInput; }

	private Function evaluate(IdentityHashMap<FunctionProducer, SoftReference<Function>> resolved) {
		unavailableInput = 0;
		if (!combineOpsRule.complete(inputList.size())) return null;
		Function cached = currentOutput(resolved);
		if (cached != null) return cached;
		var inputs = new ArrayList<FunctionProducer>(inputList.size());
		for (FunctionProducer source : inputList) {
			Function operand = resolve(source, resolved);
			if (operand == null) {
				unavailableInput = inputs.size() + 1;
				return null;
			}
			inputs.add(operand);
		}
		Function result = combineOpsRule.combine(inputs);
		if (result != null) {
			// Using a previous result twice at each step doubles the displayed
			// equation each time. Keep a copied result small enough to save. Never
			// shorten the original name of a source or a pass-through calculation.
			if (!opList.isEmpty() && result.customEquation != null
					&& result.customEquation.length() > MAX_GENERATED_EQUATION && !inputs.contains(result)) {
				result.setEquation(operationName() + " (…)");
			}
			// Record exactly the versions used, even when a soft reference has been reclaimed.
			inputID.clear();
			for (FunctionProducer input : inputs) inputID.add(input.getFunction().getID());
			output = new SoftReference<>(result);
		}
		return result;
	}

	public void paintSmallGraphic(Graphics2D g) {
		
		Function out = getFunction(); 
		if( out != null ) out.paintSmallGraphic((Graphics2D)g); 
		graphic.paintSmallGraphic((Graphics2D)g); 

	}
	
	/** Check links without evaluating them, so editors can exclude circular inputs. */
	public boolean dependsOn(FunctionProducer producer) {
		Set<FunctionProducer> visited = Collections.newSetFromMap(new IdentityHashMap<>());
		ArrayDeque<FunctionProducer> pending = new ArrayDeque<>();
		pending.add(this);
		while (!pending.isEmpty()) {
			FunctionProducer current = pending.removeFirst();
			if (current == producer) return true;
			if (visited.add(current) && current instanceof OperatorSystem) {
				pending.addAll(((OperatorSystem) current).getInputList());
			}
		}
		return false;
	}

	public ArrayList<FunctionProducer> getInputList() {
		return inputList;
	}

	public void setInputList(ArrayList<FunctionProducer> inputList) {
		this.inputList = inputList;
		inputID = new ArrayList<>();
		output = null;
	
	}

	public ArrayList<Operation> getOpList() {
		return opList;
	}

	public void setOpList(ArrayList<Operation> opList) {
		this.opList = opList;
		output = null;
	}

	public CombineOpsRule getCombineOpsRule() {
		return combineOpsRule;
	}

	public void setCombineOpsRule(CombineOpsRule combineOpsRule) {
		this.combineOpsRule = combineOpsRule;
		output = null; 
	}

	public IconThumbnailGraphic getGraphic() {
		return graphic;
	}

	public void setGraphic(IconThumbnailGraphic graphic) {
		this.graphic = graphic; 
		output = null;
	}

}
