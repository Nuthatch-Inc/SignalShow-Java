package signals.core;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.SwingUtilities;
import signals.gui.*;
import signals.operation.SquaredMagnitudeOp;

/** Repaint an unchanged library row using SignalShow's renderer on the Swing event thread. */
public final class ThumbnailRepaint {
    private static final com.sun.management.ThreadMXBean threads =
            ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);

    @SuppressWarnings("unchecked")
    static void measure(String label,VerticalThumbnailList list,FunctionProducer input,int size) {
        list.addItem(input);
        var renderer = list.getCellRenderer();
        var target = new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        var canvas = target.createGraphics();
        int[] pixels=((DataBufferInt)target.getRaster().getDataBuffer()).getData();
        int hash=0;
        double[] ms=new double[11],bytes=new double[11];
        try {
            for (int i=-3; i<ms.length; i++) {
                long before=threads.getCurrentThreadAllocatedBytes(), start=System.nanoTime();
                var cell=renderer.getListCellRendererComponent(list,input,list.getListSize()-1,false,false);
                cell.setSize(cell.getPreferredSize());
                Graphics2D g=(Graphics2D)canvas.create();
                g.setClip(0,0,cell.getWidth(),cell.getHeight());
                try { cell.paint(g); } finally { g.dispose(); }
                long elapsed=System.nanoTime()-start, allocated=threads.getCurrentThreadAllocatedBytes()-before;
                int next=Arrays.hashCode(pixels);
                if(i==-3) hash=next;
                else if (next!=hash) throw new AssertionError("changed pixels in "+label+" at "+i);
                if (i>=0) { ms[i]=elapsed/1e6; bytes[i]=allocated; }
            }
        } finally { canvas.dispose(); }
        Arrays.sort(ms); Arrays.sort(bytes);
        System.out.printf("%-12s %7.4f ms %,12.0f B hash %08x colors %d%n", label, ms[5],bytes[5],hash,
                Arrays.stream(pixels).distinct().count());
    }

    public static void main(String[] args) throws Exception {
        int n=Integer.parseInt(args[0]);
        var core = Core.get();
        core.functionCreationOptions=new FunctionCreationOptions();
        core.displayOptions=new DisplayOptions();
        core.colors=new Colors();
        core.borders=new Borders();
        SwingUtilities.invokeAndWait(()->{
            double[] a=new double[n*n],b=new double[n*n];
            for(int y=0;y<n;y++) for (int x=0;x<n;x++) {
                a[y*n+x]=(x%53)-y*.025;
                b[y*n+x]=y%89;
            }
            var signal=FunctionFactory.createFunction2D(a,b,true,"image",n,n);
            var op=(SquaredMagnitudeOp)new SquaredMagnitudeOp().getDefaultInstance();
            var operations=new ArrayList<Operation>(List.of(op));
            var linked=new OperatorSystem2D(new CombineOpsRule(new int[]{op.getPriority(),1},operations),
                    new ArrayList<>(List.of(signal)),operations);
            int size=160;
            var list=new VerticalThumbnailList();
            list.setSelecting(false);
            list.setSize(size,4*size);
            measure("image",list,signal,size);
            measure("intensity",list,linked,size);
            measure("curve",list,FunctionFactory.createFunction1D(Arrays.copyOf(a,1024),
                    Arrays.copyOf(b,1024),true,"curve"),size);
        });
    }
}
