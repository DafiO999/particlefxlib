package dev.particlefxlib.api.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.ParticleTypes;
import dev.particlefxlib.api.style.OrbStyle;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Soft lights sharing the native orb batch, with live cast paths and source recovery clocks. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MoteParticles {
    private static SpriteSet sprites;
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleTypes.QUALITY_MOTE.get(), set -> {
            sprites = set;
            return (SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) ->
                new Mote(level, () -> new Vec3(x, y, z), () -> new Vec3(x + dx * 14, y + dy * 14, z + dz * 14), 0xBDA0F0, Vec3.ZERO, set)
                    .style(OrbStyle.MOTE);
        });
    }
    public static void transfer(Supplier<Vec3> from, Supplier<Vec3> to, int color, Vec3 offset) {
        transfer(from, to, color, offset, OrbStyle.MOTE);
    }
    public static void transfer(Supplier<Vec3> from, Supplier<Vec3> to, int color, Vec3 offset, OrbStyle style) {
        var mc = Minecraft.getInstance();
        if (mc.level != null && sprites != null)
            mc.particleEngine.add(new Mote(mc.level, from, to, color, offset, sprites).style(style));
    }
    public static void glint(Vec3 point, double strength, int color) {
        glint(point, strength, color, OrbStyle.MOTE);
    }
    public static void glint(Vec3 point, double strength, int color, OrbStyle style) {
        var mc = Minecraft.getInstance();
        if (mc.level != null && sprites != null) {
            var mote = new Mote(mc.level, () -> point, () -> point.add(0,.04,0), color, Vec3.ZERO, sprites);
            mote.scale((float)(.045 + .05 * strength) / .095f);
            mote.style(style);
            mc.particleEngine.add(mote);
        }
    }
    /** A shared live halo lets persistent particles follow a moving source and one return clock. */
    public static final class Recovery {
        public AABB bounds;
        public int remaining, emitted, elapsed;
        public boolean cancelled;
        public final int color, returnWindow;
        public final OrbStyle style;
        public Recovery(AABB bounds, int color, int remaining) {
            this(bounds, color, remaining, OrbStyle.MOTE);
        }
        public Recovery(AABB bounds, int color, int remaining, OrbStyle style) {
            this.bounds = bounds; this.color = color; this.remaining = remaining;
            this.style = java.util.Objects.requireNonNull(style);
            returnWindow = Math.min(16, Math.max(4, remaining / 2));
        }
        public void emit() {
            var mc = Minecraft.getInstance();
            if (mc.level != null && sprites != null) mc.particleEngine.add(new ReturningMote(mc.level, this, emitted++, sprites));
        }
    }
    private static final class ReturningMote extends SoftOrbParticle {
        private final Recovery recovery;
        private final double phase, height;
        private final int returnDelay;
        private final float size;
        private Vec3 returningOffset;
        private int returnRemaining;
        private double returnProgress;
        ReturningMote(ClientLevel level, Recovery recovery, int index, SpriteSet sprites) {
            super(level, recovery.bounds.getCenter().x, recovery.bounds.getCenter().y, recovery.bounds.getCenter().z, 0, 0, 0, sprites);
            this.recovery = recovery;
            style(recovery.style);
            // Rotate each quality's halo so companion motes never occupy identical paths.
            phase = index * 2.399963229728653 + ((recovery.color >> 8) & 255) * .013;
            height = ((index * 7) % 24 + .5) / 12 - 1;
            returnDelay = index * 3 % 5; size = .075f + index % 3 * .008f;
            lifetime = 240; hasPhysics = false; quadSize = size * .35f; alpha = 0;
            int color = recovery.color;
            setColor(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f);
            Vec3 point = recovery.bounds.getCenter().add(orbit());
            setPos(point.x, point.y, point.z); xo = x; yo = y; zo = z;
        }
        private Vec3 orbit() {
            var box = recovery.bounds;
            double angle = phase + age * .055;
            return new Vec3(Math.cos(angle) * (box.getXsize() * .5 + .17),
                height * (box.getYsize() * .5 + .14) + Math.sin(angle * 1.7) * .045,
                Math.sin(angle) * (box.getZsize() * .5 + .17));
        }
        @Override public void tick() {
            xo = x; yo = y; zo = z;
            if (recovery.cancelled || recovery.remaining <= 0 || ++age >= lifetime) { remove(); return; }
            double appearance = smooth(Math.min(1, age / 6.0));
            Vec3 offset = orbit().scale(1 + .12 * (1 - appearance));
            if (recovery.remaining <= Math.max(3, recovery.returnWindow - returnDelay)) {
                if (returningOffset == null) { returningOffset = offset; returnRemaining = recovery.remaining; }
                // Keep moving inward if a late clock update briefly increases the remaining time.
                returnProgress = Math.max(returnProgress, Math.max(0, Math.min(1,
                    1 - (recovery.remaining - 1.0) / Math.max(1, returnRemaining - 1))));
                double t = returnProgress, radius = 1 - smooth(t);
                double angle = .055 * (returnRemaining - 1) * t + (2.4 + returnDelay * .12) * t * t;
                double cos = Math.cos(angle), sin = Math.sin(angle);
                offset = new Vec3((returningOffset.x * cos - returningOffset.z * sin) * radius,
                    returningOffset.y * radius + Math.min(.2, recovery.bounds.getYsize() * .2) * Math.sin(Math.PI * t) * (1 - t),
                    (returningOffset.x * sin + returningOffset.z * cos) * radius);
            }
            Vec3 point = recovery.bounds.getCenter().add(offset);
            setPos(point.x, point.y, point.z);
            alpha = (float)(appearance * smooth(Math.min(1, (1 - returnProgress) * 5)));
            quadSize = size * (float)(.35 + .65 * appearance) * (float)(1 + .18 * Math.sin(Math.PI * returnProgress) - .65 * returnProgress * returnProgress);
        }
        private static double smooth(double t) { return t * t * (3 - 2 * t); }
    }
    private static final class Mote extends SoftOrbParticle {
        private final Supplier<Vec3> from, to;
        private final Vec3 offset;
        Mote(ClientLevel level, Supplier<Vec3> from, Supplier<Vec3> to, int color, Vec3 offset, SpriteSet sprites) {
            super(level, from.get().x, from.get().y, from.get().z, 0, 0, 0, sprites);
            this.from = from; this.to = to; this.offset = offset;
            lifetime = 14; hasPhysics = false; quadSize = offset == Vec3.ZERO ? .095f : .055f;
            setColor(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f);
        }
        @Override public void tick() {
            xo = x; yo = y; zo = z;
            if (++age >= lifetime) { remove(); return; }
            double t = age / (double)(lifetime - 1), eased = t * t * (3 - 2 * t);
            Vec3 point = from.get().lerp(to.get(), eased).add(offset.scale(Math.sin(t * Math.PI)));
            setPos(point.x, point.y, point.z); alpha = (float)Math.min(1, (1 - t) * 5);
        }
    }
    private MoteParticles() {}
}
