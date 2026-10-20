package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrbAnimationTest {
    @Test void accelerationBuildsSpeedAndImpulseRetainsMomentum() {
        var body=new OrbPhysics.Body(OrbVector.ZERO);double previous=0;
        for(int i=0;i<12;i++) { body.advance(new OrbVector(.02,0,0),.01,1,2);assertTrue(body.velocity().x()>previous);previous=body.velocity().x(); }
        double position=body.position().x();body.advance(OrbVector.ZERO,0,1,2);
        assertTrue(body.position().x()>position);assertEquals(previous,body.velocity().x(),1e-12);
        body.impulse(new OrbVector(0,.3,0));assertEquals(.3,body.velocity().y(),1e-12);
    }
    @Test void dragSlowsFlightAndGravityCurvesItsPath() {
        var body=new OrbPhysics.Body(OrbVector.ZERO);body.impulse(new OrbVector(.3,.1,0));
        for(int i=0;i<60;i++)body.advance(new OrbVector(0,-.006,0),.025,1,2);
        assertTrue(body.velocity().x()<.1 && body.velocity().y()<0 && body.position().x()>5);
    }
    @Test void dampedSpringConvergesWithoutTeleportation() {
        var body=new OrbPhysics.Body(new OrbVector(4,0,0));
        body.advance(body.spring(OrbVector.ZERO,OrbVector.ZERO,.12,.5),0,.5,2);
        assertTrue(body.position().x()>3 && body.position().x()<4);
        for(int i=0;i<200;i++)body.advance(body.spring(OrbVector.ZERO,OrbVector.ZERO,.12,.5),0,.5,2);
        assertTrue(body.position().length()<.001);
    }
    @Test void invalidDefinitionsAndPhysicsAreRejected() {
        assertThrows(IllegalArgumentException.class,() -> OrbTimeline.builder().phase("gather",0,OrbTimeline.Ease.LINEAR));
        assertThrows(IllegalArgumentException.class,() -> OrbTimeline.builder().phase("gather",1,OrbTimeline.Ease.LINEAR).phase("gather",2,OrbTimeline.Ease.LINEAR));
        assertThrows(IllegalArgumentException.class,() -> OrbEffect.Layer.of(OrbEffect.Role.RING,36).radius(Double.NaN).build());
        assertThrows(IllegalArgumentException.class,() -> new OrbPhysics.Body(OrbVector.ZERO).advance(OrbVector.ZERO,-.1,1,1));
        assertThrows(IllegalArgumentException.class,() -> new OrbVector(Double.NaN,0,0));
    }
    @Test void alternatePresetTimingAndLayerBirthWorkWithoutRendererChanges() {
        var timeline=OrbTimeline.builder().phase("gather",10,OrbTimeline.Ease.IN_CUBIC)
            .phase("orbit",20,OrbTimeline.Ease.SMOOTH).phase("flight",20,OrbTimeline.Ease.IN_OUT_CUBIC)
            .phase("collapse",10,OrbTimeline.Ease.IN_CUBIC).phase("burst",30,OrbTimeline.Ease.OUT_CUBIC).build();
        var ring=OrbEffect.Layer.of(OrbEffect.Role.RING,12).color(0xAA99FF).radius(2).build();
        var wave=OrbEffect.Layer.of(OrbEffect.Role.SHOCKWAVE,16).at("burst").life(18).build();
        var effect=OrbEffect.builder(timeline).layer(ring).layer(wave).build();
        assertEquals(90,effect.timeline().duration());assertEquals(12,effect.initialParticles(1));
        var motion=new OrbMotion(effect,wave,0,12,123,1);assertEquals(60,motion.simulated());
        motion.advanceTo(70);assertTrue(motion.position().length()>1);assertFalse(motion.alive(78));
    }
}
