package dev.particlefxlib.api.client;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.phys.Vec3;

/** Small client-thread API for single particles and bursts. Builders can be reused. */
public final class Particles {
    public static Builder orb() { return orb(OrbStyle.DEFAULT); }
    public static Builder orb(OrbStyle style) { return new Builder(style); }

    public static final class Builder {
        private OrbStyle style;
        private Vec3 velocity = Vec3.ZERO;
        private int color = 0xFFF0DE, life = 20;
        private float size = .09f, gravity, friction = .96f;
        private boolean collision;

        private Builder(OrbStyle style) { this.style = Objects.requireNonNull(style); }
        public Builder color(int rgb) { color = rgb; return this; }
        public Builder size(float halfSize) {
            if (!Float.isFinite(halfSize) || halfSize <= 0) throw new IllegalArgumentException("Size must be positive");
            size = halfSize; return this;
        }
        public Builder life(int ticks) {
            if (ticks < 1 || ticks > 1200) throw new IllegalArgumentException("Lifetime must be 1 to 1200 ticks");
            life = ticks; return this;
        }
        public Builder velocity(Vec3 velocity) { this.velocity = finite(velocity); return this; }
        public Builder gravity(float gravity) {
            if (!Float.isFinite(gravity)) throw new IllegalArgumentException("Gravity must be finite");
            this.gravity = gravity; return this;
        }
        public Builder friction(float friction) {
            if (!Float.isFinite(friction) || friction < 0 || friction > 1) throw new IllegalArgumentException("Friction must be 0 to 1");
            this.friction = friction; return this;
        }
        public Builder colliding() { collision = true; return this; }
        public Builder trail(TrailStyle trail) { style = style.withTrail(trail); return this; }
        public Builder opacity(float opacity) { style = style.withOpacity(opacity); return this; }

        /** Null means no world, Minimal particles, distance culling or unavailable providers. */
        public SoftOrbParticle spawn(Vec3 position) { return spawn(position, velocity); }

        private SoftOrbParticle spawn(Vec3 position, Vec3 velocity) {
            finite(position);
            var mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.options.particles().get() == ParticleStatus.MINIMAL
                    || mc.player.position().distanceToSqr(position) > 32 * 32) return null;
            var orb = SoftOrbParticle.spawn(position, velocity, size, life, color);
            if (orb != null) orb.style(style).physics(gravity, friction, collision);
            return orb;
        }

        /** Evenly distributed directions; returns the number submitted to the native engine. */
        public int burst(Vec3 position, int count, double speed) {
            finite(position);
            if (count < 1 || count > 128 || !Double.isFinite(speed) || speed < 0) {
                throw new IllegalArgumentException("Burst needs 1 to 128 particles and a nonnegative speed");
            }
            var mc = Minecraft.getInstance();
            int stride = mc.options.particles().get() == ParticleStatus.DECREASED ? 2 : 1;
            int emitted = 0;
            for (int i = 0; i < count; i += stride) {
                double y = 1 - 2 * (i + .5) / count;
                double radius = Math.sqrt(1 - y * y), angle = i * 2.399963229728653;
                var direction = new OrbVector(Math.cos(angle) * radius, y, Math.sin(angle) * radius).scale(speed);
                if (spawn(position, velocity.add(direction.x(), direction.y(), direction.z())) != null) emitted++;
            }
            return emitted;
        }
    }

    private static Vec3 finite(Vec3 vector) {
        Objects.requireNonNull(vector, "position/velocity");
        if (!Double.isFinite(vector.x) || !Double.isFinite(vector.y) || !Double.isFinite(vector.z)) {
            throw new IllegalArgumentException("Position and velocity must be finite");
        }
        return vector;
    }

    private Particles() {}
}
