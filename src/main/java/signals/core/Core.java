package signals.core;

import javax.swing.JFrame;

import signals.gui.Colors;
import signals.gui.GUI;
import signals.gui.VerticalThumbnailList;
import signals.gui.Borders;

/**
 * This is the main access point for all core functionality
 * in SignalShow. Allows control and creation of functionCreationOptions,
 * variables, the GUI, and various widgets. The class is
 * implemented using the singleton design pattern. Other
 * classes should call methods like this: Core.get().method()
 * This class also acts as a wrapper for various parts of the
 * interface and other core functionality.
 */
public class Core {

	/**
	 * this gets rid of exception for not using native acceleration
	 */
	static {
		System.setProperty("com.sun.media.jai.disableMediaLib", "true");
	}

	// GUI
	GUI gui;

	// Options
	FunctionCreationOptions functionCreationOptions;
	DisplayOptions displayOptions;
	IOOptions ioOptions;

	// Configuration
	Config config;

	// Borders
	Borders borders;

	// Colors
	Colors colors;

	// Data Generators
	DataGeneratorCollections dataGeneratorCollections;

	/**
	 * Private constructor suppresses generation of a (public) default constructor
	 */
	private Core() {
	}

	/**
	 * SingletonCoreHolder is loaded on the first execution of
	 * Singleton.getInstance()
	 * or the first access to SingletonHolder.INSTANCE, not before.
	 */
	private static class SingletonCoreHolder {

		private final static Core INSTANCE = new Core();

	}

	/**
	 * Accessor for the singleton instance of Core
	 * 
	 * @return the singleton instance of Core
	 */
	public static Core get() {

		return SingletonCoreHolder.INSTANCE;

	}

	/**
	 * @return the functionCreationOptions
	 */
	public static FunctionCreationOptions getFunctionCreationOptions() {
		return get().functionCreationOptions;
	}

	/**
	 * @return the widgets
	 */
	public static Borders getBorders() {
		return get().borders;
	}

	/**
	 * 
	 * @return the main gui
	 */
	public static GUI getGUI() {

		return get().gui;
	}

	/**
	 * 
	 * @return the colors
	 */
	public static Colors getColors() {

		return get().colors;
	}

	/**
	 * @return the displayOptions
	 */
	public static DisplayOptions getDisplayOptions() {
		return get().displayOptions;
	}

	/**
	 * @return the configuration
	 */
	public static Config getConfig() {
		return get().config;
	}

	/**
	 * @return the dataGeneratorCollections
	 */
	public static DataGeneratorCollections getDataGeneratorCollections() {
		return get().dataGeneratorCollections;
	}

	public static IOOptions getIOOptions() {

		return get().ioOptions;
	}

	/**
	 * 
	 * @return the main frame
	 */
	public static JFrame getFrame() {

		return getGUI().getFrame();
	}

	public static VerticalThumbnailList getFunction1DList() {

		return getGUI().getFunction1DList();
	}

	public static VerticalThumbnailList getFunction2DList() {

		return getGUI().getFunction2DList();
	}

	public static VerticalThumbnailList getFunctionList() {

		return getGUI().getFunctionList();
	}

	public static void addToMainList(Object item) {
		getFunctionList().addItem(item);
	}

	public static void addProjectToMainList(java.util.List<FunctionProducer> project) {
		getFunctionList().addProject(project);
	}

	public static void removeSelectedFromMainList() {
		getFunctionList().removeSelected();
	}

	public static int getNum1DFunctions() {
		return getFunctionList().countSignals(Function1D.class);
	}

	public static int getNum2DFunctions() {
		return getFunctionList().countSignals(Function2D.class);
	}

	/**
	 * Launches the main user interface in a new window
	 */
	public void launchMainGUI() {

		config = new Config(); // Load user preferences
		dataGeneratorCollections = new DataGeneratorCollections();
		functionCreationOptions = new FunctionCreationOptions();
		displayOptions = new DisplayOptions();
		colors = new Colors();
		borders = new Borders();
		ioOptions = new IOOptions();
		gui = new GUI();
	}

}
