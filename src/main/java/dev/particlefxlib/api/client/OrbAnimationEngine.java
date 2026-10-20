package dev.particlefxlib.api.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.internal.client.animation.OrbPlayback;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Client-thread playback. Native particles share a fixed simulation clock and bounded budgets. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT)
public final class OrbAnimationEngine {
    public static final int MAX_ACTIVE = 192, MAX_SCENES = 2;
    private static final OrbPlayback PLAYBACK = new OrbPlayback();

    public static boolean play(OrbEffect effect, Vec3 start, Vec3 focus, double strength) {
        return play(effect, start, focus, strength, PlaybackPolicy.DEFAULT);
    }

    public static boolean play(OrbEffect effect, Vec3 start, Vec3 focus, double strength, PlaybackPolicy policy) {
        var level = Minecraft.getInstance().level;
        return level != null && play(effect, UUID.randomUUID(), start, focus, strength, level.getGameTime(), policy);
    }

    /** Play around a stationary point at normal strength. */
    public static boolean play(OrbEffect effect, Vec3 position) { return play(effect, position, position, 1); }

    /** Supply the same UUID and server start tick on each observing client. */
    public static boolean play(OrbEffect effect, UUID id, Vec3 start, Vec3 focus, double strength, long startTick) {
        return play(effect, id, start, focus, strength, startTick, PlaybackPolicy.DEFAULT);
    }

    public static boolean play(OrbEffect effect, UUID id, Vec3 start, Vec3 focus, double strength,
                               long startTick, PlaybackPolicy policy) {
        return PLAYBACK.play(effect, id, start, focus, strength, startTick, policy);
    }

    public static boolean stop(UUID scene) { return PLAYBACK.stop(scene); }
    public static void stopAll() { PLAYBACK.clear(); }
    public static int[] qaStats() { return PLAYBACK.stats(); }
    public static double[] qaMotion() { return PLAYBACK.motionStats(); }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) { PLAYBACK.tick(); }

    private OrbAnimationEngine() {}
}
