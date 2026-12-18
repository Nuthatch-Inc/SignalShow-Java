package signals.gui;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import signals.core.Core;
import signals.core.Function;
import signals.core.Function1D;
import signals.core.Function2D;
import signals.core.FunctionProducer;
import signals.core.OperatorSystem;
import signals.core.OperatorSystem1D;
import signals.core.OperatorSystem2D;
import signals.core.Showable;

//A variable table that stores variables the user creates
@SuppressWarnings("serial")
public class VerticalThumbnailList extends JList { 

	DefaultListModel model;
	boolean selecting;
	protected int mouseOver;

	/**
	 * Creates a new Object list with elements of size "size"
	 * @param renderer renderer to render the cells in this list
	 */
	public VerticalThumbnailList() {

		model = new DefaultListModel();
		setModel( model );
		setCellRenderer( new ThumbnailListRenderer() );
		setFixedCellHeight(-1);
		setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		getAccessibleContext().setAccessibleName("Signals and operations");
		selecting = true;  

		//code from http://www.digitalredemption.net/2006/01/adding-rollovers-to-jlist-comp.html
		mouseOver = -1;

		addMouseMotionListener(new MouseMotionAdapter() {
			public void mouseMoved(MouseEvent e) {
				mouseOver = locationToIndex(new Point(e.getX(), e.getY()));
				repaint();
			}
		});

		addMouseListener(new MouseAdapter() {
			public void mouseExited(MouseEvent e) {
				mouseOver = -1;
				repaint();
			}
		});

		addListSelectionListener( new ListSelectionListener() {

			public void valueChanged(ListSelectionEvent e) {

				if( !e.getValueIsAdjusting() && getSelectedIndex() >= 0 ) {

					if( selecting ) { 
						select( getSelectedIndex() ); 
					}
				}

			}
		}); 

		
	}

	@Override public boolean getScrollableTracksViewportWidth() {
		return true;
	}

	@Override public void setBounds(int x, int y, int width, int height) {
		super.setBounds(x, y, width, height);
		// Row height depends on the available width. A scroll changes only
		// the position and should never publish edits to each stored signal.
		if (width > 0 && width != getFixedCellWidth()) setFixedCellWidth(width);
	}

	/** Show one editor and release the unused results. Leave collection to the JVM. */
	public void select(int index) {
		for (int i = 0; i < model.size(); i++) {
			Showable item = (Showable) model.get(i);
			if (i == index) item.show();
			else item.freeMemory();
		}
	}

	/** Append all linked inputs together, without opening their editors in turn. */
	public void addProject(java.util.List<FunctionProducer> items) {
		model.addAll(items);
		int root = model.size() - 1;
		setSelectedIndex(root);
	}

	public int getMouseOver() {
		return mouseOver;
	}

	public boolean isSelecting() {
		return selecting;
	}

	public void setSelecting(boolean selecting) {
		this.selecting = selecting;
	}

	public VerticalThumbnailList clone() {

		VerticalThumbnailList newList = new VerticalThumbnailList(); 

		for( int i = 0; i < model.getSize(); i++ ) {

			newList.addItem(model.get(i));
		}

		return newList; 
	}

	/** Count complete source signals without computing any operation results. */
	public int countSignals(Class<? extends Function> type) {
		int count = 0;
		for (int i = 0; i < model.size(); i++)
			if (type.isInstance(model.get(i)) && ((Function)model.get(i)).getFunction() != null) count++;
		return count;
	}

	private boolean isEligibleInput(Object item, FunctionProducer exclude, Class<?> type, Class<?> operationType) {
		if (item == exclude) return false;
		if (type.isInstance(item)) return ((Function)item).getFunction() != null;
		if (!operationType.isInstance(item)) return false;
		var candidate = (OperatorSystem) item;
		return (exclude == null || !candidate.dependsOn(exclude)) && candidate.getFunction() != null;
	}

	/** Same default as the input picker, without constructing and measuring a second list. */
	public FunctionProducer lastInput(OperatorSystem system) {
		boolean image = system instanceof OperatorSystem2D;
		for (int i = model.size() - 1; i >= 0; --i) {
			Object candidate = model.get(i);
			if (isEligibleInput(candidate, system, image ? Function2D.class : Function1D.class,
					image ? OperatorSystem2D.class : OperatorSystem1D.class)) return (FunctionProducer)candidate;
		}
		return null;
	}

	public VerticalThumbnailList getFunction1DList() {

		return getFunction1DList( null );

	}

	public VerticalThumbnailList getFunction1DList(FunctionProducer exclude) {
		return inputs(exclude, Function1D.class, OperatorSystem1D.class);
	}

	public VerticalThumbnailList getFunction2DList() {
		return getFunction2DList(null);
	}

	public VerticalThumbnailList getFunction2DList(FunctionProducer exclude) {
		return inputs(exclude, Function2D.class, OperatorSystem2D.class);
	}

	private VerticalThumbnailList inputs(FunctionProducer exclude, Class<?> type, Class<?> operationType) {
		var result = new VerticalThumbnailList();
		result.setSelecting(false);
		for (int i = 0; i < model.getSize(); i++) {
			Object item = model.get(i);
			if (isEligibleInput(item, exclude, type, operationType)) {
				result.model.addElement(item);
			}
		}
		// Select once. Scrolling after each addition remeasures every previous row.
		if (!result.model.isEmpty()) result.setSelectedIndex(result.model.size() - 1);
		return result;
	}

	public void removeAllItems() {
		if (getCellRenderer() instanceof ThumbnailListRenderer renderer) renderer.clearThumbnail();
		model.clear();
	}

	 public void setSelectedIndex( int index ) {

		 super.setSelectedIndex( index );
		 ensureIndexIsVisible( index );
	 }

	 public void selectNext() {

		 setSelectedIndex( Math.min( model.getSize()-1, getSelectedIndex()+1));
	 }


	 public void selectPrev() {

		 setSelectedIndex( Math.max( 0 , getSelectedIndex()-1));
	 }


	 /**
	  * Get the number of elements in this list
	  * @return the number of elements in the list
	  */
	 public int getListSize() {

		 return ( model.getSize() );
	 }

	 /**
	  * Adds a Object and set it as the selected Object
	  * @param newEntry the item to add
	  */ 
	 public void addItem( Object newEntry ) {

		 model.addElement( newEntry );
		 setSelectedValue( newEntry, true );
	 }


	 /**
	  * Return the Object at given index
	  * @param index get Object at this index
	  * @return the Object at the provided index
	  */
	 public Object getItemAt( int index ) {

		 return model.getElementAt( index );

	 } 

	 /**
	  * Remove the currently selected Object
	  */
	 public void removeSelected() {

		 int selectedIndex = getSelectedIndex(); 
		 Object item = getSelectedValue();
		 
		 removeItem( item );
		 Core.getGUI().removeContent(); 
		 if( getListSize() > 0 ) {

			 setSelectedIndex( Math.max( 0 , selectedIndex-1));

		 }  

	 }


	 public void refresh() {

		 repaint(); 
	 }


	 /**
	  * Get the currently selected Object
	  * @return the selected Object
	  */
	 public Object getSelectedItem() {

		 return getSelectedValue();
	 }

	 /**
	  * Remove the Object at a selected index
	  * @param index remove the Object at this index
	  */
	 public void removeItemAt( int index ) {

		 Object toRemove = (Object)model.getElementAt( index ); 
		 removeItem( toRemove );

	 }

	 /**
	  * Remove the Object passed in as a parameter
	  * @param toRemove remove this funcion from the list
	  */
	 public void removeItem( Object toRemove ) {

		 model.removeElement( toRemove );
		 if (getCellRenderer() instanceof ThumbnailListRenderer)
			 ((ThumbnailListRenderer) getCellRenderer()).releaseThumbnail(toRemove);

	 } 

	 /**
	  * Inserts the given item into the list after the currently selected item 
	  * @param toAdd the item to add
	  */
	 public void insertAfterSelected( Object toAdd ) {

		 int index = getSelectedIndex() + 1; 
		 model.add( index, toAdd );
		 setSelectedValue( toAdd, true );
	 }

	 //modified from http://www.chka.de/swing/components/scrolling.html
	 public static final int
	 NONE = 0,
	 TOP = 1,
	 VCENTER = 2,
	 BOTTOM = 4,
	 LEFT = 8,
	 HCENTER = 16,
	 RIGHT = 32;

	 public void scrollToTop() {
		 scroll( TOP );
	 }

	 public void scroll(int part)
	 {
		 scroll(part & (LEFT|HCENTER|RIGHT), part & (TOP|VCENTER|BOTTOM));
	 }

	 public void scroll(int horizontal, int vertical)
	 {
		 Rectangle visible = getVisibleRect();
		 Rectangle bounds = getBounds();

		 switch (vertical)
		 {
		 case TOP:     visible.y = 0; break;
		 case VCENTER: visible.y = (bounds.height - visible.height) / 2; break;
		 case BOTTOM:  visible.y = bounds.height - visible.height; break;
		 }

		 switch (horizontal)
		 {
		 case LEFT:    visible.x = 0; break;
		 case HCENTER: visible.x = (bounds.width - visible.width) / 2; break;
		 case RIGHT:   visible.x = bounds.width - visible.width; break;
		 }

		 scrollRectToVisible(visible);

	 } 
}
