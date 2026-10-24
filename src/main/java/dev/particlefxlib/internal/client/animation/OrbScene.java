package dev.particlefxlib.internal.client.animation;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.client.PlaybackPolicy;
import java.util.BitSet;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

/** Mutable playback state for one immutable effect. */
final class OrbScene {
    final OrbEffect effect;
    final UUID id;
    final Vec3 start, focus;
    final double strength;
    final long tick;
    final int stride;
    final PlaybackPolicy policy;
    final UUID owner = dev.particlefxlib.api.style.ParticleAppearance.owner();
    final BitSet layers = new BitSet(), sounds = new BitSet();
    boolean burst;

    OrbScene(OrbEffect effect, UUID id, Vec3 start, Vec3 focus, double strength,
             long tick, int stride, PlaybackPolicy policy) {
        this.effect = effect;
        this.id = id;
        this.start = start;
        this.focus = focus;
        this.strength = strength;
        this.tick = tick;
        this.stride = stride;
        this.policy = policy;
    }

    Vec3 world(OrbVector point, double age) {
        return start.lerp(focus, effect.timeline().eased("gather", age)).add(point.x(), point.y(), point.z());
    }
}
