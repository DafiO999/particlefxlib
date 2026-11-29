package dev.particlefxlib.internal.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.PixelParticle;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ParticleGroup;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** An atlas sprite on the vanilla particle batch, with no additional geometry. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PixelSpriteParticle extends TextureSheetParticle {
    private static final int LAST_FRAME = 3;
    private static final Optional<ParticleGroup> GROUP = Optional.of(new ParticleGroup(256));
    private static final int FULL_BRIGHT = 0xF000F0;

    private record Motion(float size, int life, double launchY, float gravity, float drag, float sway,
                          float spin, float endScale, int frameTicks, boolean luminous) {}

    // frameTicks = 0 plays the sprite sequence once using the normalized lifetime.
    private static final Motion CINDER = new Motion(.09f, 34, .031, -.015f, .95f, .0021f, .035f, .48f, 0, true);
    private static final Motion FROST = new Motion(.13f, 42, -.012, .012f, .95f, .0028f, .085f, .80f, 4, false);
    private static final Motion SPORE = new Motion(.10f, 46, .014, -.004f, .94f, .0017f, .025f, .82f, 5, true);
    private static final Motion RUNE = new Motion(.12f, 24, .048, .045f, .96f, .0012f, .19f, .64f, 0, true);

    private final Motion motion;
    private final SpriteSet sprites;
    private final float phase;
    private final float swayX;
    private final float swayZ;
    private final float spin;
    private final int frameOffset;
    private int frame = -1;

    private PixelSpriteParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                                SpriteSet sprites, Motion motion) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.motion = motion;
        float heading = random.nextFloat() * Mth.TWO_PI;
        phase = random.nextFloat() * Mth.TWO_PI;
        swayX = motion.sway * Mth.cos(heading);
        swayZ = motion.sway * Mth.sin(heading);
        spin = random.nextBoolean() ? motion.spin : -motion.spin;
        frameOffset = motion.frameTicks == 0 ? 0 : random.nextInt((LAST_FRAME + 1) * motion.frameTicks);
        roll = oRoll = (random.nextFloat() - .5f) * .8f;
        hasPhysics = false;
        gravity = motion.gravity;
        friction = motion.drag;
        xd = dx;
        yd = dy + motion.launchY;
        zd = dz;
        lifetime = motion.life;
        quadSize = motion.size;
        updateFrame();
    }

    public void configure(float size, int life, int color) {
        if (size > 0) quadSize = size;
        if (life > 0) lifetime = life;
        setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
    }

    @Override public void tick() {
        float wave = Mth.sin(phase + age * .26f);
        xd += wave * swayX;
        zd += wave * swayZ;
        super.tick();
        if (removed) return;

        oRoll = roll;
        roll += spin;
        updateFrame();
        int fadeTicks = Math.min(lifetime, 7);
        alpha = Math.min(1f, (lifetime - age + 1f) / fadeTicks);
    }

    private void updateFrame() {
        int next = motion.frameTicks == 0 ? Math.min(LAST_FRAME, age * (LAST_FRAME + 1) / lifetime)
            : (age + frameOffset) / motion.frameTicks % (LAST_FRAME + 1);
        if (frame != next) {
            frame = next;
            setSprite(sprites.get(frame, LAST_FRAME));
        }
    }

    @Override public float getQuadSize(float partialTick) {
        float progress = Math.clamp((age - 1 + partialTick) / lifetime, 0, 1);
        return quadSize * Mth.lerp(progress, 1f, motion.endScale);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    @Override protected int getLightColor(float partialTick) {
        return motion.luminous ? FULL_BRIGHT : super.getLightColor(partialTick);
    }

    @Override public Optional<ParticleGroup> getParticleGroup() { return GROUP; }

    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event) {
        register(event, PixelParticle.CINDER, CINDER);
        register(event, PixelParticle.FROST_FLAKE, FROST);
        register(event, PixelParticle.GLOWSPORE, SPORE);
        register(event, PixelParticle.RUNE_SHARD, RUNE);
    }

    private static void register(RegisterParticleProvidersEvent event, PixelParticle kind, Motion motion) {
        event.registerSpriteSet(kind.type(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
            new PixelSpriteParticle(level, x, y, z, dx, dy, dz, sprites, motion));
    }
}
