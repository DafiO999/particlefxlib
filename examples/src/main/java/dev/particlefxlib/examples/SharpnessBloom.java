package dev.particlefxlib.examples;

import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** A seven-second bloom: hazy mist, crisp sparks, and beads sweeping from soft to sharp and back. */
public final class SharpnessBloom implements AutoCloseable {
    public static final int DURATION = 140;
    private static final int[] COUNTS = {24, 24, 8, 8, 1};
    private static final OrbStyle[] FIXED = {
        OrbStyle.GLOW, OrbStyle.SPARK.withSharpness(3.25f).withTrail(TrailStyle.RIBBON),
        OrbStyle.MIST.withSharpness(.55f).withOpacity(.22f),
        OrbStyle.RING.withSharpness(2.5f), OrbStyle.GLOW.withSharpness(.65f)
    };
    private static final OrbStyle[] SWEEP = new OrbStyle[DURATION + 1];
    static {
        var wake = new TrailStyle(12, .45f, .3f, 1.5f);
        for (int age = 0; age <= DURATION; age++) {
            double pulse = Math.sin(Math.PI * age / DURATION);
            SWEEP[age] = OrbStyle.GLOW.withTrail(wake).withSharpness((float) (.5 + 3 * pulse * pulse));
        }
    }

    private final List<SoftOrbParticle> particles = new ArrayList<>();

    /** Client thread only. Does not change engine settings; keep the handle for early cancellation. */
    public static SharpnessBloom spawn(Vec3 center) {
        java.util.Objects.requireNonNull(center, "center");
        if (!Double.isFinite(center.x + center.y + center.z)) throw new IllegalArgumentException("Center must be finite");
        var bloom = new SharpnessBloom();
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || SoftOrbParticle.sprites() == null
                || mc.options.particles().get() == ParticleStatus.MINIMAL
                || mc.player.position().distanceToSqr(center) > 32 * 32) return bloom;
        int stride = mc.options.particles().get() == ParticleStatus.DECREASED ? 2 : 1;
        for (int kind = 0; kind < COUNTS.length; kind++) for (int i = 0; i < COUNTS[kind]; i += stride) {
            var orb = new BloomOrb(mc.level, center, kind, i);
            bloom.particles.add(orb);
            mc.particleEngine.add(orb);
        }
        return bloom;
    }

    public int liveParticles() { return (int) particles.stream().filter(SoftOrbParticle::isAlive).count(); }
    @Override public void close() { particles.forEach(SoftOrbParticle::remove); particles.clear(); }

    private static final class BloomOrb extends SoftOrbParticle {
        private final Vec3 center;
        private final int kind, index;
        private final float baseSize;

        BloomOrb(ClientLevel level, Vec3 center, int kind, int index) {
            super(level, center.x, center.y, center.z, 0, 0, 0, sprites());
            this.center = center; this.kind = kind; this.index = index;
            lifetime = DURATION;
            baseSize = switch (kind) { case 0 -> .15f; case 1 -> .14f; case 2 -> .55f; case 3 -> .22f; default -> .48f; };
            quadSize = baseSize;
            style(kind == 0 ? SWEEP[0] : FIXED[kind]);
            int rgb = switch (kind) {
                case 0 -> blend(0x54EAD8, 0x9DCFFF, index / 23f);
                case 1 -> blend(0xFFD48B, 0xFF9EB6, index / 23f);
                case 2 -> 0xA795E7; case 3 -> 0xF3A6DC; default -> 0xD7FFF2;
            };
            setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        }

        @Override public void tick() {
            super.tick();
            if (!isAlive()) return;
            double spin = age * Math.TAU / 120;
            double theta = index * Math.TAU / COUNTS[kind] + (kind == 1 ? -spin : spin);
            double grow = smooth(age / 28.);
            double radius = switch (kind) {
                case 0 -> 2.05 + .38 * Math.sin(theta * 3 - spin * 2);
                case 1 -> 2.65 + .23 * Math.sin(theta * 3 + spin * 2);
                case 2 -> .72; case 3 -> 3.2; default -> 0;
            };
            radius *= grow;
            double z = Math.sin(theta + spin * .5) * radius * (kind == 1 ? .5 : .26);
            setPos(center.x + Math.cos(theta) * radius, center.y + Math.sin(theta) * radius * .78, center.z + z);
            quadSize = baseSize * (float) (.92 + .08 * Math.sin(spin * 2 + index));
            alpha = (float) (smooth(age / 16.) * smooth((DURATION - age) / 30.));
            if (kind == 0) style(SWEEP[age]); // Shared precomputed styles; no per-tick style allocations.
        }
    }

    private static double smooth(double value) { double t = Math.clamp(value, 0, 1); return t * t * (3 - 2 * t); }
    private static int blend(int from, int to, float t) {
        int rgb = 0;
        for (int shift : new int[]{16, 8, 0}) rgb |= Math.round((from >> shift & 255) * (1 - t) + (to >> shift & 255) * t) << shift;
        return rgb;
    }
    private SharpnessBloom() {}
}
