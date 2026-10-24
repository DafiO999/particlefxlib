package dev.particlefxlib.internal.network;

import dev.particlefxlib.ParticleFXLib;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record StopEffectPayload(ResourceLocation dimension,UUID scene) implements CustomPacketPayload {
    public static final Type<StopEffectPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"stop_effect"));
    public static final StreamCodec<RegistryFriendlyByteBuf,StopEffectPayload> CODEC=StreamCodec.of(
        (b,p)->{b.writeResourceLocation(p.dimension);b.writeUUID(p.scene);},b->new StopEffectPayload(b.readResourceLocation(),b.readUUID()));
    public StopEffectPayload {Objects.requireNonNull(dimension);Objects.requireNonNull(scene);}
    @Override public Type<StopEffectPayload> type() {return TYPE;}
}
