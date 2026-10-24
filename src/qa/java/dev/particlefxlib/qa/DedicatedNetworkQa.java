package dev.particlefxlib.qa;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.api.network.NetworkEffects;
import dev.particlefxlib.api.style.FloatCurve;
import dev.particlefxlib.api.style.LifetimeCurves;
import dev.particlefxlib.internal.network.EffectPayload;
import dev.particlefxlib.internal.network.StopEffectPayload;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Actual dedicated-server mod loading, common registry and payload registration. No client classes. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.DEDICATED_SERVER)
public final class DedicatedNetworkQa {
    @SubscribeEvent public static void started(ServerStartedEvent event) {
        if(!Boolean.getBoolean("particlefxlib.serverLoadQa"))return;
        var server=event.getServer();
        try {
            var id=ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"dedicated_qa");
            NetworkEffects.register(id,OrbEffects.orbit(0x75E9E3).withCurves(LifetimeCurves.DEFAULT.withSize(FloatCurve.linear(.5f,1))));
            if(NetworkRegistry.getCodec(EffectPayload.TYPE.id(),ConnectionProtocol.PLAY,PacketFlow.CLIENTBOUND)==null
                || NetworkRegistry.getCodec(StopEffectPayload.TYPE.id(),ConnectionProtocol.PLAY,PacketFlow.CLIENTBOUND)==null)
                throw new IllegalStateException("Network payloads were not registered on the dedicated server");
            var scene=NetworkEffects.effect(id).at(new Vec3(0,80,0)).sendToNearby(server.overworld());
            if(scene.recipientCount()!=0)throw new IllegalStateException("Disposable server unexpectedly has players");
            scene.stop();scene.stop();
            LogUtils.getLogger().info("DEDICATED NETWORK QA PASS: physical dedicated-server mod load, common curve/effect registry, both optional payload codecs, server request/cancellation without client classes");
        } finally {server.halt(false);}
    }
    private DedicatedNetworkQa() {}
}
