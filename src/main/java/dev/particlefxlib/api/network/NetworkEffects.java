package dev.particlefxlib.api.network;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.internal.network.EffectPayload;
import dev.particlefxlib.internal.network.StopEffectPayload;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional server-authoritative playback helpers. Safe to load on dedicated servers. */
public final class NetworkEffects {
    private static final Map<ResourceLocation,OrbEffect> EFFECTS=new ConcurrentHashMap<>();
    /** Register the same immutable definition on both sides during your mod's common initialization. */
    public static void register(ResourceLocation id,OrbEffect definition) {
        Objects.requireNonNull(id,"id");Objects.requireNonNull(definition,"definition");
        var previous=EFFECTS.putIfAbsent(id,definition);
        if(previous!=null && !previous.equals(definition))throw new IllegalArgumentException("An effect is already registered as "+id);
    }
    /** Lookup for integrations. Null means that this mod did not register the ID locally. */
    public static OrbEffect definition(ResourceLocation id) {return EFFECTS.get(Objects.requireNonNull(id));}
    public static Builder effect(ResourceLocation id) {
        if(definition(id)==null)throw new IllegalArgumentException("Register the effect on both sides before playing it: "+id);
        return new Builder(id);
    }
    public static SentEffect playToTrackingPlayers(ResourceLocation id,Entity target) {return effect(id).sendToTracking(target);}
    public static SentEffect playToPlayer(ResourceLocation id,ServerPlayer player,Vec3 position) {return effect(id).at(position).sendToPlayer(player);}

    public static final class Builder {
        private final ResourceLocation id;
        private Vec3 start,focus;
        private double strength=1,range=32;
        private UUID owner;
        private Builder(ResourceLocation id) {this.id=id;}
        public Builder at(Vec3 position) {start=position(position);return this;}
        public Builder towards(Vec3 position) {focus=position(position);return this;}
        /** Effect strength, positive and at most 3.5. Default 1. */
        public Builder strength(double value) {
            if(!Double.isFinite(value) || value<=0 || value>3.5)throw new IllegalArgumentException("Effect strength must be positive and at most 3.5");
            strength=value;return this;
        }
        /** Optional appearance owner. The client must already know that owner's profile. */
        public Builder owner(UUID owner) {this.owner=owner;return this;}
        public Builder owner(Entity owner) {return owner(Objects.requireNonNull(owner).getUUID());}
        /** Nearby-recipient range in blocks, positive and at most 32. Default 32. */
        public Builder range(double blocks) {
            if(!Double.isFinite(blocks) || blocks<=0 || blocks>32)throw new IllegalArgumentException("Network effect range must be positive and at most 32 blocks");
            range=blocks;return this;
        }
        /** Tracking players plus the entity itself when it is a player. Default position: target.position(). */
        public SentEffect sendToTracking(Entity target) {
            if(!(Objects.requireNonNull(target).level() instanceof ServerLevel level))throw new IllegalArgumentException("Tracking playback needs a server-side entity");
            serverThread(level.getServer());
            var players=new LinkedHashSet<>(level.getChunkSource().chunkMap.getPlayersWatching(target));
            if(target instanceof ServerPlayer player)players.add(player);
            return send(level,players,start==null ? target.position() : start);
        }
        /** Default position is the player's position. */
        public SentEffect sendToPlayer(ServerPlayer player) {
            return send(player.serverLevel(),List.of(player),start==null ? player.position() : start);
        }
        /** Sends to players in this dimension within range of at(position). */
        public SentEffect sendToNearby(ServerLevel level) {
            serverThread(level.getServer());
            if(start==null)throw new IllegalStateException("Choose at(position) before nearby playback");
            return send(level,level.getPlayers(p->p.distanceToSqr(start)<=range*range),start);
        }
        private SentEffect send(ServerLevel level,Collection<ServerPlayer> players,Vec3 position) {
            serverThread(level.getServer());
            UUID scene=UUID.randomUUID();long tick=level.getGameTime();
            var payload=new EffectPayload(level.dimension().location(),id,scene,owner,position,focus==null ? position : focus,strength,tick);
            var recipients=new ArrayList<UUID>();
            for(var player:players)if(player.connection.hasChannel(EffectPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player,payload);recipients.add(player.getUUID());
            }
            return new SentEffect(level.getServer(),level.dimension().location(),scene,recipients);
        }
    }

    /** Server-side cancellation handle. Receipt does not guarantee rendering: clients keep their normal budgets/settings. */
    public static final class SentEffect implements AutoCloseable {
        private final MinecraftServer server;
        private final ResourceLocation dimension;
        private final UUID id;
        private final List<UUID> recipients;
        private boolean stopped;
        private SentEffect(MinecraftServer server,ResourceLocation dimension,UUID id,List<UUID> recipients) {
            this.server=server;this.dimension=dimension;this.id=id;this.recipients=List.copyOf(recipients);
        }
        public UUID id() {return id;}
        public int recipientCount() {return recipients.size();}
        /** Stop only this requested scene on the original recipients, even if they moved out of range. Idempotent. */
        public void stop() {
            serverThread(server);if(stopped)return;stopped=true;
            var payload=new StopEffectPayload(dimension,id);
            for(var uuid:recipients) {
                var player=server.getPlayerList().getPlayer(uuid);
                if(player!=null && player.connection.hasChannel(StopEffectPayload.TYPE))PacketDistributor.sendToPlayer(player,payload);
            }
        }
        @Override public void close() {stop();}
    }
    private static void serverThread(MinecraftServer server) {
        if(!server.isSameThread())throw new IllegalStateException("Network effect sends and stops must run on the server thread");
    }
    private static Vec3 position(Vec3 point) {
        Objects.requireNonNull(point,"position");
        if(!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z))throw new IllegalArgumentException("Effect positions must be finite");
        return point;
    }
    private NetworkEffects() {}
}
