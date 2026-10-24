package dev.particlefxlib.api.animation;

import dev.particlefxlib.internal.client.CloudSampler;
import dev.particlefxlib.internal.client.EmissionReservations;
import java.util.ArrayList;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmissionOptimizationTest {
    @Test void combinedCloudSamplingExactlyPreservesPlacementAndDrift() {
        var motions=new MistCloud.Motion[]{MistCloud.Motion.DEFAULT,
            new MistCloud.Motion(new OrbVector(0,.2,4),0,-.02),
            new MistCloud.Motion(new OrbVector(4,2,.5),.25,.25),
            new MistCloud.Motion(new OrbVector(-0.0,4,0),.25,-.25)};
        for(int count=1;count<=32;count++)for(double radius:new double[]{0,-0.0,Double.MIN_VALUE,.17,.65,4})
            for(double phase:new double[]{0,.17,.83,-2.3,Double.MAX_VALUE,-Double.MAX_VALUE})for(var motion:motions) {
                var cloud=new MistCloud(count,radius);var unit=new MistCloud(count,1);
                var sampler=new CloudSampler(cloud,motion,phase);
                for(int i=0;i<count;i++) {
                    sampler.sample(i);
                    var position=motion.offset(cloud.offset(i,phase));var velocity=motion.velocity(unit.offset(i,phase));
                    assertArrayEquals(new long[]{bits(position.x()),bits(position.y()),bits(position.z()),bits(velocity.x()),bits(velocity.y()),bits(velocity.z())},
                        new long[]{bits(sampler.x),bits(sampler.y),bits(sampler.z),bits(sampler.dx),bits(sampler.dy),bits(sampler.dz)});
                }
            }
    }
    private static long bits(double value) {return Double.doubleToRawLongBits(value);}

    private record Reservation(long expires,int count) {}
    @Test void boundedBookkeepingMatchesOriginalBudgetsAcrossMixedLifetimesAndWorldResets() {
        var reference=new ArrayList<Reservation>();var current=new EmissionReservations(128);var random=new Random(7349);
        for(int tick=0;tick<20_000;tick++) {
            if(tick%997==0) {reference.clear();current.clear();}
            // Include repeated ticks and a backwards clock; expiry must not assume a FIFO order.
            long now=tick/2-(tick%137==0 ? 50 : 0);
            reference.removeIf(r->r.expires<=now);
            int live=reference.stream().mapToInt(Reservation::count).sum();
            assertEquals(live,current.expire(now));assertEquals(reference.isEmpty(),current.isEmpty());
            int budget=32;
            for(int i=0;i<8;i++) {
                int cost=1+random.nextInt(32),allowance=Math.max(0,Math.min(budget,128-live))/cost;
                if(allowance==0)continue;
                int emitted=1+random.nextInt(cost*allowance),life=random.nextInt(1200)+1;
                long expiry=now+life+1;
                reference.add(new Reservation(expiry,emitted));current.add(expiry,emitted);live+=emitted;budget-=emitted;
            }
            assertEquals(live,current.expire(now));
        }
        assertEquals(0,current.expire(Long.MAX_VALUE));assertTrue(current.isEmpty());
        for(int i=0;i<128;i++)current.add(2,1);
        assertEquals(128,current.expire(1));assertEquals(0,current.expire(2));
    }
}
