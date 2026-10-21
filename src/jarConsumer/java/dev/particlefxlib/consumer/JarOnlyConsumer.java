package dev.particlefxlib.consumer;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.MoteParticles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.Pixelization;
import dev.particlefxlib.api.style.TrailStyle;
import dev.particlefxlib.examples.AuroraHelix;
import dev.particlefxlib.examples.ShowcaseEffects;
import dev.particlefxlib.examples.StellarBloom;
import dev.particlefxlib.examples.SharpnessBloom;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcasePlayer;
import dev.particlefxlib.examples.ShowcaseAppearance;
import dev.particlefxlib.examples.SimpleParticleCatalog;
import net.minecraft.world.phys.Vec3;

/** Compile-only external client consumer: the main library JAR is its only library artifact. */
public final class JarOnlyConsumer {
    public static void appearanceForAuthors(Vec3 center) {
        Particles.cloud().color(0xBDA0E0).blur(1.5f).pixelization(Pixelization.MINECRAFT).spawn(center);
        Particles.orb().blur(.5f).pixelization(Pixelization.FINE).spawn(center);
        var style=OrbStyle.GLOW.withBlur(.5f).withPixelization(Pixelization.MINECRAFT)
            .withTrail(TrailStyle.RIBBON.withBlur(2).withPixelization(Pixelization.COARSE));
        Particles.orb(style).spawn(center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM.withBlur(2).withPixelization(Pixelization.MINECRAFT),center);
        var preview=ShowcaseAppearance.DEFAULT.withBlur(.75f).withPixelization(Pixelization.MINECRAFT);
        ShowcasePlayer.play(ShowcaseCatalog.Variant.NEBULA,preview,center).close();
        ParticleAppearance.setBlur(1);
    }
    public static void pixelized(Vec3 center) {
        Particles.cloud().pixelization(1).spawn(center);
        Particles.orb(OrbStyle.GLOW.withPixelization(1)).trail(TrailStyle.RIBBON.withPixelization(2)).spawn(center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM.withPixelization(1),center);
        ParticleAppearance.setPixelization(0);
    }
    public static OrbEffect definition() { return ShowcaseEffects.CELESTIAL_ENGINE.withColor(0x85FFE6); }
    public static SharpnessBloom sharpnessExample(Vec3 center) { return SharpnessBloom.spawn(center); }
    public static ShowcasePlayer equalShowcases(Vec3 center) {return ShowcasePlayer.compare(ShowcaseCatalog.Variant.NEBULA,center);}
    public static ShowcasePlayer simpleGrid(Vec3 center) {return ShowcasePlayer.compareSimple(SimpleParticleCatalog.Variant.FLOWING,center);}
    public static int configurableCloud(Vec3 center) {
        var cloud=Particles.cloud().color(0xBDA0E0).size(2.4).count(16).puffSize(.55f).life(80)
            .opacity(.4f).sharpness(.8f).stretch(1,.5,1).spread(.02).rise(.01)
            .growth(.7,1.8).fade(.1,.6).gravity(0).friction(.98f).velocity(.01,0,0).seed(42);
        Particles.mist().mistStyle(MistStyle.DEFAULT.withGrowth(1,1)).spawn(center);
        return cloud.spawn(center);
    }

    public static AuroraHelix playOnClient(Vec3 center) {
        ParticleAppearance.setSharpness(1);
        Particles.orb(OrbStyle.GLOW.withSharpness(2)).trail(TrailStyle.RIBBON.withSharpness(.75f)).spawn(center);
        Particles.mist().sharpness(.5f).cloud(center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM.withSharpness(2), center);
        Particles.orb(OrbStyle.GLOW).color(0x85FFE6).size(.12f).life(20).spawn(center);
        MoteParticles.transfer(() -> center,() -> center.add(0,1,0),0x85FFE6,Vec3.ZERO,OrbStyle.SPARK);
        MoteParticles.glint(center,1,0xFFD584,OrbStyle.RING);
        new MoteParticles.Recovery(new net.minecraft.world.phys.AABB(center,center.add(1,1,1)),0x85FFE6,40,OrbStyle.GLOW).emit();
        OrbAnimationEngine.play(definition(),center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM,center);
        StellarBloom.emit(center);
        Particles.mist().color(0x85CFC9).cloud(center);
        Particles.mist().color(0xC5A2DF).velocity(new Vec3(0, .04, 0)).spawn(center);
        Particles.mist().color(0xE9A1BD).burst(center, 16, .065);
        return AuroraHelix.spawn(center);
    }
    private JarOnlyConsumer() {}
}
