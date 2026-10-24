package dev.particlefxlib.api.animation;

import com.sun.management.ThreadMXBean;
import dev.particlefxlib.internal.client.CloudSampler;
import dev.particlefxlib.internal.client.EmissionReservations;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;

/** Opt-in CPU/allocation comparison against the pre-optimization emission paths. */
public final class EmissionBenchmark {
    private static final ThreadMXBean MEMORY=(ThreadMXBean)ManagementFactory.getThreadMXBean();
    private static volatile double sink;
    private record Reservation(long expires,int count) {}
    public static void main(String[] args) {
        MEMORY.setThreadAllocatedMemoryEnabled(true);
        compare("Cloud layout + drift, per puff",true);
        compare("Emitter reservation bookkeeping, per busy tick",false);
    }
    private static void compare(String label,boolean cloud) {
        for(int i=0;i<4;i++) {run(cloud,false,20_000);run(cloud,true,20_000);}
        double[][] samples=new double[4][7];
        for(int i=0;i<7;i++) {
            // Alternate order to reduce warmup/thermal bias.
            for(int j=0;j<2;j++) {
                boolean optimized=(j+i)%2==1;var result=run(cloud,optimized,100_000);
                int slot=optimized?2:0;samples[slot][i]=result[0];samples[slot+1][i]=result[1];
            }
        }
        for(var values:samples)Arrays.sort(values);
        System.out.printf("%s: original %.1f ns / %.1f B, optimized %.1f ns / %.1f B (median)%n",label,
            samples[0][3],samples[1][3],samples[2][3],samples[3][3]);
    }
    private static double[] run(boolean cloud,boolean optimized,int count) {
        long thread=Thread.currentThread().threadId(),bytes=MEMORY.getThreadAllocatedBytes(thread),start=System.nanoTime();
        if(cloud)cloud(optimized,count);else reservations(optimized,count);
        double operations=cloud?count*12d:count;
        return new double[]{(System.nanoTime()-start)/operations,(MEMORY.getThreadAllocatedBytes(thread)-bytes)/operations};
    }
    private static void cloud(boolean optimized,int count) {
        var cloud=new MistCloud(12,.65);var motion=MistCloud.Motion.DEFAULT;double consumed=0;
        for(int emission=0;emission<count;emission++) {
            double phase=(emission%997)/997d;
            if(optimized) {
                var samples=new CloudSampler(cloud,motion,phase);
                for(int i=0;i<12;i++) {samples.sample(i);consumed+=samples.x+samples.y+samples.z+samples.dx+samples.dy+samples.dz;}
            } else {
                var unit=new MistCloud(12,1);
                for(int i=0;i<12;i++) {
                    var offset=motion.offset(cloud.offset(i,phase));var drift=motion.velocity(unit.offset(i,phase));
                    consumed+=offset.x()+offset.y()+offset.z()+drift.x()+drift.y()+drift.z();
                }
            }
        }
        sink=consumed;
    }
    private static void reservations(boolean optimized,int count) {
        var reference=new ArrayList<Reservation>();var current=new EmissionReservations(128);long consumed=0;
        for(int tick=0;tick<count;tick++) {
            final int now=tick;
            int live;
            if(optimized)live=current.expire(now);
            else {reference.removeIf(r->r.expires<=now);live=reference.stream().mapToInt(Reservation::count).sum();}
            int emitted=Math.min(32,128-live);
            for(int i=0;i<emitted;i++) {
                long expiry=tick+2+(i%7);
                if(optimized)current.add(expiry,1);else reference.add(new Reservation(expiry,1));
            }
            consumed+=live+emitted;
        }
        sink=consumed;
    }
}
