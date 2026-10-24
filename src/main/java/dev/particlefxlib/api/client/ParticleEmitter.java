package dev.particlefxlib.api.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.internal.client.EmissionClock;
import dev.particlefxlib.internal.client.EmissionReservations;
import java.util.*;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Owned client-thread emitter handle. Stop ends emission; already emitted particles finish naturally. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class ParticleEmitter implements AutoCloseable {
    public static final int MAX_EMITTERS=64, MAX_PER_TICK=32, MAX_LIVE_RESERVATIONS=128;
    private static final List<ParticleEmitter> ACTIVE=new ArrayList<>();
    private static final EmissionReservations RESERVED=new EmissionReservations(MAX_LIVE_RESERVATIONS);
    private static Object world;
    private static long lastTick=Long.MIN_VALUE;
    private static boolean ticking;
    private final ClientLevel level;
    private final Builder settings;
    private final UUID owner;
    private final EmissionClock clock=new EmissionClock();
    private boolean stopped,paused;
    private long age,submitted;

    private ParticleEmitter(Builder settings,ClientLevel level) {
        this.settings=settings;this.level=level;this.owner=settings.ownerSet ? settings.owner : ParticleAppearance.owner();
    }
    /** True while active and not explicitly paused, even when distance/settings temporarily suppress emission. */
    public boolean isRunning() {return !stopped && !paused;}
    public boolean isPaused() {return !stopped && paused;}
    public boolean isStopped() {return stopped;}
    /** Number submitted to the native engine, which retains its shared particle cap. */
    public long emittedParticles() {return submitted;}
    public long ageTicks() {return age;}
    public void pause() {clientThread();if(!stopped) {paused=true;clock.reset();}}
    public void resume() {clientThread();if(!stopped) {paused=false;clock.reset();}}
    public void stop() {clientThread();stopped=true;clock.reset();}
    @Override public void close() {stop();}

    /** Created by a particle/cloud builder; starting snapshots every option. */
    public static final class Builder {
        private final ToIntFunction<Vec3> spawn;
        private final int cost,life;
        private Supplier<Vec3> target;
        private Vec3 offset=Vec3.ZERO;
        private double rate=10,spread,range=32;
        private long duration=Long.MAX_VALUE;
        private boolean distanceScaling=true,ownerSet;
        private UUID owner;
        Builder(ToIntFunction<Vec3> spawn,int cost,int life) {this.spawn=spawn;this.cost=cost;this.life=life;}
        private Builder(Builder b) {
            spawn=b.spawn;cost=b.cost;life=b.life;target=b.target;offset=b.offset;rate=b.rate;spread=b.spread;
            range=b.range;duration=b.duration;distanceScaling=b.distanceScaling;ownerSet=b.ownerSet;owner=b.owner;
        }
        public Builder at(Vec3 position) {var fixed=finite(position);target=()->fixed;return this;}
        /** A fixed block-center position. Use follow(BlockPos) to stop if the block disappears. */
        public Builder at(BlockPos position) {return at(Vec3.atCenterOf(position));}
        /** World-coordinate position supplier; returning null stops the emitter. Called on client ticks only. */
        public Builder follow(Supplier<Vec3> position) {target=Objects.requireNonNull(position);return this;}
        public Builder follow(Entity entity) {
            Objects.requireNonNull(entity);
            return follow(()->entity.level()==Minecraft.getInstance().level && entity.isAlive() && !entity.isRemoved() ? entity.position() : null);
        }
        public Builder follow(BlockEntity block) {
            Objects.requireNonNull(block);
            return follow(()->block.getLevel()==Minecraft.getInstance().level && !block.isRemoved()
                && block.getLevel().hasChunkAt(block.getBlockPos()) && block.getLevel().getBlockEntity(block.getBlockPos())==block
                    ? Vec3.atCenterOf(block.getBlockPos()) : null);
        }
        /** Stops on block replacement or chunk unload; state changes of the same block are allowed. */
        public Builder follow(BlockPos position) {
            var mc=Minecraft.getInstance();var pos=position.immutable();var level=mc.level;
            var block=level==null ? null : level.getBlockState(pos).getBlock();
            return follow(()->level!=null && level==mc.level && level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()
                && level.getBlockState(pos).getBlock()==block ? Vec3.atCenterOf(pos) : null);
        }
        /** World-axis offset in blocks, added to the target each tick. */
        public Builder offset(double x,double y,double z) {offset=finite(new Vec3(x,y,z));return this;}
        /** Individual particle emissions per second, 0–640. For cloud builders use emissionsPerSecond. */
        public Builder particlesPerSecond(double value) {return emissionsPerSecond(value);}
        /** Emissions per second, 0–640. Defaults: 10 for particles, 1 for clouds; each cloud uses its puff count. */
        public Builder emissionsPerSecond(double value) {
            if(!Double.isFinite(value) || value<0 || value>640)throw new IllegalArgumentException("Emission rate must be 0 to 640 per second");
            rate=value;return this;
        }
        /** Random starting-position radius in blocks, 0–4. */
        public Builder spread(double radius) {
            if(!Double.isFinite(radius) || radius<0 || radius>4)throw new IllegalArgumentException("Emitter spread must be 0 to 4 blocks");
            spread=radius;return this;
        }
        /** Emitting lifetime in client ticks, positive. Pausing freezes this clock; default is until stopped. */
        public Builder duration(int ticks) {
            if(ticks<=0)throw new IllegalArgumentException("Emitter duration must be positive ticks");duration=ticks;return this;
        }
        public Builder forever() {duration=Long.MAX_VALUE;return this;}
        /** Culling range, positive and at most 32 blocks. Default 32. */
        public Builder range(double blocks) {
            if(!Double.isFinite(blocks) || blocks<=0 || blocks>32)throw new IllegalArgumentException("Emitter range must be positive and at most 32 blocks");
            range=blocks;return this;
        }
        /** Default true: full rate within half the range, fading to zero at the outer range. */
        public Builder distanceScaling(boolean enabled) {distanceScaling=enabled;return this;}
        /** Optional owner; otherwise captures the current owner scope at start. Null explicitly means unowned. */
        public Builder owner(UUID owner) {this.owner=owner;ownerSet=true;return this;}
        /** Returns a stopped handle if no world/providers exist or the 64-emitter limit is reached. */
        public ParticleEmitter start() {
            clientThread();syncWorld();
            if(target==null)throw new IllegalStateException("Choose at(position) or follow(target) before starting an emitter");
            var mc=Minecraft.getInstance();var result=new ParticleEmitter(new Builder(this),mc.level);
            if(!ticking)ACTIVE.removeIf(e->e.stopped);
            if(mc.level==null || mc.player==null || SoftOrbParticle.sprites()==null || ACTIVE.size()>=MAX_EMITTERS)result.stopped=true;
            else ACTIVE.add(result);
            return result;
        }
    }

    private static Vec3 finite(Vec3 position) {
        Objects.requireNonNull(position,"position");
        if(!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z))
            throw new IllegalArgumentException("Emitter positions and offsets must be finite");
        return position;
    }
    private static void clientThread() {
        if(!Minecraft.getInstance().isSameThread())throw new IllegalStateException("Emitter controls must run on Minecraft's client thread");
    }
    private static void syncWorld() {
        var current=Minecraft.getInstance().level;
        if(world!=current) {for(var emitter:ACTIVE)emitter.stopped=true;ACTIVE.clear();RESERVED.clear();world=current;lastTick=Long.MIN_VALUE;}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        syncWorld();var mc=Minecraft.getInstance();
        if(ACTIVE.isEmpty() && RESERVED.isEmpty())return;
        if(mc.level==null || mc.player==null || mc.isPaused())return;
        long now=mc.level.getGameTime();if(now==lastTick)return;lastTick=now;
        int live=RESERVED.expire(now);
        ticking=true;
        try {
            int budget=MAX_PER_TICK;
            // Rotate the first recipient so a busy emitter cannot permanently starve later ones.
            int count=ACTIVE.size(),first=count==0 ? 0 : (int)Math.floorMod(now,count);
            for(int i=0;i<count;i++) {
                var e=ACTIVE.get((first+i)%count);if(e.stopped)continue;
                Vec3 point=e.settings.target.get();
                if(e.stopped)continue;
                if(e.level!=mc.level || point==null) {e.stopped=true;continue;}
                finite(point);
                if(e.paused)continue;
                if(e.age++>=e.settings.duration) {e.stopped=true;continue;}
                point=point.add(e.settings.offset);
                double quality=mc.options.particles().get()==ParticleStatus.MINIMAL ? 0
                    : EmissionClock.distanceScale(point.distanceToSqr(mc.player.position()),e.settings.range,e.settings.distanceScaling);
                if(mc.options.particles().get()==ParticleStatus.DECREASED)quality*=.5;
                int allowance=Math.max(0,Math.min(budget,MAX_LIVE_RESERVATIONS-live))/e.settings.cost;
                int due=e.clock.tick(e.settings.rate,quality,allowance);
                if(due==0)continue;
                try(var scope=ParticleAppearance.forOwner(e.owner)) {
                    for(int n=0;n<due;n++) {
                        Vec3 spawn=point;
                        if(e.settings.spread>0) {
                            var random=mc.level.random;double y=random.nextDouble()*2-1,theta=random.nextDouble()*Math.TAU;
                            double radius=Math.cbrt(random.nextDouble())*e.settings.spread,h=Math.sqrt(1-y*y)*radius;
                            spawn=point.add(Math.cos(theta)*h,y*radius,Math.sin(theta)*h);
                        }
                        int emitted=e.settings.spawn.applyAsInt(spawn);
                        if(emitted>0) {RESERVED.add(now+e.settings.life+1,emitted);live+=emitted;budget-=emitted;e.submitted+=emitted;}
                    }
                }
            }
        } finally {ticking=false;ACTIVE.removeIf(e->e.stopped);}
    }
}
