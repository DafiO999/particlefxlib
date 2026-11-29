package dev.particlefxlib.examples;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.client.Particles;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Four client-side attack visuals using only the bundled Minecraft-style sprites. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT)
public final class SpriteAttacks implements AutoCloseable {
    public enum Attack {
        CINDER_FAN(PixelParticle.CINDER),
        FROST_VOLLEY(PixelParticle.FROST_FLAKE),
        SPORE_BLOOM(PixelParticle.GLOWSPORE),
        RUNE_BREAK(PixelParticle.RUNE_SHARD);

        private final PixelParticle sprite;

        Attack(PixelParticle sprite) {
            this.sprite = sprite;
        }
    }

    private static final Attack[] ATTACKS = Attack.values();
    private static final int SLOT_TICKS = 42;
    private static final int MAX_ACTIVE = 2;
    private static final Set<SpriteAttacks> ACTIVE = new LinkedHashSet<>();
    private static final Vec3 CAST = new Vec3(-3.4, -.46, .1);
    private static final Vec3 HIT = new Vec3(2.05, -.58, .02);
    private static final Vec3 VERTICAL = new Vec3(0, 1, 0);

    private final ClientLevel level;
    private final Vec3 origin;
    private final Vec3 impact;
    private final Vec3 forward;
    private final Vec3 up;
    private final Vec3 depth;
    private final boolean tour;
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(681923);
    private Attack attack;
    private Particles.PixelBuilder sprite;
    private boolean playing;
    private boolean decreased;
    private int attempted;
    private int age;

    private SpriteAttacks(ClientLevel level, Attack attack, boolean tour, Vec3 origin, Vec3 impact, Vec3 forward) {
        this.level = level;
        this.attack = attack;
        this.tour = tour;
        this.origin = origin;
        this.impact = impact;
        this.forward = forward;
        var side = forward.cross(VERTICAL).normalize();
        depth = side.lengthSqr() == 0 ? forward.cross(new Vec3(1, 0, 0)).normalize() : side;
        up = depth.cross(forward);
    }

    /**
     * Plays one attack for 42 ticks from origin to impact in world coordinates.
     * Both positions must be finite and at least 0.0001 blocks apart.
     * Call on the client thread. The returned handle is inactive when the world, distance,
     * particle settings or two-preview limit prevent admission.
     */
    public static SpriteAttacks play(Attack attack, Vec3 origin, Vec3 impact) {
        return start(Objects.requireNonNull(attack, "attack"), false, origin, impact);
    }

    /** Plays all four attacks in order at the same endpoints for 168 ticks. Client thread only. */
    public static SpriteAttacks tour(Vec3 origin, Vec3 impact) {
        return start(ATTACKS[0], true, origin, impact);
    }

    private static SpriteAttacks start(Attack attack, boolean tour, Vec3 origin, Vec3 impact) {
        requireFinite(origin, "origin");
        requireFinite(impact, "impact");
        var direction = impact.subtract(origin);
        double distance = direction.length();
        if (!Double.isFinite(distance) || distance < .0001) {
            throw new IllegalArgumentException("Attack endpoints must be at least 0.0001 blocks apart with finite separation");
        }
        var mc = Minecraft.getInstance();
        var preview = new SpriteAttacks(mc.level, attack, tour, origin, impact, direction.scale(1 / distance));
        if (ACTIVE.size() < MAX_ACTIVE && preview.available(mc)) {
            preview.playing = true;
            ACTIVE.add(preview);
        }
        return preview;
    }

    private static void requireFinite(Vec3 point, String name) {
        Objects.requireNonNull(point, name);
        if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) {
            throw new IllegalArgumentException("Attack " + name + " must be finite");
        }
    }

    private boolean available(Minecraft mc) {
        return level != null && mc.level == level && mc.player != null
            && mc.options.particles().get() != ParticleStatus.MINIMAL
            && mc.player.position().distanceToSqr(origin) <= 32 * 32
            && mc.player.position().distanceToSqr(impact) <= 32 * 32;
    }

    /** True while the attack or tour owns a playback slot. */
    public boolean isPlaying() { return playing; }

    /** Current attack, or the last one played after expiry. */
    public Attack attack() { return attack; }

    /** Cancels this handle and removes its remaining particles. Client thread only. */
    @Override public void close() {
        playing = false;
        ACTIVE.remove(this);
        clearParticles();
    }

    private void clearParticles() {
        particles.forEach(Particle::remove);
        particles.clear();
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        var mc = Minecraft.getInstance();
        for (var preview : List.copyOf(ACTIVE)) {
            if (!preview.available(mc)) preview.close();
            else if (!mc.isPaused()) preview.advance(mc.options.particles().get() == ParticleStatus.DECREASED);
        }
    }

    private void advance(boolean decreased) {
        int slot = age / SLOT_TICKS;
        int frame = age % SLOT_TICKS;
        if (slot == (tour ? ATTACKS.length : 1)) {
            close();
            return;
        }
        if (frame == 0) {
            clearParticles();
            if (tour) attack = ATTACKS[slot];
            sprite = Particles.pixel(attack.sprite);
            attempted = 0;
        }
        this.decreased = decreased;
        switch (attack) {
            case CINDER_FAN -> cinder(frame);
            case FROST_VOLLEY -> frost(frame);
            case SPORE_BLOOM -> spore(frame);
            case RUNE_BREAK -> rune(frame);
        }
        age++;
    }

    private void cinder(int t) {
        if (t < 4) {
            for (int i = 0; i < 4; i++) {
                double a = i*Math.TAU/4 + t*.62;
                emit(CAST.add(Math.cos(a)*.27,Math.sin(a)*.32,0),new Vec3(.014,.025,.001),.16f,11);
            }
        }
        if (t >= 3 && t <= 15) {
            double u = (t-3)/12.0;
            for (int lane = -1; lane <= 1; lane++) {
                double lift = Math.sin(u*Math.PI)*(.91+.42*lane);
                var point = CAST.lerp(HIT,u).add(0,lift+lane*.25*u, lane*.24*u);
                emit(point,new Vec3(.035, -.018+lane*.006, 0),lane==0 ? .37f : .25f,9);
                emit(point.add(-.18,.06,0),velocity(.045),.12f,14);
            }
        }
        if (t==15) burst(HIT,25,.115,.052,.16f,19);
        if (t==21) burst(HIT.add(0,.22,0),9,.055,.035,.12f,16);
    }

    private void frost(int t) {
        for (int lane = 0; lane < 3; lane++) {
            int p = t-lane*3;
            Vec3 source = CAST.add(-.16*lane,1.42-.57*lane, -.18+.20*lane);
            Vec3 target = HIT.add(.04*lane,.26-.23*lane,.03);
            if (p>=0 && p<=12) {
                double u=p/12.0;
                var point = source.lerp(target,u).add(0,Math.sin(u*Math.PI)*(.32+.12*lane),0);
                emit(point,new Vec3(.035,-.024,0),lane==0 ? .39f : .30f,8);
                emit(point.add(-.20,.10,-.09),velocity(.043),.13f,13);
            }
            if (p==12) burst(target,12,.098,.015,.175f,23);
        }
        if (t >= 19 && t <= 22) {
            for (int i=0;i<5;i++) {
                double x = (i-2)*.28;
                emit(HIT.add(x,-.68+Math.abs(x)*.14,.12),new Vec3(.01*x,.07-.012*i,0),.19f,19);
            }
        }
    }

    private void spore(int t) {
        if (t <= 12) {
            double u=t/12.0;
            var point=CAST.lerp(HIT,u).add(0,Math.sin(u*Math.PI)*.57,0);
            emit(point,new Vec3(.034,.004,0),.40f,11);
            for(int i=0;i<3;i++) {
                double angle = t*.68+i*Math.TAU/3;
                emit(point.add(-.14,Math.sin(angle)*.27,Math.cos(angle)*.39),velocity(.036),.12f,14);
            }
        }
        if(t==12) burst(HIT,22,.078,.009,.19f,24);
        if(t>=13 && t<=26 && t%2==1) {
            double p=(t-13)/13.0;
            double radius=.29+1.86*p;
            for(int i=0;i<7;i++) {
                double angle=i*Math.TAU/7+t*.24;
                Vec3 offset=new Vec3(Math.cos(angle)*radius,Math.sin(angle)*radius*.60+.24,Math.sin(angle)*radius*.49);
                emit(HIT.add(offset),offset.normalize().scale(.044),.20f-.05f*(float)p,12);
            }
        }
    }

    private void rune(int t) {
        if (t < 4) {
            for (int i=0;i<4;i++) {
                double a = i*Math.TAU/4+t*.7;
                emit(CAST.add(Math.cos(a)*.34,1.33+Math.sin(a)*.32,0),velocity(.05),.162f,12);
            }
        }
        if (t>=3 && t<=13) {
            double u=(t-3)/10.0;
            var point=CAST.add(0,1.55,0).lerp(HIT,u).add(0,Math.sin(u*Math.PI)*.31,0);
            emit(point,new Vec3(.044,-.018,0),.43f,10);
            for (int i=0;i<3;i++) {
                double k=i-1;
                emit(point.add(-.18*k,.20*k,.12*k),new Vec3(.014,.024*k,0),.22f,13);
            }
        }
        if (t==13) burst(HIT,26,.143,.032,.21f,19);
        if(t>=13 && t<=20) {
            double u=(t-13)/7.0;
            var point=HIT.add(1.16*u,1.18*u+.42*Math.sin(Math.PI*u),.12*u);
            emit(point,new Vec3(.038,.02,0),.33f,12);
            emit(HIT.add(-1.17*u,-.43*u,-.08),new Vec3(-.032,.008,0),.22f,10);
        }
    }

    private void burst(Vec3 at,int count,double speed,double lift,float size,int life) {
        for(int i=0;i<count;i++) {
            double a=i*2.39996323;
            double r=speed*(.44+.56*random.nextDouble());
            var motion=new Vec3(Math.cos(a)*r,Math.sin(a)*r+lift,(random.nextDouble()-.5)*r*1.12);
            emit(at,motion,size*(.66f+.62f*random.nextFloat()),life);
        }
    }

    private Vec3 velocity(double value) {
        return new Vec3(random.nextDouble()-.5,random.nextDouble()-.5,random.nextDouble()-.5).scale(value);
    }

    private void emit(Vec3 point, Vec3 motion, float size, int life) {
        if (decreased && (attempted++ & 1) != 0) return;
        double progress = (point.x - CAST.x) / (HIT.x - CAST.x);
        Vec3 center = origin.lerp(impact, progress);
        Vec3 reference = CAST.lerp(HIT, progress);
        Vec3 position = center.add(up.scale(point.y - reference.y)).add(depth.scale(point.z - reference.z));
        Vec3 velocity = forward.scale(motion.x).add(up.scale(motion.y)).add(depth.scale(motion.z));
        var particle = sprite.size(size).velocity(velocity).life(life).spawn(position);
        if (particle != null) particles.add(particle);
    }
}
