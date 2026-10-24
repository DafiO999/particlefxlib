package dev.particlefxlib.internal.network;

import dev.particlefxlib.ParticleFXLib;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Bounded server-to-client instruction; definitions are registered locally, never supplied by the packet. */
public record EffectPayload(ResourceLocation dimension,ResourceLocation effect,UUID scene,UUID owner,
                            Vec3 start,Vec3 focus,double strength,long tick) implements CustomPacketPayload {
    public static final Type<EffectPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"play_effect"));
    public static final StreamCodec<RegistryFriendlyByteBuf,EffectPayload> CODEC=StreamCodec.of(EffectPayload::write,EffectPayload::read);
    public EffectPayload {
        Objects.requireNonNull(dimension);Objects.requireNonNull(effect);Objects.requireNonNull(scene);
        Objects.requireNonNull(start);Objects.requireNonNull(focus);
        if(!Double.isFinite(start.x+start.y+start.z+focus.x+focus.y+focus.z) || !Double.isFinite(strength) || strength<=0 || strength>3.5 || tick<0)
            throw new IllegalArgumentException("Invalid network effect positions, strength (0–3.5] or start tick");
    }
    private static void write(RegistryFriendlyByteBuf b,EffectPayload p) {
        b.writeResourceLocation(p.dimension);b.writeResourceLocation(p.effect);b.writeUUID(p.scene);
        b.writeBoolean(p.owner!=null);if(p.owner!=null)b.writeUUID(p.owner);
        b.writeDouble(p.start.x);b.writeDouble(p.start.y);b.writeDouble(p.start.z);
        b.writeDouble(p.focus.x);b.writeDouble(p.focus.y);b.writeDouble(p.focus.z);
        b.writeDouble(p.strength);b.writeVarLong(p.tick);
    }
    private static EffectPayload read(RegistryFriendlyByteBuf b) {
        var dimension=b.readResourceLocation();var effect=b.readResourceLocation();var scene=b.readUUID();
        UUID owner=b.readBoolean() ? b.readUUID() : null;
        var start=new Vec3(b.readDouble(),b.readDouble(),b.readDouble());var focus=new Vec3(b.readDouble(),b.readDouble(),b.readDouble());
        return new EffectPayload(dimension,effect,scene,owner,start,focus,b.readDouble(),b.readVarLong());
    }
    @Override public Type<EffectPayload> type() {return TYPE;}
}
