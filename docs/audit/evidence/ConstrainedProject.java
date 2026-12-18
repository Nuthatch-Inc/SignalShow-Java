package signals.core;

import java.nio.file.Files;
import java.nio.file.Path;
import signals.gui.Colors;

/** Generate a valid project in a separate process with a larger heap. */
public class ConstrainedProject {
    public static void main(String[] args) throws Exception {
        var core = Core.get();
        core.functionCreationOptions = new FunctionCreationOptions();
        core.displayOptions = new DisplayOptions();
        core.colors = new Colors();
        Path directory = Path.of(args[0]);
        Path large = directory.resolve("large.ssproj");
        if (!Files.isDirectory(directory) || Files.exists(large))
            throw new IllegalArgumentException("Use a new temporary folder");
        write(large);
        var f = (Function2D)ProjectIO.open(large.toFile()).getLast().getFunction();
        if (f.getDimensionX()!=4096 || f.getDimensionY()!=2048 || f.getReal()[0]!=3 || f.getImaginary()[0]!=4)
            throw new AssertionError("Invalid test input");
        System.out.println("PASS normal open of "+Files.size(large)+" byte project");
    }

    private static void write(Path path) throws Exception {
        var real = new double[4096*2048];
        var imag = new double[real.length];
        real[0]=3;
        imag[0]=4;
        var signal=FunctionFactory.createFunction2D(real,imag,true,"test",4096,2048);
        ProjectIO.output(path.toFile(),signal).save();
    }
}
