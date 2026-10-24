package dev.particlefxlib.api.animation;

import dev.particlefxlib.internal.client.EmissionClock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmissionClockTest {
    @Test void fractionalRatesAreStableOverTimeAndReducedScalesTheRate() {
        var full=new EmissionClock();var reduced=new EmissionClock();int a=0,b=0;
        for(int i=0;i<2000;i++) {a+=full.tick(3,1,32);b+=reduced.tick(3,.5,32);}
        assertEquals(300,a);assertEquals(150,b);
    }
    @Test void CullingPausingAndBudgetsNeverAccumulateCatchUpBursts() {
        var clock=new EmissionClock();for(int i=0;i<1000;i++)assertEquals(0,clock.tick(640,1,0));
        assertEquals(1,clock.tick(20,1,32));
        for(int i=0;i<1000;i++)assertEquals(0,clock.tick(640,0,32));
        assertEquals(1,clock.tick(20,1,32));
        clock.tick(10,1,32);clock.reset();assertEquals(0,clock.tick(10,1,32));
        assertEquals(4,clock.tick(640,1,4));
    }
    @Test void DistanceFalloffHasFullNearRateAndAlwaysRetainsCulling() {
        assertEquals(1,EmissionClock.distanceScale(16*16,32,true));
        assertEquals(.5,EmissionClock.distanceScale(24*24,32,true));
        assertEquals(0,EmissionClock.distanceScale(32*32,32,true));
        assertEquals(0,EmissionClock.distanceScale(100*100,32,false));
        assertEquals(1,EmissionClock.distanceScale(24*24,32,false));
    }
}
