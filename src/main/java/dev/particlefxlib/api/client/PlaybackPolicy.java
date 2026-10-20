package dev.particlefxlib.api.client;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Per-scene client hooks for the calling mod's preferences and shared emission/sound budgets. */
public interface PlaybackPolicy {
    PlaybackPolicy DEFAULT = new PlaybackPolicy() {};

    default boolean enabled() { return true; }
    default boolean particle(UUID scene) { return true; }
    default void sound(Vec3 point, SoundEvent sound, float volume, float pitch) {
        var level = Minecraft.getInstance().level;
        if (level != null)
            level.playLocalSound(point.x, point.y, point.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }
}
