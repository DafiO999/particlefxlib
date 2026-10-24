package dev.particlefxlib.internal.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registration is common-side; client classes are only resolved when a clientbound handler runs. */
public final class ParticleNetworking {
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("1").optional();
        registrar.playToClient(EffectPayload.TYPE,EffectPayload.CODEC,(payload,context)->{
            if(FMLEnvironment.dist==Dist.CLIENT)dev.particlefxlib.internal.client.NetworkEffectClient.play(payload);
        });
        registrar.playToClient(StopEffectPayload.TYPE,StopEffectPayload.CODEC,(payload,context)->{
            if(FMLEnvironment.dist==Dist.CLIENT)dev.particlefxlib.internal.client.NetworkEffectClient.stop(payload);
        });
    }
    private ParticleNetworking() {}
}
