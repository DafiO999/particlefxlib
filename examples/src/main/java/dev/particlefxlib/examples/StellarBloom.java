package dev.particlefxlib.examples;

import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import java.util.function.Consumer;

/** A colorful native emitter. Invoke once at the STELLAR_BLOOM timeline's burst start (tick 65). */
public final class StellarBloom {
    public static int emit(Vec3 center) {
        return emit(center, particle -> {});
    }

    /** Lets the preview command cancel its emitted particles without touching other effects. */
    static int emit(Vec3 center, Consumer<SoftOrbParticle> owner) {
        // General animation SPARK layers intentionally turn pearl-white on release.
        // Builder particles retain their supplied tints for this multicolor composition.
        int emitted=burst(Particles.orb(OrbStyle.SPARK).trail(TrailStyle.RIBBON).color(0xFFBC62)
            .size(.14f).life(60).friction(.985f),center,48,.25,owner);
        emitted+=burst(Particles.orb(OrbStyle.SPARK).trail(TrailStyle.RIBBON).color(0x69FFE0)
            .size(.12f).life(60).friction(.975f),center,40,.20,owner);
        emitted+=burst(Particles.orb(OrbStyle.GLOW).trail(TrailStyle.RIBBON).color(0xD692FF)
            .size(.17f).life(65).friction(.98f),center,32,.16,owner);
        for(int i=0;i<24;i++) {
            double angle=i*Math.TAU/24;var radial=new Vec3(Math.cos(angle),0,Math.sin(angle));
            var particle=Particles.orb(OrbStyle.GLOW).color(0xFF98C2).size(.15f).life(40).friction(.99f)
                .velocity(radial.scale(.15)).spawn(center.add(radial.scale(.15)));
            if(particle!=null){owner.accept(particle);emitted++;}
        }
        return emitted;
    }

    private static int burst(Particles.Builder builder,Vec3 center,int count,double speed,Consumer<SoftOrbParticle> owner) {
        int stride=Minecraft.getInstance().options.particles().get()==ParticleStatus.DECREASED ? 2 : 1;
        int emitted=0;
        for(int i=0;i<count;i+=stride) {
            double y=1-2*(i+.5)/count, radius=Math.sqrt(1-y*y), angle=i*2.399963229728653;
            var particle=builder.velocity(new Vec3(Math.cos(angle)*radius*speed,y*speed,Math.sin(angle)*radius*speed)).spawn(center);
            if(particle!=null){owner.accept(particle);emitted++;}
        }
        return emitted;
    }
    private StellarBloom() {}
}
