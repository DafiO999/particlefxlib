package dev.particlefxlib.api;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Animated pixel sprite presets. Safe to reference from server code. */
public enum PixelParticle {
    /** A hot orange ember that curls upward and cools to red. */
    CINDER(ParticleTypes.CINDER),
    /** A blue-white crystal that tumbles on the way down. */
    FROST_FLAKE(ParticleTypes.FROST_FLAKE),
    /** A luminous green spore that floats and pulses. */
    GLOWSPORE(ParticleTypes.GLOWSPORE),
    /** A violet fragment that spins and breaks into flecks. */
    RUNE_SHARD(ParticleTypes.RUNE_SHARD);

    private final DeferredHolder<ParticleType<?>, SimpleParticleType> type;

    PixelParticle(DeferredHolder<ParticleType<?>, SimpleParticleType> type) {
        this.type = type;
    }

    /** Registered vanilla particle option for level spawns and packets. Call after registration. */
    public SimpleParticleType type() {
        return type.get();
    }
}
