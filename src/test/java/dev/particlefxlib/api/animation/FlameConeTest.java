package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameConeTest {
    @Test void streamsShareOneRootAndFillAllSidesOfAThreeDimensionalCone() {
        double left=0,right=0,below=0,above=0;
        for(int lane=0;lane<FlameCone.DIRECTIONS;lane++)for(double seed:new double[]{0,1,2,3,4,5,6}) {
            assertEquals(OrbVector.ZERO,FlameCone.point(lane,0,17,9,seed));
            var point=FlameCone.point(lane,.9,17,9,seed);
            left=Math.min(left,point.x());right=Math.max(right,point.x());
            below=Math.min(below,point.y());above=Math.max(above,point.y());
        }
        assertTrue(left<-1 && right>1 && below<-1 && above>1,"Fill a volume, not a flat fan");
    }
    @Test void turbulentRoutesStayInsideTheConeAndScaleWithShortCasts() {
        for(double length:new double[]{.5,2,9})for(int lane=0;lane<7;lane++)for(int i=0;i<=100;i++) {
            var point=FlameCone.point(lane,i/100.,42,length,lane*.83);
            assertTrue(point.z()>=0 && point.z()<=length);
            assertTrue(Math.hypot(point.x(),point.y())<=point.z()*.26+1e-9);
        }
    }
    @Test void orbsAccelerateQuicklyAndFadeAtBothEnds() {
        assertEquals(0,FlameCone.opacity(0));assertEquals(0,FlameCone.opacity(1));
        assertEquals(1,FlameCone.opacity(.5));
        for(double seed:new double[]{0,1,2,3,4,5,6}) {
            assertTrue(FlameCone.speed(seed,0)>=.70);
            assertTrue(FlameCone.speed(seed,1)>FlameCone.speed(seed,0));
            assertTrue(FlameCone.speed(seed,1)<=1.30);
        }
    }
    @Test void SeededChaosIsContinuousAndKeepsIndividualOrbRoutesDistinct() {
        for(int lane=0;lane<7;lane++) {
            var a=FlameCone.point(lane,.6,40,9,1);
            var b=FlameCone.point(lane,.6,40.01,9,1);
            assertTrue(a.subtract(b).length()<.003);
            assertTrue(a.subtract(b).length()>1e-8);
            assertTrue(a.subtract(FlameCone.point(lane,.6,40,9,2)).length()>.1);
        }
    }
}
