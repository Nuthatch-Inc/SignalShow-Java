import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import signals.core.Core;
import signals.core.Function1D;
import signals.core.FunctionFactory;

/** Open a generated project under two small test heap limits. No live files or other windows. */
public class LowMemoryDesktopCheck extends ProjectDesktopCheck {
    public static void main(String[] args) throws Exception {
        long cap=Runtime.getRuntime().maxMemory()/(1024*1024);
        check(cap==128 || cap==160, "Use -Xmx128m or -Xmx160m");
        var large = Path.of(args[0]).toAbsolutePath().resolve("large.ssproj");
        check(Files.size(large)>128L*1024*1024, "Generate the test project first");
        runIsolated(()->{
            Core.get().launchMainGUI();
            Core.getIOOptions().setCurrentDirectory(home.toFile());
            double[] a = new double[128], b = new double[a.length];
            for (int i=0; i<a.length; i++) { a[i]=i-64; b[i]=3-i; }
            var input=FunctionFactory.createFunction1D(a.clone(),b.clone(),true,"working");
            Core.addToMainList(input);
            choose(true,"previous",-1);
            var previous=home.resolve("previous.ssproj");
            byte[] original=Files.readAllBytes(previous);
            // The same project can exceed the entire heap or just the available space.
            // With the larger cap this live buffer simulates other open documents.
            byte[] occupied = cap==160 ? new byte[32*1024*1024] : null;
            String warning=choose(false,large.toString(),-2);
            java.lang.ref.Reference.reachabilityFence(occupied);
            var list=Core.getFunctionList();
            check(list.getListSize()==1 && list.getSelectedItem()==input,"preserve selection");
            check(Arrays.equals(input.getReal(),a) && Arrays.equals(input.getImaginary(),b),"preserve samples");
            check(Arrays.equals(original,Files.readAllBytes(previous)),"preserve earlier save");
            check(Core.getIOOptions().getCurrentDirectory().equals(home.toFile()),"preserve folder");
            choose(true,"retry",-1);
            choose(false,"retry.ssproj",-1);
            var restored=(Function1D)list.getSelectedItem();
            check(restored!=input && list.getListSize()==2 && Arrays.equals(a,restored.getReal())
                    && Arrays.equals(b,restored.getImaginary()),"can save and reopen after refusal");
            System.out.println("PASS preserved earlier project, folder, selection and 128 sample pairs on retry");
            check(warning!=null && warning.contains("memory") && warning.contains("smaller"),
                    "explain memory pressure and the next step");
            check(warning.contains("close unused")== (cap==160), "distinguish heap limit from current usage");
        });
    }
}
