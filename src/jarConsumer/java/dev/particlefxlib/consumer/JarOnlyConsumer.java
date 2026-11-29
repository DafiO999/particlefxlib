package dev.particlefxlib.consumer;

import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.MoteParticles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.Pixelization;
import dev.particlefxlib.api.style.LifetimeCurves;
import dev.particlefxlib.api.style.FloatCurve;
import dev.particlefxlib.api.style.ColorGradient;
import dev.particlefxlib.api.client.ParticleEmitter;
import dev.particlefxlib.api.network.NetworkEffects;
import dev.particlefxlib.api.style.TrailStyle;
import dev.particlefxlib.examples.AuroraHelix;
import dev.particlefxlib.examples.ShowcaseEffects;
import dev.particlefxlib.examples.StellarBloom;
import dev.particlefxlib.examples.SharpnessBloom;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcasePlayer;
import dev.particlefxlib.examples.ShowcaseAppearance;
import dev.particlefxlib.examples.SimpleParticleCatalog;
import dev.particlefxlib.examples.SpriteAttacks;
import net.minecraft.world.phys.Vec3;

/** Compile-only external client consumer: the main library JAR is its only library artifact. */
public final class JarOnlyConsumer {
    public static SpriteAttacks attackVisual(Vec3 origin, Vec3 impact) {
        var preview = SpriteAttacks.play(SpriteAttacks.Attack.FROST_VOLLEY, origin, impact);
        preview.close();
        return SpriteAttacks.tour(origin, impact);
    }

    public static net.minecraft.client.particle.Particle pixelSprite(Vec3 center) {
        return Particles.pixel(PixelParticle.RUNE_SHARD).size(.14f).life(30)
            .velocity(new Vec3(.02,.04,0)).color(0xEADFFF).spawn(center);
    }

    public static net.minecraft.core.particles.SimpleParticleType pixelSpriteType() {
        return PixelParticle.FROST_FLAKE.type();
    }

    public static dev.particlefxlib.api.client.MagicLines experimentalLines(Vec3 center) {
        Particles.magicLines().referenceVortex().spawn(center).close();
        Particles.magicLines().pattern(dev.particlefxlib.api.animation.MagicLinePattern.REFERENCE_VORTEX).spawn(center).close();
        Particles.magicLines().flowerFlow().spawn(center).close();
        Particles.magicLines().spinningRings().spawn(center).close();
        var bloom=Particles.magicLines().bloomCurrent().spawn(center);bloom.pattern();bloom.close();
        Particles.magicLines().pattern(dev.particlefxlib.api.animation.MagicLinePattern.BLOOM_CURRENT).spawn(center).close();
        var style=dev.particlefxlib.api.style.MagicLineStyle.DEFAULT.withColor(0x51EEFF).withAmplitude(1.5f)
            .withWidth(.06f).withLength(8).withStrands(7).withSpeed(1).withLife(160).withSeed(42).withBlur(1).withPixelization(0);
        var effect=Particles.magicLines().style(style).direction(new Vec3(1,0,0)).spawn(center);
        effect.style();effect.isPlaying();effect.close();
        return dev.particlefxlib.api.client.MagicLines.builder().color(0x51EEFF).length(8).amplitude(1.5f)
            .width(.06f).strands(7).speed(1).life(160).seed(42).blur(1).sharpness(1).pixelization(0).spawn(center);
    }
    public static ParticleEmitter emitterForAuthors(net.minecraft.world.entity.Entity target) {
        var curves=LifetimeCurves.DEFAULT.withSize(FloatCurve.smooth(.5f,1.5f))
            .withOpacity(FloatCurve.linear(1,0)).withColor(ColorGradient.between(0x75E9E3,0xF595C9));
        var emitter=Particles.mist().curves(curves).colorOverLife(0x75E9E3,0xF595C9).sizeOverLife(.5f,1.5f)
            .opacityOverLife(1,0).velocity(0,.03,0).emitter().follow(target).offset(0,1,0)
            .particlesPerSecond(6).duration(200).spread(.2).range(32).distanceScaling(true).start();
        emitter.pause();emitter.resume();
        Particles.cloud().curves(curves).emitter().at(target.position()).emissionsPerSecond(1).duration(100).start().stop();
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM.withCurves(curves),target.position());
        return emitter;
    }
    public static NetworkEffects.SentEffect networkForAuthors(net.minecraft.server.level.ServerPlayer caster) {
        var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("consumer","registered_aura");
        NetworkEffects.register(id,ShowcaseEffects.CELESTIAL_ENGINE);
        return NetworkEffects.effect(id).at(caster.position()).owner(caster).sendToTracking(caster);
    }
    public static void flatCurrent(com.mojang.blaze3d.vertex.VertexConsumer vertices,Vec3 eye,java.util.List<Vec3> path) {
        dev.particlefxlib.api.client.SoftSpellPaths.surface(vertices,eye,path,2,0x85EFFF,.4f);
        dev.particlefxlib.api.client.SoftSpellPaths.surface(vertices,eye,path,.2f,0xEEFFFF,.8f,1.2f);
    }
    public static void paintedSurface(com.mojang.blaze3d.vertex.VertexConsumer vertices,Vec3 eye,Vec3 center) {
        dev.particlefxlib.api.client.SoftOrbVolumes.paintedHemisphere(vertices,eye,center,2,
            normal->normal.y>.5 ? 0x75E9E3 : 0xF595C9,.6f,OrbStyle.GLOW,false);
    }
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
        Particles.orb(OrbStyle.MOTE).spawn(center);
        Particles.cloud().pixelization(1).spawn(center);
        Particles.orb(OrbStyle.GLOW.withPixelization(1)).trail(TrailStyle.RIBBON.withPixelization(2)).spawn(center);
        OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM.withPixelization(1),center);
        ParticleAppearance.setPixelization(0);
    }
    public static OrbEffect definition() { return ShowcaseEffects.CELESTIAL_ENGINE.withColor(0x85FFE6); }
    public static SharpnessBloom sharpnessExample(Vec3 center) { return SharpnessBloom.spawn(center); }
    public static ShowcasePlayer equalShowcases(Vec3 center) {return ShowcasePlayer.compare(ShowcaseCatalog.Variant.NEBULA,center);}
    public static ShowcasePlayer simpleGrid(Vec3 center) {return ShowcasePlayer.playSimple(SimpleParticleCatalog.Variant.FLOWING,center);}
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
    static void attributed(java.util.UUID caster,Vec3 center){
        dev.particlefxlib.api.style.ParticleAppearance.setOwner(caster,new dev.particlefxlib.api.style.ParticleAppearance.Profile(1.5f,1));
        try(var owner=dev.particlefxlib.api.style.ParticleAppearance.forOwner(caster)){
            var particle=Particles.orb(OrbStyle.GLOW).spawn(center);if(particle!=null)particle.owner(caster);
            OrbAnimationEngine.play(definition(),center);
        }
    }
}
