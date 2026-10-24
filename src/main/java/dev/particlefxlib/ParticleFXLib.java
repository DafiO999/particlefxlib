package dev.particlefxlib;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Common entry point; safe to load on dedicated servers without client classes. */
@Mod(ParticleFXLib.ID)
public final class ParticleFXLib {
    public static final String ID = "particlefxlib";

    public ParticleFXLib(IEventBus bus) {
        dev.particlefxlib.api.ParticleTypes.register(bus);
        bus.addListener(dev.particlefxlib.internal.network.ParticleNetworking::register);
    }
}
