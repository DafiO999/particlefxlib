package dev.particlefxlib.examples;

import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import net.minecraft.world.phys.Vec3;

/** A colorful native emitter. Invoke once at the STELLAR_BLOOM timeline's burst start (tick 65). */
public final class StellarBloom {
    public static int emit(Vec3 center) {
        // General animation SPARK layers intentionally turn pearl-white on release.
        // Builder particles retain their supplied tints for this multicolor composition.
        int emitted=Particles.orb(OrbStyle.SPARK).trail(TrailStyle.RIBBON).color(0xFFBC62)
            .size(.14f).life(60).friction(.985f).burst(center,48,.25);
        emitted+=Particles.orb(OrbStyle.SPARK).trail(TrailStyle.RIBBON).color(0x69FFE0)
            .size(.12f).life(60).friction(.975f).burst(center,40,.20);
        emitted+=Particles.orb(OrbStyle.GLOW).trail(TrailStyle.RIBBON).color(0xD692FF)
            .size(.17f).life(65).friction(.98f).burst(center,32,.16);
        for(int i=0;i<24;i++) {
            double angle=i*Math.TAU/24;var radial=new Vec3(Math.cos(angle),0,Math.sin(angle));
            if(Particles.orb(OrbStyle.GLOW).color(0xFF98C2).size(.15f).life(40).friction(.99f)
                .velocity(radial.scale(.15)).spawn(center.add(radial.scale(.15)))!=null)emitted++;
        }
        return emitted;
    }
    private StellarBloom() {}
}
