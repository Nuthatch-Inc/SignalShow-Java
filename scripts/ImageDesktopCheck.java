import java.awt.*;
import java.awt.color.ColorSpace;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.image.*;
import java.awt.image.renderable.ParameterBlock;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import signals.core.*;
import signals.operation.*;
import signals.functionterm.*;
import signals.gui.ParameterEditor;
import signals.gui.plot.*;

/** Runs inside one disposable Swing instance. No keyboard, global mouse or OS automation. */
public class ImageDesktopCheck extends ProjectDesktopCheck {
    static final int W = 128, H = 64;

    public static void main(String[] args) throws Exception {
        runIsolated(() -> {
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            repairSignals();
            inspectViews();
            calculations();
            sampledProfile();
            var originalSize=Core.getFrame().getSize();
            Core.getFrame().setSize(800,600);
            try {
                importTiff();
                importAdjacentLevels();
            } finally { Core.getFrame().setSize(originalSize); }
            phasePrecision();
            chooseImageFamily();
        });
    }

    static void chooseImageFamily() {
        String[] labels = {"Multiply a function of x by a function of y",
                "Multiply a function of radius by a function of angle", "Noise", "Image", "Aperture"};
        Class<?>[] terms = {XYFunctionTerm2D.class, PolarFunctionTerm2D.class,
                GaussianNoiseFunctionTerm2D.class, ZeroFunctionTerm2D.class, CylinderFunctionTerm2D.class};
        var frame = Core.getFrame();
        var original = frame.getSize();
        for (int i = 0; i < labels.length; i++) {
            frame.setSize(i < 3 ? new Dimension(800,600) : new Dimension(1280,720));
            action(i % 2 == 0 ? "New 2D Function from Real and Imaginary Parts"
                    : "New 2D Function from Magnitude and Phase").doClick(0);
            frame.validate();
            for (String label : labels) {
                var button = require(label);
                var ax = button.getAccessibleContext();
                var pref = button.getPreferredSize();
                var bounds = button.getVisibleRect();
                check(label.equals(ax.getAccessibleName()) && button.isFocusable()
                        && ax.getAccessibleAction().getAccessibleActionCount() > 0, label);
                check(bounds.width >= pref.width && bounds.height >= pref.height,
                        "clipped caption " + label + " " + bounds + " expected " + pref);
            }
            click(labels[i]);
            var result = (Function2D) Core.getFunctionList().getSelectedItem();
            var termsA = result.getPartA().getTermsList();
            check(termsA.size()==1 && terms[i].isInstance(termsA.getFirst()), "selected " + labels[i]);
            check(result.getFunction() != null, "editable image " + labels[i]);
            Core.removeSelectedFromMainList();
        }
        frame.setSize(original);
        System.out.println("PASS 5 named image choices at compact and laptop sizes and all 5 editor actions");
    }

    static void repairSignals() {
        var library = Core.getFunctionList();
        for (boolean image : new boolean[]{false,true}) {
            double[] a = new double[image ? W * H : W], b = new double[a.length];
            Arrays.fill(a, 3);
            Arrays.fill(b, 4);
            var source = image ? FunctionFactory.createFunction2D(a,b,true,"image",W,H)
                    : FunctionFactory.createFunction1D(a,b,true,"signal");
            var menu = action(image ? "New 2D Mathematical System" : "New 1D Mathematical System");
            Core.addToMainList(source);
            check(menu.isEnabled(),"available input");
            click("Edit Imaginary Part");
            var list = find(Core.getGUI().getContent(),signals.gui.HorizontalThumbnailList.class);
            list.setSelected(0);
            click("Open Parenthesis");
            check(!menu.isEnabled() && source.getFunction()==null,"withhold incomplete input");
            check(!control(Core.getFrame(),"Plot").isEnabled() && !control(Core.getFrame(),"FFT").isEnabled(),
                    "no preview of an incomplete signal");
            checkBlockedExports();
            click("Edit Real Part");
            check(!control(Core.getFrame(),"Histogram").isEnabled(),"unfinished other part");
            click("Edit Imaginary Part");
            list = find(Core.getGUI().getContent(),signals.gui.HorizontalThumbnailList.class);
            list.setSelected(2);
            click("Closed Parenthesis");
            check(menu.isEnabled() && source.getFunction()==source,"restored input and menu");
            click("FFT");
            check(source.getShowState().equals("FFT"),"repaired transform view");
            for(int i=0; i<a.length; i++) {
                near(source.getReal()[i],3,"real");
                near(source.getImaginary()[i],4,"imaginary");
            }
            Core.removeSelectedFromMainList();
            check(library.getListSize()==0 && !menu.isEnabled(),"remove repaired signal");
        }
        System.out.println("PASS incomplete source in both editors, menu and export recovery, FFT and every complex sample");
    }

    // Read the actual displayed pixels, graph and status instead of creating a second view.
    @SuppressWarnings("unchecked")
    static <T> T field(Object value, String name) throws Exception {
        for (Class<?> type = value.getClass(); type != null; type = type.getSuperclass()) {
            try {
                var f = type.getDeclaredField(name);
                f.setAccessible(true);
                return (T) f.get(value);
            } catch (NoSuchFieldException absent) { /* check parent */ }
        }
        throw new AssertionError(value.getClass() + " missing " + name);
    }
    static AbstractButton control(Component c, String name) {
        if (!c.isShowing()) return null;
        if (c instanceof AbstractButton b && (name.equals(b.getText()) || name.equals(b.getToolTipText()))) return b;
        if (c instanceof Container parent) for (Component child : parent.getComponents()) {
            var found = control(child,name);
            if (found != null) return found;
        }
        return null;
    }
    static AbstractButton require(String name) {
        Core.getFrame().validate();
        var b = control(Core.getFrame(),name);
        check(b != null && b.isEnabled(), "Missing or inactive " + name + " in " + Core.getGUI().getContent().getClass());
        return b;
    }
    static void click(String name) {
        require(name).doClick(0);
        Core.getFrame().validate();
    }
    static void near(double actual, double expected, String step) {
        if (!(Math.abs(actual - expected) <= 1e-9)) throw new AssertionError(step + " got " + actual + " expected " + expected);
    }
    static Function2D image(int width,int height,double[] real,double[] imag) {
        return (Function2D)FunctionFactory.createFunction2D(real,imag,false,"test grid",width,height);
    }

    static Function2D ramp(int width, int height) {
        double[] r = new double[width*height], i = new double[r.length];
        for (int n=0; n<r.length; n++) {
            r[n] = -7 + 4.0*(n%width)/(width-1);
            i[n] = -10 + 4.0*(n/width)/(height-1);
        }
        return image(width,height,r,i);
    }

    static void inspectViews() throws Exception {
        var source = ramp(W,H);
        Core.addToMainList(source);
        var list = Core.getFunctionList();
        int first = list.getSelectedIndex();
        click("Plot");
        var view = (Function2DOverviewPanel)Core.getGUI().getContent();
        DisplayCursorPanel[] plots = field(view,"plots");
        ImageCursorPanel cursor = field(view,"largePlotPanel");
        for (int channel : new int[]{0,1,2}) {
            plots[channel].dispatchEvent(new MouseEvent(plots[channel],MouseEvent.MOUSE_PRESSED,
                    System.currentTimeMillis(),0,10,10,1,false));
            Core.getFrame().validate();
            check(cursor.isShowing(),"large view");
            JPanel bar = field(cursor,"toolBar");
            ((JButton)bar.getComponent(0)).doClick(0);
            Object graphic = field(cursor,"graphic");
            if (channel < 2) {
                ImageDisplayMath math = field(graphic,"imageMath");
                near(math.getMinValue(),channel==0 ? -7 : -10,"minimum");
                near(math.getMaxValue(),channel==0 ? -3 : -6,"maximum");
                var pixels = math.getScaledImage().getData();
                for (int y=0; y<H; y++) for (int x=0; x<W; x++) {
                    double unit = channel==0 ? (double)x/(W-1) : (double)y/(H-1);
                    int px = pixels.getMinX()+(int)((x+.5)*pixels.getWidth()/W);
                    int py = pixels.getMinY()+(int)((y+.5)*pixels.getHeight()/H);
                    check(Math.abs(pixels.getSample(px,py,0)-255*unit)<=1.01,"contrast");
                }
            } else {
                int x=3, y=4, pos=(H-1-y)*W+x;
                double a=source.getReal()[pos], b=source.getImaginary()[pos];
                checkReading(cursor,x,y,Math.hypot(a,b));
                click("Squared");
                checkReading(cursor,x,y,a*a+b*b);
                click("Logarithm");
                checkReading(cursor,x,y,Math.log10(a*a+b*b));
                click("Logarithm");
                click("Squared");
                // Exercise the same cursor after replacing its grid with a larger one.
                var big = ramp(W*2,H*2);
                view.setFunction(big);
                ((JButton)((JPanel)field(cursor,"toolBar")).getComponent(0)).doClick(0);
                pos = (2*H-1-y)*2*W+x;
                checkReading(cursor,x,y,Math.hypot(big.getReal()[pos],big.getImaginary()[pos]));
                view.setFunction(source);
            }
            view.updatePlots();
        }
        System.out.println("PASS two negative ranges and 16,384 grayscale values, magnitude, squared, log and larger grid cursor");
        click("Profiles");
        var profile = (ProfilePlot)Core.getGUI().getContent();
        click("Real Part");
        click(" y = ");
        ((ParameterEditor)field(profile,"riseEditor")).setText("0");
        ((ParameterEditor)field(profile,"y0Editor")).setText("3");
        Object g = field(profile,"graphic");
        Line2D line = field(g,"line");
        RenderedImage rendered = field(g,"image");
        PlotCursorPanel graph = field(profile,"plotPanel");
        var row = graph.getGraphic().getDataSequences().getFirst();
        for (int x=0; x<W; x++) {
            double px = rendered.getMinX()+(x+.5)*rendered.getWidth()/W;
            double py = rendered.getMinY()+(H-3-.5)*rendered.getHeight()/H;
            check(line.ptSegDist(px,py) <= 1.5,"profile marker");
            near(row.getYData()[x],source.getReal()[(H-4)*W+x],"profile value");
        }
        click("Histogram");
        Component original = Core.getGUI().getContent();
        Core.addToMainList(ramp(64,128));
        click("Plot");
        list.setSelectedIndex(first);
        var restored = (HistogramCursorPanel)Core.getGUI().getContent();
        check(require("Histogram").isSelected() && original!=restored,"restored histogram");
        for (int c=0; c<2; c++) {
            var seq = restored.getGraphic().getDataSequences().get(c);
            double[] bins = new double[30];
            for(double v : c==0 ? source.getReal() : source.getImaginary())
                bins[Math.min(29,(int)Math.floor((v+10)/(7.0/30)))]++;
            check(Arrays.equals(bins,seq.getYData()),"channel bins");
            for(int k=0;k<30;k++) near(seq.getXData()[k],-10+k*7.0/30,"bin position");
        }
        System.out.println("PASS profile cut, 128 column values, return from a second document to Histogram and 60 bins");
    }

    static void checkReading(ImageCursorPanel cursor, int x, int y, double expected) throws Exception {
        cursor.setCursorLocationX(x);
        cursor.setCursorLocationY(y);
        JLabel label = field(cursor,"label");
        String end = ": (" + (double)x + ", " + (double)y + " ): " + Core.getDisplayOptions().getFormat().format(expected);
        check(label.getText().endsWith(end), "cursor " + label.getText() + " expected " + end);
    }

    static OperatorSystem2D expression(Operation op, FunctionProducer... sources) {
        var ops = new ArrayList<Operation>(List.of(op));
        var tokens = sources.length==1 ? new int[]{op.getPriority(),1} : new int[]{1,op.getPriority(),1};
        var system = new OperatorSystem2D(new CombineOpsRule(tokens,ops),new ArrayList<>(List.of(sources)),ops);
        Core.addToMainList(system);
        check(system.getFunction()!=null && require("Copy Result to Library").isEnabled(),"calculation preview");
        return system;
    }
    static void calculations() {
        int w=32,h=16;
        double[] x=new double[w*h], y=x.clone(), a=x.clone(), b=x.clone();
        for(int k=0;k<x.length;k++) {
            x[k]=(k%w)-9;
            y[k]=2*x[k];
            a[k]=2*x[k]-3*y[k];
            b[k]=2*y[k]+3*x[k];
        }
        var first=image(w,h,a,b);
        var second=image(w,h,x,y);
        Core.addToMainList(first);
        Core.addToMainList(second);
        var ratio=expression(new DivideOp(null),first,second).getFunction();
        for(int k=0;k<x.length;k++) {
            near(ratio.getReal()[k],2,"ratio real");
            near(ratio.getImaginary()[k],3,"ratio imaginary");
        }
        double[] unit = new double[w*h];
        Arrays.fill(unit,-1);
        var sign=image(w,h,unit,new double[w*h]);
        Core.addToMainList(sign);
        var power=(ExponentOp)new ExponentOp().getDefaultInstance();
        power.setValue(0,256);
        var raised=expression(power,sign).getFunction();
        for(int k=0;k<unit.length;k++) {
            near(raised.getReal()[k],1,"even power");
            near(raised.getImaginary()[k],0,"even power imaginary");
        }
        double[] impulse = new double[w*h];
        impulse[w*(h-1)] = 1;
        var point=image(w,h,impulse,new double[w*h]);
        Core.addToMainList(point);
        var pattern=expression(new PhaseDetourHologramOp(new ParameterBlock()),point).getFunction();
        var mask=pattern.getReal();
        check(mask.length==w*h*64,"hologram dimensions");
        for (int k=0;k<mask.length;k++) near(mask[k],k%8==4 ? 1 : 0,"constant carrier");
        System.out.println("PASS 512 quotients including 16 shared zeros, 512 powers, 32,768 corner-impulse Phase Detour samples");
    }

    static FunctionPart2D part(FunctionTerm2D term) {
        return new FunctionPart2D(new ArrayList<>(List.of(term)),CombineTermsRule.getDefaultRule());
    }
    static ParameterEditor amplitudeControl(Component c) {
        if (!c.isShowing()) return null;
        if (c instanceof JLabel l && l.getText() != null && "Amplitude:".equals(l.getText().trim())
                && l.getLabelFor() instanceof ParameterEditor p && p.isShowing()) return p;
        if (c instanceof Container parent) for (var child : parent.getComponents()) {
            var p = amplitudeControl(child);
            if (p != null) return p;
        }
        return null;
    }
    static void phasePrecision() throws Exception {
        var a = (ConstantFunctionTerm2D) new ConstantFunctionTerm2D().getDefaultInstance();
        var b = (ConstantFunctionTerm2D) new ConstantFunctionTerm2D().getDefaultInstance();
        a.setAmplitude(5);
        b.setAmplitude(0);
        // A library duplicate opens with the existing terms ready for editing.
        var image = new MagPhaseFunction2D(part(a),part(b),"Constant phase",W,H,true).clone();
        var list = Core.getFunctionList();
        Core.addToMainList(image);
        double maxError = 0;
        for (int expected : new int[]{3,-3}) {
            click("Edit Phase");
            var spinner = amplitudeControl(Core.getFrame());
            check(spinner != null && spinner.getAccessibleContext().getAccessibleName().trim().equals("Amplitude:"),
                    "visible phase amplitude");
            var field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
            double angle = Math.atan2(4,expected);
            field.setText(Double.toString(angle));
            field.postActionEvent();
            spinner.commitEdit();
            check(spinner.getValue().equals(angle),"committed phase");
            click("Edit Magnitude");
            var linked = expression((RealOp) new RealOp().getDefaultInstance(),image);
            String name = "phase" + expected;
            choose(true,name,-1);
            choose(false,name+".ssproj",-1);
            var loaded = (OperatorSystem2D) list.getSelectedItem();
            check(loaded != linked && loaded.getInputList().getFirst() != image,"reopened operator and source");
            for (var calc : List.of(linked, loaded)) {
                var original = calc.getInputList().getFirst().getFunction();
                var result = calc.getFunction().getReal();
                for (int i = 0; i < W * H; i++) {
                    maxError = Math.max(maxError,Math.abs(original.getReal()[i]-expected));
                    maxError = Math.max(maxError,Math.abs(original.getImaginary()[i]-4));
                    maxError = Math.max(maxError,Math.abs(result[i]-expected));
                }
            }
            check(maxError < 1e-14,"phase error " + maxError);
            list.setSelectedIndex(list.getListSize()-2);
            image = (MagPhaseFunction2D) list.getSelectedItem();
        }
        System.out.println("PASS phase entry, commit, part switch, linked Real and two project reopens, max error " + maxError);
    }

    static void sampledProfile() {
        var base = new DataFunctionTerm1D();
        var data = new DataFunctionTerm1D(base.getDefaultParamBlock().addSource(new double[]{0,2,4,6}));
        data.setCenter(4);
        data.setWidth(3.5);
        data.setMode(Constants.SCALE_AND_PAD_MODE);
        var one = new ConstantFunctionTerm1D().getDefaultInstance();
        var radial = new PolarFunctionTerm2D(new ParameterBlock().addSource(data).addSource(one));
        var other = (Function2D)FunctionFactory.createFunction2D(new double[W*H],new double[W*H],true,"zero",W,H);
        var source = new RealImagFunction2D(part(radial),other.getPartB(),"measured radius",W,H,true);
        Core.addToMainList(source);
        click("Edit Real Part");
        click("Duplicate");
        var copy = (Function2D)Core.getFunctionList().getSelectedItem();
        check(copy!=source && copy.getPartA()!=source.getPartA(),"separate definition");
        for(var signal : List.of(source,copy)) {
            double[] r=signal.getReal();
            for(int k=0; k<r.length;k++) {
                double radius = Math.hypot(k%W-W/2,H/2-1-k/W);
                near(r[k],radius>=1 && radius<=7 ? radius-1 : 0,"radial profile");
            }
        }
        System.out.println("PASS edit, duplicate and 16,384 radial samples in independent definitions");
    }

    static double value(int x,int y) { return ((3*x+5*y)%128-32)/64.0; }
    static void importTiff() throws Exception {
        var colors = new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_GRAY),false,false,
                Transparency.OPAQUE,DataBuffer.TYPE_FLOAT);
        var layout = new ComponentSampleModel(DataBuffer.TYPE_FLOAT,W,H,1,W,new int[]{0});
        var raster = Raster.createWritableRaster(layout,new DataBufferFloat(W*H),null);
        for(int y=0;y<H;y++) for(int x=0;x<W;x++) raster.setSample(x,y,0,value(x,y));
        var path = home.resolve("fractional.tif").toFile();
        check(ImageIO.write(new BufferedImage(colors,raster,false,null),"TIFF",path),"floating-point TIFF fixture");
        checkImage(path, "TIFF", .5, ImageDesktopCheck::value);
    }

    static void importAdjacentLevels() throws Exception {
        var pgm = home.resolve("adjacent.pgm");
        var png = home.resolve("red.png");
        var colors = new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_sRGB), false, false,
                Transparency.OPAQUE, DataBuffer.TYPE_USHORT);
        var rgb = Raster.createInterleavedRaster(DataBuffer.TYPE_USHORT, W, H, 3, null);
        try (var file = new java.io.DataOutputStream(Files.newOutputStream(pgm))) {
            file.writeBytes("P5\n" + W + " " + H + "\n65535\n");
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int level = 2560 + (x + y) % 2;
                file.writeShort(level);
                rgb.setPixel(x, y, new int[]{level, 5000, 40000});
            }
        }
        check(ImageIO.write(new BufferedImage(colors, rgb, false, null), "PNG", png.toFile()), "16-bit RGB fixture");
        checkImage(pgm.toFile(), "PGM", 2560.5, (x, y) -> 2560 + (x + y) % 2);
        checkImage(png.toFile(), "PNG", 2560.5 / 257, (x, y) -> (2560 + (x + y) % 2) / 257.0);
    }

    interface Sample { double at(int x, int y); }

    static void checkImage(java.io.File path, String kind, double cutoff,
            Sample sample) throws Exception {
        var term = (DataFunctionTerm2D)new DataFunctionTerm2D().getDefaultInstance();
        term.setWidth(W);
        term.setHeight(W);
        var other = (Function2D)FunctionFactory.createFunction2D(new double[W*W],new double[W*W],true,"zero",W,W);
        var source = new RealImagFunction2D(part(term),other.getPartB(),kind + " import",W,W,true);
        Core.addToMainList(source);
        click("Edit Real Part");
        Core.getFrame().validate();
        for(String action:new String[]{"Load Image","Load Text File"}) {
            var b=require(action);
            check(b.getWidth()>0 && b.getVisibleRect().equals(new Rectangle(b.getSize())),action+" clipped");
        }
        boolean[] approved = {false};
        var approve = new Timer(25,e -> {
            for(Window window : Window.getWindows()) if (window instanceof JDialog d && d.isShowing()) {
                var chooser = find(d,JFileChooser.class);
                if (chooser != null) {
                    chooser.setSelectedFile(path);
                    check(path.equals(chooser.getSelectedFile()),"selected test " + kind);
                    approved[0] = true;
                    chooser.approveSelection();
                }
            }
        });
        approve.start();
        try { click("Load Image"); } finally { approve.stop(); }
        check(approved[0],"approved image chooser");
        // Allow SwingWorker to publish into the current editor before opening an operation.
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        long end = System.nanoTime()+5_000_000_000L;
        var ready = new Timer(20,e -> {
            if (term.hasData() || failure!=null || System.nanoTime()>end) loop.exit();
        });
        ready.start();
        try { loop.enter(); } finally { ready.stop(); }
        check(term.hasData(),"load finished");
        Core.getFrame().validate();
        var panel=find(Core.getGUI().getContent(),signals.gui.datagenerator.InteractiveFunctionTerm2DDisplay.class);
        check(panel!=null && panel.isShowing() && panel.getWidth()>0 &&
            panel.getVisibleRect().equals(new Rectangle(panel.getSize())),"compact " + kind + " preview");
        var axes=(JComponent)panel.getComponent(0);
        check(axes.getVisibleRect().equals(new Rectangle(axes.getSize())),"compact " + kind + " axes");
        var raw = source.getReal().clone();
        var real = expression((RealOp)new RealOp().getDefaultInstance(),source);
        var threshold = (ThresholdOp)new ThresholdOp().getDefaultInstance();
        threshold.setValue(2,cutoff);
        var out = expression(threshold,real).getFunction();
        for(int n=0;n<W*W;n++) {
            int x=n%W,y=n/W-(W-H)/2;
            double expected = y<0 || y>=H ? 0 : sample.at(x,y);
            near(raw[n],expected,"loaded " + kind);
            near(out.getReal()[n],expected>=cutoff ? 1 : 0,"thresholded " + kind);
            near(out.getImaginary()[n],0,"thresholded imaginary part of " + kind);
        }
        System.out.println("PASS " + kind + " through Load Image and linked Real and Threshold, 16,384 outputs");
        var dest = home.resolve(kind + "-threshold.txt");
        var submit = new Timer(25,e -> {
            for (Window w : Window.getWindows()) if (w instanceof signals.gui.SaveComplexDialog d && d.isShowing()) {
                ((Timer)e.getSource()).stop();
                JTextField file = find(d,JTextField.class);
                file.setText(dest.toString());
                check(file.getText().equals(dest.toString()),"disposable export destination");
                control(d,"Export").doClick(0);
            }
        });
        submit.start();
        try { action("Export Complex Samples…").doClick(0); } finally { submit.stop(); }
        // Parse the file independently of the application reader.
        var lines = Files.readAllLines(dest);
        check(lines.get(0).equals("2D 128 128") && lines.get(1).equals("true"),"output dimensions and origin");
        int count = 0;
        for (String line : lines.subList(3,lines.size())) {
            if (line.isBlank()) continue;
            String[] tokens = line.strip().split("\\s+");
            check(tokens.length==W,"row length");
            for (String token : tokens) {
                int x=count%W, y=count/W-(W-H)/2;
                double expected = y>=0 && y<H && sample.at(x,y)>=cutoff ? 1 : 0;
                near(Double.parseDouble(token),expected,"exported sample");
                count++;
            }
        }
        check(count==2*W*W,"two complete channels");
        System.out.println("PASS independent file check of 32,768 exported values in two channels");
    }

}
