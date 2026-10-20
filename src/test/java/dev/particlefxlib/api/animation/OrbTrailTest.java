package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrbTrailTest {
    @Test void straightFlightHasConstantSpeedAndTheTrailAttachesToItsHead() {
        var trail=new OrbTrail();
        for(int tick=1;tick<=20;tick++)trail.update(tick,new OrbVector(tick-1,2,3),new OrbVector(tick,2,3));
        for(int frame=0;frame<=20;frame++) {
            float partial=frame/20f;
            assertEquals(19+partial,trail.sample(partial,0).x(),1e-6);
            assertEquals(16+partial,trail.sample(partial,3).x(),1e-6);
        }
        assertEquals(OrbTrail.CAPACITY,trail.size());
    }

    @Test void curvedFlightPreservesPositionAndVelocityAcrossTickBoundaries() {
        var trail=new OrbTrail();
        for(int i=1;i<=5;i++)trail.update(i,point(i-1),point(i));
        double step=1e-4;
        var end=trail.sample(1,0);
        var velocityBefore=end.subtract(trail.sample((float)(1-step),0)).scale(1/step);
        trail.update(6,point(5),point(6));
        assertEquals(end,trail.sample(0,0));
        var velocityAfter=trail.sample((float)step,0).subtract(trail.sample(0,0)).scale(1/step);
        assertTrue(velocityBefore.subtract(velocityAfter).length()<.01);
        assertTrue(Math.abs(trail.sample(.5f,0).y()-(point(5).y()+point(6).y())*.5)>.001,
            "Curved motion must interpolate the route instead of using straight tick segments");
    }

    @Test void stopsAndReversalsNeverOvershootTheirSegment() {
        var trail=new OrbTrail();
        double[] route={0,1,2,2,1,0,0};
        for(int tick=1;tick<route.length;tick++) {
            trail.update(tick,new OrbVector(route[tick-1],0,0),new OrbVector(route[tick],0,0));
            for(int f=0;f<=100;f++) {
                double x=trail.sample(f/100f,0).x();
                assertTrue(x>=Math.min(route[tick-1],route[tick])-1e-9);
                assertTrue(x<=Math.max(route[tick-1],route[tick])+1e-9);
            }
        }
    }

    @Test void teleportsAndSkippedTicksResetTheWakeAndDuplicateFramesDoNotGrowIt() {
        var trail=new OrbTrail();
        trail.update(1,OrbVector.ZERO,new OrbVector(1,0,0));
        trail.update(1,OrbVector.ZERO,new OrbVector(1,0,0));
        assertEquals(2,trail.size());
        trail.update(2,new OrbVector(1,0,0),new OrbVector(40,0,0));
        assertEquals(new OrbVector(40,0,0),trail.sample(.5f,5));
        trail.update(10,new OrbVector(41,0,0),new OrbVector(42,0,0));
        assertEquals(2,trail.size());
        assertEquals(41.5,trail.sample(.5f,0).x(),1e-9);
    }
    private static OrbVector point(double t) { return new OrbVector(t,.1*t*t,0); }
}
