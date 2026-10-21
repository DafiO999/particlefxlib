package dev.particlefxlib.api.animation;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;

/** Opt-in CPU/allocation comparison; timings are diagnostic, never a flaky test assertion. */
public final class TrailBenchmark {
    private static volatile Object sink;
    private static final ThreadMXBean MEMORY=(ThreadMXBean)ManagementFactory.getThreadMXBean();

    public static void main(String[] args) {
        MEMORY.setThreadAllocatedMemoryEnabled(true);
        for(int i=0;i<4;i++) {run(false,100_000);run(true,100_000);}
        double[] oldNs=new double[7],newNs=new double[7],oldBytes=new double[7],newBytes=new double[7];
        for(int i=0;i<7;i++) {
            var old=run(false,500_000);var current=run(true,500_000);
            oldNs[i]=old[0];oldBytes[i]=old[1];newNs[i]=current[0];newBytes[i]=current[1];
        }
        System.out.printf("History update + interpolated head: original %.1f ns / %.1f B, optimized %.1f ns / %.1f B (median, per particle tick)%n",
            median(oldNs),median(oldBytes),median(newNs),median(newBytes));
    }
    private static double median(double[] values) {Arrays.sort(values);return values[values.length/2];}
    private static double[] run(boolean optimized,int count) {
        var old=new ReferenceOrbTrail();var trail=new OrbTrail();
        long thread=Thread.currentThread().threadId(),bytes=MEMORY.getThreadAllocatedBytes(thread),start=System.nanoTime();
        for(int tick=1;tick<=count;tick++) {
            double x=(tick%100)*.01,y=(tick%70)*.02;
            if(optimized) {trail.update(tick,x-.01,y-.02,0,x,y,0);sink=trail.sample(.5f,0);}
            else {old.update(tick,new OrbVector(x-.01,y-.02,0),new OrbVector(x,y,0));sink=old.sample(.5f,0);}
        }
        return new double[]{(System.nanoTime()-start)/(double)count,(MEMORY.getThreadAllocatedBytes(thread)-bytes)/(double)count};
    }
}
