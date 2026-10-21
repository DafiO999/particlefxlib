package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrbTrailCompatibilityTest {
    @Test void ringHistoryExactlyMatchesOriginalAcrossWrapsGapsTeleportsAndStyleLengths() {
        for(int capacity:new int[]{3,8,15,35,64}) {
            var reference=new ReferenceOrbTrail(capacity);var trail=new OrbTrail(capacity);
            var vectors=new OrbTrail(capacity);
            var previous=OrbVector.ZERO;
            for(int i=0,tick=0;i<300;i++) {
                tick+=i%47==0 ? 3 : 1;
                double jump=i%61==0 ? 40 : 0;
                var point=new OrbVector(Math.sin(i*.14)*2+jump,Math.cos(i*.08),i%23<5 ? 0 : i*.03);
                reference.update(tick,previous,point);vectors.update(tick,previous,point);
                trail.update(tick,previous.x(),previous.y(),previous.z(),point.x(),point.y(),point.z());
                // Duplicate render calls must not advance either form of the history.
                trail.update(tick,0,0,0,0,0,0);
                assertEquals(reference.size(),trail.size());assertEquals(reference.hasMotion(),trail.hasMotion());
                for(float partial:new float[]{-.2f,0,.03f,.5f,1,1.2f})for(double behind:new double[]{0,.5,3,16,40}) {
                    assertEquals(reference.sample(partial,behind),trail.sample(partial,behind));
                    assertEquals(reference.sample(partial,behind),vectors.sample(partial,behind));
                }
                previous=point;
            }
        }
    }

    @Test void teleportThresholdAndStationaryHistoryArePreserved() {
        for(double distance:new double[]{0,Math.nextDown(8),8,Math.nextUp(8)}) {
            var reference=new ReferenceOrbTrail();var trail=new OrbTrail();
            var end=new OrbVector(distance,0,0);
            for(int tick=0;tick<20;tick++) {
                var a=tick==0 ? OrbVector.ZERO : end;
                reference.update(tick,a,end);trail.update(tick,a,end);
                assertEquals(reference.size(),trail.size());assertEquals(reference.hasMotion(),trail.hasMotion());
                assertEquals(reference.sample(.5f,5),trail.sample(.5f,5));
            }
        }
        assertThrows(IllegalArgumentException.class,()->new OrbTrail().update(0,0,0,0,Double.NaN,0,0));
    }
}
