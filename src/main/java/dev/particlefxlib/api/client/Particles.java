package dev.particlefxlib.api.client;

import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.animation.MistCloud;
import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.api.style.TrailStyle;
import dev.particlefxlib.api.style.LifetimeCurves;
import dev.particlefxlib.api.style.FloatCurve;
import dev.particlefxlib.api.style.ColorGradient;
import dev.particlefxlib.internal.client.PixelSpriteParticle;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;

/** Small client-thread API for single particles and bursts. Builders can be reused. */
public final class Particles {
    public static Builder orb() { return orb(OrbStyle.DEFAULT); }
    public static Builder orb(OrbStyle style) { return new Builder(style); }
    /** Expanding, gently rising mist. Reuse the builder for clouds, splashes or a smoke emitter. */
    public static Builder mist() {
        return orb(OrbStyle.MIST).size(.6f).life(60).gravity(-.0125f).friction(.94f);
    }
    /** A reusable whole-cloud builder. Defaults match {@code mist().cloud(position)}. */
    public static CloudBuilder cloud() {return new CloudBuilder();}
    /** Experimental continuous anime ribbons. Client-thread spawn; defaults and bounds in {@link MagicLines}. */
    public static MagicLines.Builder magicLines() {return MagicLines.builder();}

    /** A reusable builder for a single animated pixel sprite, using the selected material's native motion. */
    public static PixelBuilder pixel(PixelParticle kind) { return new PixelBuilder(kind); }

    public static final class PixelBuilder {
        private final PixelParticle kind;
        private Vec3 velocity = Vec3.ZERO;
        private int color = 0xFFFFFF;
        private int life;
        private float size;

        private PixelBuilder(PixelParticle kind) {
            this.kind = Objects.requireNonNull(kind, "kind");
        }

        /** Quad half-width, 0 to 1.5 blocks. Zero restores the preset size (0.09–0.13 blocks). */
        public PixelBuilder size(float halfSize) {
            if (!Float.isFinite(halfSize) || halfSize < 0 || halfSize > 1.5f) {
                throw new IllegalArgumentException("Pixel particle half-size must be 0 to 1.5 blocks");
            }
            size = halfSize;
            return this;
        }

        /** Lifetime, 0 to 1200 ticks. Zero restores the preset lifetime (24–46 ticks). */
        public PixelBuilder life(int ticks) {
            if (ticks < 0 || ticks > 1200) {
                throw new IllegalArgumentException("Pixel particle lifetime must be 0 to 1200 ticks");
            }
            life = ticks;
            return this;
        }

        /** Initial velocity in blocks per tick, added to the preset's motion. Defaults to zero. */
        public PixelBuilder velocity(Vec3 velocity) {
            this.velocity = finite(velocity);
            return this;
        }

        /** Multiplicative RGB tint (0xRRGGBB). White preserves the sprite palette. */
        public PixelBuilder color(int rgb) {
            color = rgb;
            return this;
        }

        /**
         * Creates a particle on the client thread. Returns null outside 32 blocks, on Minimal,
         * or if the client world or provider is unavailable. Minecraft applies its native queue limit.
         */
        public Particle spawn(Vec3 position) {
            finite(position);
            var mc = Minecraft.getInstance();
            if (!canSpawn(mc, position)) return null;
            var particle = mc.particleEngine.createParticle(kind.type(), position.x, position.y, position.z,
                velocity.x, velocity.y, velocity.z);
            if (!(particle instanceof PixelSpriteParticle sprite)) return null;
            sprite.configure(size, life, color);
            return sprite;
        }
    }

    /** Cloud volume and individual puff settings are separate, so larger clouds need not mean denser clouds. */
    public static final class CloudBuilder {
        private final Builder puff=mist();
        private MistCloud layout=MistCloud.DEFAULT;
        private MistCloud.Motion motion=MistCloud.Motion.DEFAULT;
        private Long seed;
        private CloudBuilder() {}

        /** Starting diameter of the puff-center volume, in blocks (0 to 8); puff edges extend beyond it. */
        public CloudBuilder size(double diameter) {return radius(diameter/2);}
        /** Starting radius of the puff-center volume, in blocks (0 to 4). */
        public CloudBuilder radius(double radius) {layout=new MistCloud(layout.count(),radius);return this;}
        /** Puffs per emission, 1 to 32. More puffs make a denser cloud and cost more to render. */
        public CloudBuilder count(int count) {layout=new MistCloud(count,layout.radius());return this;}
        /** Individual puff half-width in blocks (positive, at most 1.5), before growth. */
        public CloudBuilder puffSize(float halfSize) {puff.size(halfSize);return this;}
        /** Ellipsoid factors (0 to 4); e.g. 1,.2,1 produces low ground fog. Also shapes outward drift. */
        public CloudBuilder stretch(double x,double y,double z) {motion=motion.withStretch(x,y,z);return this;}
        /** Initial outward drift in blocks/tick (0 to .25). Zero keeps the starting volume together. */
        public CloudBuilder spread(double speed) {motion=motion.withSpread(speed);return this;}
        /** Initial vertical drift in blocks/tick (-.25 to .25), added to velocity before drag/gravity. */
        public CloudBuilder rise(double speed) {motion=motion.withRise(speed);return this;}
        /** Puff tint as 0xRRGGBB. */
        public CloudBuilder color(int rgb) {puff.color(rgb);return this;}
        /** Per-puff opacity, 0 to 1. Overlapping puffs can make the cloud more opaque. */
        public CloudBuilder opacity(float opacity) {puff.opacity(opacity);return this;}
        /** Stores a legacy value from 0.25 to 4. Artwork uses its fixed edge profile. */
        public CloudBuilder sharpness(float sharpness) {puff.sharpness(sharpness);return this;}
        /** Stores a legacy blur value from 0.25 to 4. */
        public CloudBuilder blur(float blur) {puff.blur(blur);return this;}
        /** Stores a legacy grid value from 0 to 4. The material uses its authored texels. */
        public CloudBuilder pixelization(float value) {puff.pixelization(value);return this;}
        /** Lifetime in ticks (1 to 1200; 20 ticks = one second). */
        public CloudBuilder life(int ticks) {puff.life(ticks);return this;}
        public CloudBuilder velocity(Vec3 velocity) {puff.velocity(velocity);return this;}
        public CloudBuilder velocity(double x,double y,double z) {return velocity(new Vec3(x,y,z));}
        /** Zero removes the default slight upward acceleration. */
        public CloudBuilder gravity(float gravity) {puff.gravity(gravity);return this;}
        public CloudBuilder friction(float friction) {puff.friction(friction);return this;}
        public CloudBuilder colliding() {puff.colliding();return this;}
        /** Size multipliers over lifetime (0 to 3); equal values disable growth. */
        public CloudBuilder growth(double start,double end) {puff.mistStyle(puff.mistStyle.withGrowth(start,end));return this;}
        /** Fade-in/out durations as lifetime fractions (0 to 1); zero disables that fade. */
        public CloudBuilder fade(double in,double out) {puff.mistStyle(puff.mistStyle.withFade(in,out));return this;}
        /** Repeatable puff layout for repeated emissions. Individual shader material phases remain native. */
        public CloudBuilder seed(long seed) {this.seed=seed;return this;}
        public CloudBuilder curves(LifetimeCurves curves) {puff.curves(curves);return this;}
        public CloudBuilder colorOverLife(int start,int end) {puff.colorOverLife(start,end);return this;}
        /** Puff size multipliers, each 0–4; combines with the mist growth profile. */
        public CloudBuilder sizeOverLife(float start,float end) {puff.sizeOverLife(start,end);return this;}
        /** Opacity multipliers, each 0–1; combines with the existing fade. */
        public CloudBuilder opacityOverLife(float start,float end) {puff.opacityOverLife(start,end);return this;}
        /** Snapshot this cloud for tick-based repeated emission. Default one cloud per second. */
        public ParticleEmitter.Builder emitter() {
            var snapshot=puff.copy();var shape=layout;var movement=motion;var fixedSeed=seed;
            return new ParticleEmitter.Builder(p->snapshot.cloud(p,shape,movement,fixedSeed,false),shape.count(),snapshot.life)
                .emissionsPerSecond(1);
        }
        /** Returns native submissions, or zero when unavailable/culled. Reuse this builder for later emissions. */
        public int spawn(Vec3 position) {return puff.cloud(position,layout,motion,seed);}
    }

    public static final class Builder {
        private OrbStyle style;
        private MistStyle mistStyle=MistStyle.DEFAULT;
        private LifetimeCurves curves=LifetimeCurves.DEFAULT;
        private Vec3 velocity = Vec3.ZERO;
        private int color = 0xFFF0DE, life = 20;
        private float size = .09f, gravity, friction = .96f;
        private boolean collision;

        private Builder(OrbStyle style) { this.style = Objects.requireNonNull(style); }
        private Builder copy() {
            var b=new Builder(style);b.mistStyle=mistStyle;b.curves=curves;b.velocity=velocity;b.color=color;b.life=life;
            b.size=size;b.gravity=gravity;b.friction=friction;b.collision=collision;return b;
        }
        /** Particle tint as 0xRRGGBB. */
        public Builder color(int rgb) { color = rgb; return this; }
        /** Half-width in blocks, positive; mist allows at most 1.5 before growth. */
        public Builder size(float halfSize) {
            if (!Float.isFinite(halfSize) || halfSize <= 0) throw new IllegalArgumentException("Size must be positive");
            if (style.shape() == OrbStyle.Shape.MIST && halfSize > 1.5f) {
                throw new IllegalArgumentException("Mist half-size must not exceed 1.5 blocks");
            }
            size = halfSize; return this;
        }
        /** Lifetime, 1 to 1200 ticks (20 ticks = one second). */
        public Builder life(int ticks) {
            if (ticks < 1 || ticks > 1200) throw new IllegalArgumentException("Lifetime must be 1 to 1200 ticks");
            life = ticks; return this;
        }
        /** Initial velocity in blocks per tick. */
        public Builder velocity(Vec3 velocity) { this.velocity = finite(velocity); return this; }
        public Builder velocity(double x,double y,double z) {return velocity(new Vec3(x,y,z));}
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
        /** Material opacity, 0 to 1, before the particle's lifetime fade. */
        public Builder opacity(float opacity) { style = style.withOpacity(opacity); return this; }
        /** Stores a legacy value from 0.25 to 4. Artwork uses its fixed edge profile. Includes the wake. */
        public Builder sharpness(float sharpness) { style = style.withSharpness(sharpness); return this; }
        /** Stores a legacy blur value from 0.25 to 4. */
        public Builder blur(float blur) {style=style.withBlur(blur);return this;}
        /** Stores a legacy grid value from 0 to 4. The material uses its authored texels. */
        public Builder pixelization(float value) {style=style.withPixelization(value);return this;}
        /** Configure growth and fading for individual mist puffs, clouds and mist bursts. */
        public Builder mistStyle(MistStyle profile) {mistStyle=Objects.requireNonNull(profile,"profile");return this;}
        /** Optional immutable curves. Size/opacity multiply authored values; color replaces RGB. */
        public Builder curves(LifetimeCurves curves) {this.curves=Objects.requireNonNull(curves,"curves");return this;}
        public Builder colorOverLife(int start,int end) {curves=curves.withColor(ColorGradient.between(start,end));return this;}
        /** Half-size multipliers from birth to death, each 0–4. */
        public Builder sizeOverLife(float start,float end) {curves=curves.withSize(FloatCurve.linear(start,end));return this;}
        /** Opacity multipliers from birth to death, each 0–1. Existing native fading still applies. */
        public Builder opacityOverLife(float start,float end) {curves=curves.withOpacity(FloatCurve.linear(start,end));return this;}
        /** Snapshot particle options for a tick-based emitter; follow/at, then start. Default 10 particles/second. */
        public ParticleEmitter.Builder emitter() {
            var snapshot=copy();return new ParticleEmitter.Builder(p->snapshot.spawn(p)==null ? 0 : 1,1,snapshot.life);
        }

        /** Null means no world, Minimal particles, distance culling or unavailable providers. */
        public SoftOrbParticle spawn(Vec3 position) { return spawn(position, velocity); }

        private SoftOrbParticle spawn(Vec3 position, Vec3 velocity) {
            finite(position);
            var mc = Minecraft.getInstance();
            if (!canSpawn(mc, position)) return null;
            var orb = SoftOrbParticle.spawn(position, velocity, size, life, color);
            if (orb != null) orb.style(style).mistStyle(mistStyle).curves(curves).physics(gravity, friction, collision);
            return orb;
        }

        /** Twelve puffs distributed through a small cloud; returns native-engine submissions. */
        public int cloud(Vec3 position) { return cloud(position, MistCloud.DEFAULT); }

        public int cloud(Vec3 position, int count, double radius) {
            return cloud(position, new MistCloud(count, radius));
        }

        /** One-shot volume, at most 32 puffs. Call occasionally, rather than every render frame. */
        public int cloud(Vec3 position, MistCloud cloud) {
            return cloud(position,cloud,MistCloud.Motion.DEFAULT,null);
        }

        private int cloud(Vec3 position,MistCloud cloud,MistCloud.Motion motion,Long seed) {
            return cloud(position,cloud,motion,seed,true);
        }

        private int cloud(Vec3 position,MistCloud cloud,MistCloud.Motion motion,Long seed,boolean scaleDensity) {
            finite(position);
            Objects.requireNonNull(cloud, "cloud");
            var mc = Minecraft.getInstance();
            if (!canSpawn(mc, position)) return 0;
            double phase = seed==null ? mc.level.random.nextDouble() : new java.util.Random(seed).nextDouble();
            var samples = new dev.particlefxlib.internal.client.CloudSampler(cloud,motion,phase);
            int stride = scaleDensity && mc.options.particles().get() == ParticleStatus.DECREASED ? 2 : 1;
            int emitted = 0;
            for (int i = 0; i < cloud.count(); i += stride) {
                samples.sample(i);
                if (spawn(position.add(samples.x,samples.y,samples.z),
                        velocity.add(samples.dx,samples.dy,samples.dz)) != null) emitted++;
            }
            return emitted;
        }

        /** Evenly distributed directions; returns the number submitted to the native engine. */
        public int burst(Vec3 position, int count, double speed) {
            finite(position);
            int limit = style.shape() == OrbStyle.Shape.MIST ? MistCloud.MAX_PUFFS : 128;
            if (count < 1 || count > limit || !Double.isFinite(speed) || speed < 0) {
                throw new IllegalArgumentException("Burst needs 1 to " + limit + " particles and a nonnegative speed");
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

    private static boolean canSpawn(Minecraft mc, Vec3 position) {
        return mc.level != null && mc.player != null && mc.options.particles().get() != ParticleStatus.MINIMAL
            && mc.player.position().distanceToSqr(position) <= 32 * 32;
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
