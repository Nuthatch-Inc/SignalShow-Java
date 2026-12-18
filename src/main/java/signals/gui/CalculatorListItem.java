package signals.gui;

import java.awt.Dimension;
import java.awt.Graphics2D;
import signals.core.CombineOpsRule;
import signals.core.CombineTermsRule;
import signals.core.DataGenerator;
import signals.functionterm.SeparableFunctionTerm2D;

public class CalculatorListItem implements ThumbnailProducer {
	
	//the graphic associated with this item
	ThumbnailGraphic graphic; 
	
	//a code used for classifying this item
	int code; 
 	
	//the value of this item 
	Object value; 
	
	//sizes
	Dimension smallSize, largeSize; 


	/**
	 * @param graphic
	 * @param code
	 * @param value
	 * @param smallSize
	 * @param largeSize
	 */
	public CalculatorListItem(ThumbnailGraphic graphic, int code,
				Object value, Dimension smallSize, Dimension largeSize) {
		super();
		this.graphic = graphic;
		this.code = code;
		this.value = value;
		this.smallSize = smallSize;
		this.largeSize = largeSize;
	}

	public void paintLargeGraphic(Graphics2D g) {
		graphic.paintLargeGraphic(g);
		
	}

	public void paintSmallGraphic(Graphics2D g) {
		graphic.paintSmallGraphic(g);
		
	}
	
	/**
	 * @param graphic the graphic to set
	 */
	public void setGraphic(ThumbnailGraphic graphic) {
		this.graphic = graphic;
	}

	
	public void setDirty() {
		
		graphic.setDirty(); 
	}

	/**
	 * @return the value
	 */
	public Object getValue() {
		return value;
	}

	/**
	 * @param value the value to set
	 */
	public void setValue(Object value) {
		this.value = value;
	}

	public Dimension getLargeThumbailSize() {
		return largeSize;
	}

	/**
	 * @param code the code to set
	 */
	public void setCode(int code) {
		this.code = code;
	}

	public Dimension getSmallThumbnailSize() {
		return smallSize;
	}

	/**
	 * @return the code
	 */
	public int getCode() {
		return code;
	}

	public ThumbnailGraphic getGraphic() {
		return graphic;
	}

	public String getCompactDescriptor() {
		if (value instanceof SeparableFunctionTerm2D product) {
			return product.getPartAName() + " " + product.getFunctionTerm1DA().getTypeModel().getName()
					+ ", " + product.getPartBName() + " " + product.getFunctionTerm1DB().getTypeModel().getName();
		}
		if (value instanceof DataGenerator generator) return generator.getTypeModel().getName();
		if (code == CombineOpsRule.FUNCTION && graphic instanceof IconThumbnailGraphic)
			return "Input without a result";
		if (value instanceof ThumbnailProducer input) return input.getCompactDescriptor();
		return switch (code) {
			case CombineTermsRule.END_OF_LIST -> "Equals";
			case CombineTermsRule.ADD -> "Add";
			case CombineTermsRule.SUBTRACT -> "Subtract";
			case CombineTermsRule.MULTIPLY -> "Multiply";
			case CombineTermsRule.LEFT_PAREN, CombineOpsRule.LEFT_PAREN -> "Open parenthesis";
			case CombineTermsRule.RIGHT_PAREN, CombineOpsRule.RIGHT_PAREN -> "Close parenthesis";
			default -> "Term";
		};
	}

	public String getLongDescriptor() {
		return getCompactDescriptor();
	}

	public void paintGraphic(Graphics2D g, int width, int height) {
		//graphic.paintGraphic(g, width, height);
		graphic.paintSmallGraphic(g);
	}

}
