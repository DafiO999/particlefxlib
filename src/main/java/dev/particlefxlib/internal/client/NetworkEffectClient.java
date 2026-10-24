package dev.particlefxlib.internal.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.network.NetworkEffects;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.internal.network.EffectPayload;
import dev.particlefxlib.internal.network.StopEffectPayload;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class NetworkEffectClient {
    private static final Map<UUID,Long> SCENES=new HashMap<>();
    private static Object world;
    private static void sync() {
        var level=Minecraft.getInstance().level;
        if(world!=level) {SCENES.clear();world=level;}
        if(level!=null && !SCENES.isEmpty())SCENES.entrySet().removeIf(e->e.getValue()<=level.getGameTime());
    }
    public static void play(EffectPayload payload) {
        sync();var mc=Minecraft.getInstance();var effect=NetworkEffects.definition(payload.effect());
        if(mc.level==null || !mc.level.dimension().location().equals(payload.dimension()) || effect==null || SCENES.size()>=128)return;
        try(var owner=ParticleAppearance.forOwner(payload.owner())) {
            if(OrbAnimationEngine.play(effect,payload.scene(),payload.start(),payload.focus(),payload.strength(),payload.tick()))
                SCENES.put(payload.scene(),payload.tick()+effect.timeline().duration());
        }
    }
    public static void stop(StopEffectPayload payload) {
        sync();var level=Minecraft.getInstance().level;
        if(level!=null && level.dimension().location().equals(payload.dimension()) && SCENES.remove(payload.scene())!=null)
            OrbAnimationEngine.stop(payload.scene());
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {sync();}
    private NetworkEffectClient() {}
}
