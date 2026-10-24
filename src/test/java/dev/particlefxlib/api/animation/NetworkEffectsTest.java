package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.network.NetworkEffects;
import dev.particlefxlib.internal.network.EffectPayload;
import dev.particlefxlib.internal.network.StopEffectPayload;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NetworkEffectsTest {
    @Test void wireRoundTripPreservesPositionsTimingAndOptionalOwner() {
        for(UUID owner:new UUID[]{null,UUID.randomUUID()}) {
            var payload=new EffectPayload(id("dimension"),id("effect"),UUID.randomUUID(),owner,new Vec3(1,2,3),new Vec3(4,5,6),1.5,1234);
            var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
            try {
                EffectPayload.CODEC.encode(buffer,payload);assertTrue(buffer.readableBytes()<256);
                assertEquals(payload,EffectPayload.CODEC.decode(buffer));assertEquals(0,buffer.readableBytes());
                var stop=new StopEffectPayload(payload.dimension(),payload.scene());
                StopEffectPayload.CODEC.encode(buffer,stop);assertEquals(stop,StopEffectPayload.CODEC.decode(buffer));
            } finally {buffer.release();}
        }
    }
    @Test void registryRejectsConflictingDefinitionsAndInvalidRequests() {
        var effect=OrbEffects.orbit(0x75E9E3);var id=id("test_registry");
        NetworkEffects.register(id,effect);NetworkEffects.register(id,effect);assertSame(effect,NetworkEffects.definition(id));
        assertThrows(IllegalArgumentException.class,()->NetworkEffects.register(id,OrbEffects.burst(0x75E9E3)));
        assertThrows(IllegalArgumentException.class,()->NetworkEffects.effect(id("unknown")));
        assertThrows(IllegalArgumentException.class,()->NetworkEffects.effect(id).strength(0));
        assertThrows(IllegalArgumentException.class,()->new EffectPayload(id,id,UUID.randomUUID(),null,new Vec3(Double.NaN,0,0),Vec3.ZERO,1,0));
    }
    private static ResourceLocation id(String path) {return ResourceLocation.fromNamespaceAndPath("particlefxlib_test",path);}
}
