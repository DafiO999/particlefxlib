package dev.particlefxlib.consumer;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.MoteParticles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.examples.AuroraHelix;
import dev.particlefxlib.examples.ShowcaseEffects;
import dev.particlefxlib.examples.StellarBloom;
import net.minecraft.world.phys.Vec3;

/** Compile-only external client consumer: the main library JAR is its only library artifact. */
public final class JarOnlyConsumer {
    public static OrbEffect definition() { return ShowcaseEffects.CELESTIAL_ENGINE.withColor(0x85FFE6); }

    public static AuroraHelix playOnClient(Vec3 center) {
        Particles.orb(OrbStyle.GLOW).color(0x85FFE6).size(.12f).life(20).spawn(center);
        MoteParticles.transfer(() -> center,() -> center.add(0,1,0),0x85FFE6,Vec3.ZERO,OrbStyle.SPARK);
        MoteParticles.glint(center,1,0xFFD584,OrbStyle.RING);
        new MoteParticles.Recovery(new net.minecraft.world.phys.AABB(center,center.add(1,1,1)),0x85FFE6,40,OrbStyle.GLOW).emit();
        OrbAnimationEngine.play(definition(),center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM,center);
        StellarBloom.emit(center);
        return AuroraHelix.spawn(center);
    }
    private JarOnlyConsumer() {}
}
