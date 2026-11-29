package dev.particlefxlib.api;

import dev.particlefxlib.ParticleFXLib;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registered, server-safe particle types for commands, packets and level.addParticle. */
public final class ParticleTypes {
    private static final DeferredRegister<ParticleType<?>> TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, ParticleFXLib.ID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SOFT_ORB = type("soft_orb");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AIR_SPARK = type("air_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> QUALITY_MOTE = type("quality_mote");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CINDER = type("cinder");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FROST_FLAKE = type("frost_flake");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLOWSPORE = type("glowspore");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RUNE_SHARD = type("rune_shard");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> type(String name) {
        return TYPES.register(name, () -> new SimpleParticleType(false));
    }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private ParticleTypes() {}
}
