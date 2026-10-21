package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MistCloudTest {
    @Test void allocationFreeIntermediateMathExactlyPreservesCloudLayoutAndDrift() {
        for(int count:new int[]{1,12,32})for(double radius:new double[]{0,.65,4})
            for(double phase:new double[]{0,.17,-2.3,Double.MAX_VALUE}) {
                var cloud=new MistCloud(count,radius);
                for(int i=0;i<count;i++) {
                    double normalized=phase-Math.floor(phase);
                    double y=1-2*(i+.5)/count,angle=i*2.399963229728653+normalized*Math.TAU;
                    double horizontal=Math.sqrt(1-y*y),fraction=(i+1)*.7548776662466927+normalized;
                    double distance=radius*Math.cbrt(fraction-Math.floor(fraction));
                    var original=new OrbVector(Math.cos(angle)*horizontal,y,Math.sin(angle)*horizontal).scale(distance);
                    assertEquals(original,cloud.offset(i,phase));
                    for(var motion:new MistCloud.Motion[]{MistCloud.Motion.DEFAULT,
                            new MistCloud.Motion(new OrbVector(0,.2,4),0,-.02),
                            new MistCloud.Motion(new OrbVector(4,2,.5),.25,.25)})
                        assertEquals(motion.offset(original).scale(motion.spread()).add(new OrbVector(0,motion.rise(),0)),motion.velocity(original));
                }
            }
    }

    @Test void motionDefaultsPreserveLegacyDriftAndEllipsoidsCanFlattenOrStretch() {
        var cloud=new MistCloud(12,1);
        var flat=MistCloud.Motion.DEFAULT.withStretch(2,0,.5).withRise(-.02).withSpread(.1);
        for(int i=0;i<12;i++) {
            var p=cloud.offset(i,.3);
            assertEquals(p,MistCloud.Motion.DEFAULT.offset(p));
            assertEquals(p.scale(.035).add(new OrbVector(0,.012,0)),MistCloud.Motion.DEFAULT.velocity(p));
            assertEquals(p.x()*2,flat.offset(p).x());assertEquals(0,flat.offset(p).y(),0);
            assertEquals(p.z()*.5,flat.offset(p).z());
            assertEquals(-.02,flat.velocity(p).y());
        }
        assertEquals(OrbVector.ZERO,MistCloud.Motion.DEFAULT.withSpread(0).withRise(0).velocity(cloud.offset(0,.3)));
    }

    @Test void invalidCloudMotionCannotCreateUnboundedVolumesOrSpeeds() {
        for(double value:new double[]{-.01,4.01,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->MistCloud.Motion.DEFAULT.withStretch(1,value,1));
        for(double value:new double[]{-.01,.251,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->MistCloud.Motion.DEFAULT.withSpread(value));
        for(double value:new double[]{-.251,.251,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->MistCloud.Motion.DEFAULT.withRise(value));
    }

    @Test void samplesFillAVolumeAndRemainInsideTheAuthoredRadius() {
        var cloud = new MistCloud(32, 2);
        for (double phase : new double[]{0, .17, .83, -2.3, Double.MAX_VALUE}) {
            double left = 0, right = 0, bottom = 0, top = 0, back = 0, front = 0;
            for (int i = 0; i < cloud.count(); i++) {
                var point = cloud.offset(i, phase);
                assertTrue(point.length() <= 2 + 1e-9);
                left = Math.min(left, point.x()); right = Math.max(right, point.x());
                bottom = Math.min(bottom, point.y()); top = Math.max(top, point.y());
                back = Math.min(back, point.z()); front = Math.max(front, point.z());
            }
            assertTrue(left < -.7 && right > .7 && bottom < -.7 && top > .7 && back < -.7 && front > .7);
        }
        assertEquals(OrbVector.ZERO, new MistCloud(1, 0).offset(0, 0));
        assertEquals(cloud.offset(5, .3), cloud.offset(5, .3));
        assertTrue(cloud.offset(5, .3).subtract(cloud.offset(5, .8)).length() > .1);
    }

    @Test void growthAndDissolveAreContinuousBoundedAndEndAtZeroOpacity() {
        assertEquals(0, MistCloud.opacity(0));
        assertEquals(0, MistCloud.opacity(1));
        assertTrue(MistCloud.opacity(.15) > .95);
        assertTrue(MistCloud.opacity(.5) > MistCloud.opacity(.8));
        float previous = MistCloud.scale(0);
        for (int i = 0; i <= 1000; i++) {
            double progress = i / 1000.;
            float size = MistCloud.scale(progress), opacity = MistCloud.opacity(progress);
            assertTrue(size >= .65f && size <= 1.75f && size >= previous);
            assertTrue(opacity >= 0 && opacity <= 1);
            assertTrue(Math.abs(opacity - MistCloud.opacity(progress - .001)) < .02);
            previous = size;
        }
        assertEquals(.65f, MistCloud.scale(-1));
        assertEquals(1.75f, MistCloud.scale(2));
    }

    @Test void malformedAndUnboundedCloudsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MistCloud(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new MistCloud(33, 1));
        for (double radius : new double[]{-.01, 4.01, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new MistCloud(12, radius));
        }
        assertThrows(IllegalArgumentException.class, () -> MistCloud.DEFAULT.offset(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> MistCloud.DEFAULT.offset(12, 0));
        assertThrows(IllegalArgumentException.class, () -> MistCloud.DEFAULT.offset(0, Double.NaN));
    }
}
