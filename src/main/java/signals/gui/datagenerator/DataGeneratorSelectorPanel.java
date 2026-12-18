package signals.gui.datagenerator;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.accessibility.AccessibleContext;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import signals.core.Core;
import signals.core.DataGenerator;
import signals.core.Operation;
import signals.core.StringProcess;
import signals.gui.IconCache;
import signals.gui.TextList;
import signals.gui.TextListItem;
import signals.io.Browser;
import signals.io.ResourceLoader;

/**
 * A panel that allows the user to select a function generator
 * @author Juliet
 *
 */
@SuppressWarnings("serial")
public class DataGeneratorSelectorPanel extends JPanel {

	int activeIndex;
	private Class<? extends DataGenerator> selectedType;
	private final JLabel noMatches = new JLabel("No matches", JLabel.CENTER);

	//textbox where the user can type in a class
	JTextField textField; 

	//pane with help documents
	JEditorPane docPane;
	private JPanel typePanel, docWrapperPanel;
	private boolean stackedHelp;

	void allowStackedHelp() { stackedHelp = true; }
	int listWidth() { return typePanel.getPreferredSize().width; }

	@Override public void doLayout() {
		if (!stackedHelp || getWidth() >= listWidth() + 240) {
			super.doLayout();
			return;
		}
		// Keep the same controls and keyboard focus as the window narrows.
		var insets = getInsets();
		int width = getWidth() - insets.left - insets.right;
		int height = getHeight() - insets.top - insets.bottom;
		int middle = height / 2;
		typePanel.setBounds(insets.left, insets.top, width, middle);
		docWrapperPanel.setBounds(insets.left, insets.top + middle, width, height - middle);
	}

	//list displaying the available classes
	TextList list; 

	//maps strings and substrings to arraylists of functions that can be added to a list
	HashMap<String, ArrayList<Class< ? extends DataGenerator>>> map; 

	//true if the list is currently being adjusted 
	boolean adjusting; 

	//true if the text field is being adjusted
	boolean textFieldAdjusting;

	//true if the list is being updated programmatically
	boolean programmaticAdjusting; 
	
	boolean initialized; 

	ArrayList<Class< ? extends DataGenerator>> datageneratorList; 
	
	JPanel previewPanel; // Optional preview panel (e.g., for operation output plots)

	public DataGeneratorSelectorPanel( ArrayList<Class< ? extends DataGenerator>> datageneratorList, 
			final HashMap<String, ArrayList<Class< ? extends DataGenerator>>> map ) {

		adjusting = true; 
		activeIndex = -1; //either the currently selected index OR -1 if the selected index should change

		this.datageneratorList = datageneratorList;
		this.map = map;

		//text field
		textField = new JTextField(); 
		textField.getDocument().addDocumentListener( new DocumentListener() {

			public void update() {
				if (textFieldAdjusting) return;
				programmaticAdjusting = true;
				try {
					String query = textField.getText().strip().toLowerCase(Locale.ROOT);
					displayMatches(query.isEmpty() ? datageneratorList : map.get(query));
				} finally {
					programmaticAdjusting = false;
				}
			}

			public void changedUpdate(DocumentEvent e) {
				update(); 
			}

			public void insertUpdate(DocumentEvent e) {
				update();
			}

			public void removeUpdate(DocumentEvent e) {
				update();
			}

		});

		textField.getInputMap( JComponent.WHEN_FOCUSED ).put(KeyStroke.getKeyStroke("UP"), "up");
		textField.getActionMap().put("up", new AbstractAction() {

			public void actionPerformed(ActionEvent e) {

				list.selectPrev();  
			}

		});

		textField.getInputMap( JComponent.WHEN_FOCUSED ).put(KeyStroke.getKeyStroke("DOWN"), "down");
		textField.getActionMap().put("down", new AbstractAction() {

			public void actionPerformed(ActionEvent e) {

				list.selectNext();

			}

		});

		textField.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "clearFilter");
		textField.getActionMap().put("clearFilter", new AbstractAction() {
			public void actionPerformed(ActionEvent e) {
				textField.setText("");
			}
		});

		textField.addFocusListener( new FocusListener() {

			public void focusGained(FocusEvent e) {

				textField.selectAll(); 

			}

			public void focusLost(FocusEvent e) {}

		});

		//list
		list = new TextList( new DefaultListCellRenderer() );   
		addTypes( datageneratorList );
		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

		//search icon
		JLabel searchLabel = new JLabel(IconCache.getIcon("/guiIcons/search.png")); 

		//doc pane
		docPane = new JEditorPane();
		docPane.setEditable(false);
		boolean operations = !datageneratorList.isEmpty() && Operation.class.isAssignableFrom(datageneratorList.getFirst());
		searchLabel.setLabelFor(textField);
		textField.getAccessibleContext().setAccessibleName(operations ? "Find an operation" : "Find a function");
		textField.setToolTipText("Use the arrow keys to choose a match. Press Escape to clear the search.");
		list.getAccessibleContext().setAccessibleName(operations ? "Available operations" : "Available functions");
		// Loading HTML can replace a JEditorPane's accessible context.
		docPane.putClientProperty(AccessibleContext.ACCESSIBLE_NAME_PROPERTY,
				operations ? "Operation help" : "Function help");
		noMatches.setVisible(false);
		docPane.setBorder(Core.getBorders().getBuffer()); 

		docPane.addHyperlinkListener(new HyperlinkListener() {

			public void hyperlinkUpdate(HyperlinkEvent e) {

				if( e.getEventType() == HyperlinkEvent.EventType.ACTIVATED)
					Browser.showInBrowser( e.getURL().toString() ); 

			}

		}); 


		list.addListSelectionListener( new ListSelectionListener() {

			public void valueChanged(ListSelectionEvent e) {

				if( e.getValueIsAdjusting() ) return; 
				if( list.getSelectedItem() != null && !adjusting ) {
					var selected = getSelectedItem();
					selectedType = selected.getClass();
					ResourceLoader.loadPage(docPane, selected.getTypeModel().getDocPath());
				}
			}

		}); 

		//Put the editor pane in a scroll pane.
		JScrollPane editorScrollPane = new JScrollPane(docPane);
		editorScrollPane.setBorder( Core.getBorders().getLineBufferBorder() );
		editorScrollPane.setBackground( new Color( 0, 0, 0, 0) );
		
		// Wrap scroll pane in fixed-width panel to prevent width changes when scrollbar appears
		docWrapperPanel = new JPanel(new BorderLayout()) {
			@Override
			public Dimension getPreferredSize() {
				Dimension d = super.getPreferredSize();
				d.width = 450;
				return d;
			}
			@Override
			public Dimension getMinimumSize() {
				Dimension d = super.getMinimumSize();
				d.width = 450;
				return d;
			}
			@Override
			public Dimension getMaximumSize() {
				return new Dimension(450, Integer.MAX_VALUE);
			}
		};
		docWrapperPanel.add(editorScrollPane, BorderLayout.CENTER);

		//layout
		setLayout( new BorderLayout() );

		textField.setPreferredSize(new Dimension( 110, 20));
		textField.setMinimumSize(new Dimension( 110, 20));
		textField.setMaximumSize(new Dimension( 110, 20));

		JPanel textPanel = new JPanel(); 
		textPanel.setLayout( new BorderLayout() ); 
		textPanel.setBorder(textField.getBorder()); 
		textField.setBorder(null); 
		textPanel.add( textField, BorderLayout.CENTER ); 
		textPanel.add(searchLabel, BorderLayout.WEST);
		textPanel.add(noMatches, BorderLayout.SOUTH);
		searchLabel.setBorder( Core.getBorders().getBuffer() );
		textPanel.setBackground( Color.white );

		JScrollPane scrollPane = new JScrollPane( list, 
				ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS, 
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER  );

		typePanel = new JPanel();
		typePanel.setLayout( new BorderLayout() ); 
		typePanel.add(scrollPane, BorderLayout.CENTER);
		typePanel.add(textPanel, BorderLayout.NORTH); 
		typePanel.setBorder(Core.getBorders().getBuffer()); 

		add( typePanel, BorderLayout.WEST ); 
		add( docWrapperPanel, BorderLayout.CENTER ); 
		
		adjusting = false; 
		initialized = true;

	}
	
	/**
	 * Sets an optional preview panel to display on the right side of the selector.
	 * Useful for showing operation output plots or other previews.
	 * @param panel The panel to display, or null to remove the preview
	 */
	public void setPreviewPanel(JPanel panel) {
		// Remove existing preview if any
		if (previewPanel != null) {
			remove(previewPanel);
		}
		
		previewPanel = panel;
		
		// Add new preview if provided
		if (previewPanel != null) {
			add(previewPanel, BorderLayout.EAST);
		}
		
		// Update layout
		revalidate();
		repaint();
	}
	
	public void setEnabled( boolean tf ) {
		
		list.setEnabled(tf); 
		textField.setEnabled(tf); 
	}

	@SuppressWarnings("unchecked")
	public DataGenerator getSelectedItem() {

		if (!(list.getSelectedItem() instanceof TextListItem item)) return null;
		try {
			return ((Class<? extends DataGenerator>)item.getValue()).newInstance();
		} catch (InstantiationException e) {
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			e.printStackTrace();
		}
		
		return null; 
	}

	public void setText( String text ) {

		if( !programmaticAdjusting ) { 

			textFieldAdjusting = true;  
			textField.setText( text );  
			textFieldAdjusting = false; 

		} 
	}

	public void selectFirst() {

		list.setSelectedIndex( 0 );
		list.scrollToTop();
	}

	public JList getList() {

		return list;
	}

	public void addTypes(ArrayList<Class<? extends DataGenerator>> types) {
		var rows = new ArrayList<TextListItem>(types.size());
		for (var type : types) rows.add(new TextListItem(type, StringProcess.classNameConvert(type.getName())));
		list.addItems(rows);
	}

	// Filtering can rebuild the list several times during one edit. If the
	// active type is still available, keep its parameters and document intact.
	private void displayMatches(ArrayList<Class<? extends DataGenerator>> matches) {
		boolean empty = matches == null || matches.isEmpty();
		noMatches.setVisible(empty);
		list.getAccessibleContext().setAccessibleDescription(empty ? "No matches" : null);
		adjusting = true;
		try {
			list.removeAllItems();
			activeIndex = -1;
			if (!empty) {
				addTypes(matches);
				activeIndex = matches.indexOf(selectedType);
				if (activeIndex >= 0) list.setSelectedIndex(activeIndex);
			}
		} finally {
			adjusting = false;
		}
		if (!empty && activeIndex < 0) selectFirst();
	}

	public void displayExactMatch(String text) {
		setText(text);
		String query = text.strip().toLowerCase(Locale.ROOT);
		if (query.isEmpty()) {
			displayAll();
			return;
		}
		var matches = map.get(query);
		if (matches != null && matches.size() > 1) {
			matches = new ArrayList<>(matches);
			matches.removeIf(type -> !StringProcess.classNameConvert(type.getName()).equalsIgnoreCase(query));
		}
		displayMatches(matches);
	}

	public void displayAll() {
		displayMatches(datageneratorList);
	}

	public void displayAllSelectExactMatch(String className) {
		setText("");
		selectedType = datageneratorList.stream().filter(type -> type.getName().equals(className))
				.findFirst().orElse(null);
		displayMatches(datageneratorList);
		DataGenerator selected = getSelectedItem();
		if (selected != null) ResourceLoader.loadPage(docPane, selected.getTypeModel().getDocPath());
	}

	public boolean isAdjusting() {

		return adjusting; 
	}

	/**
	 * @return the activeIndex
	 */
	public int getActiveIndex() {
		return activeIndex;
	}

	/**
	 * @param activeIndex the activeIndex to set
	 */
	public void setActiveIndex(int activeIndex) {
		this.activeIndex = activeIndex;
	}

}
