import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.*;
import javax.swing.*;
import signals.core.*;
import signals.operation.*;
import signals.gui.datagenerator.*;

/**
 * In-process integration test of the packaged Swing menus, dialogs, editor and model.
 * Uses only this JVM's test window and a disposable home. No external UI control.
 */
public class ProjectDesktopCheck {
    static Path home;
    static Throwable failure;
    static void check(boolean ok, String step) {
        if (!ok) throw new AssertionError(step);
    }
    static <T> T find(Component c, Class<T> type) {
        if (type.isInstance(c)) return type.cast(c);
        if (c instanceof Container parent) {
            for (Component child : parent.getComponents()) {
                T match = find(child, type);
                if (match != null) return match;
            }
        }
        return null;
    }
    static JButton button(Component c, String text) {
        if (c instanceof JButton b && (text.equals(b.getText()) || text.equals(b.getToolTipText()))) return b;
        if (c instanceof Container parent) {
            for (Component child : parent.getComponents()) {
                JButton found = button(child,text);
                if (found != null) return found;
            }
        }
        return null;
    }
    static JMenuItem action(String name) {
        var bar = Core.getFrame().getJMenuBar();
        for (int i = 0; i < bar.getMenuCount(); ++i) {
            var item = menu(bar.getMenu(i), name);
            if (item != null) return item;
        }
        throw new AssertionError("Missing " + name);
    }
    static JMenuItem menu(JMenu m, String name) {
        for (int j=0; j<m.getItemCount(); j++) {
            JMenuItem item = m.getItem(j);
            if (item != null && name.equals(item.getText())) return item;
            if (item instanceof JMenu nested) {
                var found = menu(nested, name);
                if (found != null) return found;
            }
        }
        return null;
    }
    static String choose(boolean save, String name, int answer) {
        return choose(save, name, answer, answer == -2);
    }
    static String choose(boolean save, String name, int answer, boolean expectWarning) {
        JMenuItem item = action(save ? "Save Project…" : "Open Project…");
        check(item.isEnabled(), "menu enabled " + name);
        boolean[] saw = new boolean[3];
        String[] warning = {null};
        var timer = new Timer(25, event -> {
            for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                JFileChooser chooser = find(w, JFileChooser.class);
                if (chooser != null && !saw[0]) {
                    saw[0] = true;
                    if (name == null) { chooser.cancelSelection(); continue; }
                    File file = home.resolve(name).toFile();
                    chooser.setSelectedFile(file);
                    check(file.equals(chooser.getSelectedFile()), "chooser selection");
                    chooser.approveSelection();
                }
                JOptionPane pane = find(w, JOptionPane.class);
                if (pane != null) {
                    if (d.getTitle().equals("Replace Project")) {
                        saw[1] = true; pane.setValue(answer);
                    } else {
                        saw[2] = true;
                        warning[0] = String.valueOf(pane.getMessage());
                        System.out.println("message " + d.getTitle()+" "+pane.getMessage());
                        pane.setValue(JOptionPane.OK_OPTION);
                    }
                }
            }
        });
        timer.start();
        try { item.doClick(0); } finally { timer.stop(); }
        check(saw[0], "chooser opened");
        check(saw[1] == (answer==0 || answer==1), "expected replacement confirmation " + name);
        check(saw[2] == expectWarning, "unexpected failure "+name);
        return warning[0];
    }
    static void run() throws Exception {
        Core.get().launchMainGUI();
        Core.getIOOptions().setCurrentDirectory(home.toFile());
        check(!action("Save Project…").isEnabled(), "nothing to save");
        check(action("Open Project…").isEnabled(), "can open empty");
        choose(false, null, -1);
        var list = Core.getFunctionList();
        check(list.getListSize()==0,"cancel opening");
        for (boolean image : new boolean[]{false, true}) {
            var menu = action(image ? "New 2D Mathematical System" : "New 1D Mathematical System");
            check(!menu.isEnabled(), "no inputs yet");
            // Direct additions include profile samples and the convolution demo.
            list.addItem(image ? FunctionFactory.createFunction2D(new double[256],new double[256],true,"test",16,16)
                    : FunctionFactory.createFunction1D(new double[256],new double[256],true,"test"));
            check(menu.isEnabled(),"direct addition enables operations");
            Core.removeSelectedFromMainList();
            check(!menu.isEnabled() && Core.getNum1DFunctions()==0 && Core.getNum2DFunctions()==0,
                    "removing last input disables operations in that dimension");
        }
        action("New 1D Complex Exponential").doClick(0);
        Function1D one = (Function1D)list.getSelectedItem();
        double[] original = one.getReal().clone();
        choose(true,null,-1);
        choose(true,"waves",-1);
        Path file = home.resolve("waves.ssproj");
        check(Files.isRegularFile(file), "extension");
        byte[] bytes = Files.readAllBytes(file);
        choose(true,"waves",JOptionPane.NO_OPTION);
        check(Arrays.equals(bytes, Files.readAllBytes(file)), "declined overwrite");
        choose(true,"waves.ssproj",JOptionPane.YES_OPTION);
        choose(false,"waves.ssproj",-1);
        check(list.getListSize()==2,"append");
        var copy = (Function1D)list.getSelectedItem();
        check(copy != one && copy.getType()==Constants.FunctionType.COMPLEX, "complex editor");
        check(Arrays.equals(original,copy.getReal()),"initial complex signal");
        System.out.println("PASS menu availability, chooser cancels, pre-defined complex signal, extension, decline/accept replacement and reopen");
        int w=95,h=63;
        var re = new double[w*h]; var im = new double[w*h]; Arrays.fill(re,3); Arrays.fill(im,4);
        var input=FunctionFactory.createFunction2D(re,im,true,"mixed",w,h);
        Core.addToMainList(input);
        var operations=new ArrayList<Operation>(List.of(new SquareRootOp(null)));
        var calc=new OperatorSystem2D(new CombineOpsRule(new int[]{6,1},operations),new ArrayList<>(List.of(input)),operations);
        Core.addToMainList(calc);
        check(calc.getFunction().getReal()[0]==2,"editor result before save");
        choose(true,"complex-root",-1);
        choose(false,"complex-root.ssproj",-1);
        check(list.getListSize()==6,"root and one source only");
        var restored=(OperatorSystem2D)list.getSelectedItem();
        check(restored!=calc && restored.getInputList().getFirst()==list.getItemAt(4),"restored link");
        check(Core.getGUI().getContent() instanceof CreateOperationSystem2DPanel, "editor visible");
        check(restored.getOpList().getFirst() instanceof SquareRootOp,"principal root menu");
        var image=(Function2D)restored.getFunction();
        check(image.getDimensionX()==w && image.getDimensionY()==h && image.isZeroCentered(),"dimensions and origin");
        for(int k=0;k<w*h;k++) check(image.getReal()[k]==2 && image.getImaginary()[k]==1,"root sample "+k);
        list.setSelectedIndex(4);
        check(list.getSelectedItem() instanceof Function2D,"editable input");
        list.setSelectedIndex(5);
        check(restored.getFunction().getReal()[0]==2,"return to calculation");
        byte[] bad=Files.readAllBytes(home.resolve("complex-root.ssproj")); bad[bad.length-1]^=1;
        Files.write(home.resolve("broken.ssproj"),bad);
        choose(false,"broken.ssproj",-2);
        check(list.getListSize()==6 && list.getSelectedItem()==restored,"preserve active editor after error");
        action("Lissajou Figure").doClick(0);
        for (String title : List.of("Save Project…", "Export Complex Samples…", "Export Function as Data or Image…"))
            check(!action(title).isEnabled(), "demo disables " + title);
        check(action("Save Screen Shot…").isEnabled(), "demo supports screenshots");
        list.setSelectedIndex(5);
        check(action("Save Project…").isEnabled() && action("Export Complex Samples…").isEnabled(),
                "returning to the signal re-enables project and sample actions");
        System.out.println("PASS selected demo and restored project menu states");
        System.out.println("PASS 95 × 63 linked root, 5985 samples, switch source/result, damaged file recovery");

        action("New 1D Complex Poisson Process").doClick(0);
        var field = (Function1D) list.getSelectedItem();
        double[] events = field.getReal().clone(), phases = field.getImaginary().clone();
        check(Arrays.stream(phases).anyMatch(x -> x != 0), "nonempty random phase");
        choose(true, "events", -1);
        choose(false, "events.ssproj", -1);
        var reopened = (Function1D) list.getSelectedItem();
        check(reopened != field && Arrays.equals(events, reopened.getReal())
                && Arrays.equals(phases, reopened.getImaginary()), "both seeded channels");

        var divide = new DivideOp(null);
        divide.setSelected(true);
        var eta = new CepstrumOp(null);
        eta.setMode(CepstrumOp.Mode.COMPLEX);
        var ops = new ArrayList<Operation>(List.of(eta, divide));
        var rule = new CombineOpsRule(new int[]{eta.getPriority(),8,1,divide.getPriority(),1,9}, ops);
        var linked = new OperatorSystem1D(rule, new ArrayList<>(List.of(reopened,reopened)), ops);
        Core.addToMainList(linked);
        double[] result = linked.getFunction().getReal().clone();
        double[] resultI = linked.getFunction().getImaginary().clone();
        choose(true, "field", -1);
        choose(false, "field.ssproj", -1);
        var loaded = (OperatorSystem1D) list.getSelectedItem();
        check(loaded.getInputList().get(0) == loaded.getInputList().get(1), "shared field");
        check(((CepstrumOp)loaded.getOpList().get(0)).getMode() == CepstrumOp.Mode.COMPLEX,
                "complex cepstrum restored");
        check(((DivideOp)loaded.getOpList().get(1)).isSelected(), "regularization restored");
        check(Arrays.equals(result, loaded.getFunction().getReal())
                && Arrays.equals(resultI, loaded.getFunction().getImaginary()), "recomputed complex field");
        System.out.println("PASS seeded Poisson from menu, shared input, regularized divide and complex cepstrum");
        int count = Core.getNum1DFunctions();
        JButton copyButton = button(Core.getGUI().getContent(),"Copy Result to Library");
        check(copyButton != null && copyButton.isEnabled(),"can copy evaluated result");
        copyButton.doClick(0);
        var samples = (Function1D) list.getSelectedItem();
        check(Core.getNum1DFunctions() == count + 1 && !loaded.getInputList().contains(samples),
                "copy joins the library");
        check(Arrays.equals(result,samples.getReal()) && Arrays.equals(resultI,samples.getImaginary())
                && samples.getReal()!=loaded.getFunction().getReal(),"independent sampled copy");
        Core.removeSelectedFromMainList();
        check(Core.getNum1DFunctions() == count && list.getSelectedItem() == loaded
                && action("New 1D Mathematical System").isEnabled(), "remove only the copy");
        System.out.println("PASS direct additions, copy result, remove, menu availability and return to linked editor");
        int upstreamIndex = list.getListSize()-1;
        var power = new SquaredMagnitudeOp(null);
        var nextOps = new ArrayList<Operation>(List.of(power));
        var nextRule = new CombineOpsRule(new int[]{power.getPriority(), 1}, nextOps);
        var downstream = new OperatorSystem1D(nextRule, new ArrayList<>(List.of(loaded)), nextOps);
        Core.addToMainList(downstream);
        check(downstream.getFunction()!=null,"valid linked output");
        list.setSelectedIndex(upstreamIndex);
        button(Core.getGUI().getContent(),"Clear").doClick(0);
        check(loaded.getFunction()==null,"clear published to library");
        list.setSelectedIndex(upstreamIndex+1);
        check(downstream.getInputList().getFirst()==loaded && downstream.getFunction()==null,"preserve link");
        var content = Core.getGUI().getContent();
        check(!button(content,"Copy Result to Library").isEnabled(),"disable copy of incomplete result");
        var frame = Core.getFrame();
        frame.validate();
        var bitmap = new java.awt.image.BufferedImage(frame.getWidth(),frame.getHeight(),2);
        var g = bitmap.createGraphics();
        try { frame.paint(g); } finally { g.dispose(); }
        check(repairHint(content),"guide to repair linked input");
        checkBlockedExports();
        list.setSelectedIndex(upstreamIndex);
        button(Core.getGUI().getContent(),"New Term").doClick(0);
        check(loaded.getFunction()!=null,"new input available in upstream editor");
        list.setSelectedIndex(upstreamIndex+1);
        content = Core.getGUI().getContent();
        check(downstream.getInputList().getFirst()==loaded && downstream.getFunction()!=null,"repair preserves link");
        check(button(content,"Copy Result to Library").isEnabled() && !repairHint(content),"restore valid copy");
        System.out.println("PASS cleared link, paint and repair hint, blocked exports, linked result after new input");
    }
    static boolean repairHint(Component component) {
        if (component instanceof JLabel label && label.isShowing()) {
            String text = label.getAccessibleContext().getAccessibleName();
            if (text!=null && text.contains("Input 1 has no result")) return true;
        }
        if (component instanceof Container parent)
            for (Component child : parent.getComponents()) if (repairHint(child)) return true;
        return false;
    }
    static void checkBlockedExports() {
        for (String name : List.of("Export Complex Samples…", "Export Function as Data or Image…")) {
            boolean[] warned = {false};
            var close = new Timer(25, event -> {
                for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) {
                    var pane = find(d, JOptionPane.class);
                    if (pane==null) { d.dispose(); continue; }
                    warned[0] = d.getTitle().equals("Cannot Export Samples");
                    pane.setValue(JOptionPane.OK_OPTION);
                }
            });
            close.start();
            try { action(name).doClick(0); } finally { close.stop(); }
            check(warned[0],"blocked incomplete " + name);
        }
    }
    public static void main(String[] args) throws Exception {
        runIsolated(ProjectDesktopCheck::run);
    }
    interface DesktopExercise { void run() throws Exception; }
    static void runIsolated(DesktopExercise exercise) throws Exception {
        home = Path.of(System.getProperty("user.home"));
        try (var contents = Files.list(home)) {
            if (!home.getFileName().toString().startsWith("swing-check-") || contents.findAny().isPresent())
                throw new IllegalArgumentException("Use a fresh temporary swing-check- directory.");
        }
        Thread.ofPlatform().daemon().start(()->{try {Thread.sleep(45000);}catch(Exception e){return;}
            System.err.println("Watchdog timeout"); System.exit(3);});
        Thread.setDefaultUncaughtExceptionHandler((t,e)->{failure=e;e.printStackTrace();});
        SwingUtilities.invokeAndWait(()->{
            try {exercise.run();} catch(Throwable t){failure=t;t.printStackTrace();}
            finally {for(Window w : Window.getWindows())w.dispose();}
        });
        System.exit(failure==null ? 0 : 1);
    }
}
