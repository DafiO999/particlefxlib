package dev.particlefxlib.internal.client.animation;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.animation.OrbMotion;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.PlaybackPolicy;
import dev.particlefxlib.api.client.SoftOrbParticle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Internal scene scheduling and budgets. Access through OrbAnimationEngine. */
public final class OrbPlayback {
    private record Active(UUID scene, Particle particle) {}
    private final Map<UUID, OrbScene> scenes = new LinkedHashMap<>();
    private final ArrayList<Active> active = new ArrayList<>();
    private Object lastLevel;
    private long lastTick = Long.MIN_VALUE;
    private int peak, bursts;
    private double maxAcceleration, maxSpeed;

    public int[] stats() { return new int[]{scenes.size(), active.size(), peak, bursts}; }
    public double[] motionStats() { return new double[]{maxAcceleration, maxSpeed}; }
    boolean contains(UUID id) { return scenes.containsKey(id); }

    void recordMotion(OrbMotion motion) {
        maxAcceleration = Math.max(maxAcceleration, motion.maxAcceleration());
        maxSpeed = Math.max(maxSpeed, motion.maxSpeed());
    }

    public boolean play(OrbEffect effect, UUID id, Vec3 start, Vec3 focus, double strength,
                        long startTick, PlaybackPolicy policy) {
        syncLevel();
        Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(policy, "policy");
        if (!Double.isFinite(strength) || strength <= 0 || strength > 3.5 || startTick < 0
                || start == null || focus == null
                || !Double.isFinite(start.x + start.y + start.z + focus.x + focus.y + focus.z)) {
            throw new IllegalArgumentException("Invalid orb scene");
        }
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || SoftOrbParticle.sprites() == null || disabled()
                || !policy.enabled() || focus.distanceToSqr(mc.player.position()) > 32 * 32
                || startTick > mc.level.getGameTime() + 2 || mc.level.getGameTime() - startTick >= effect.timeline().duration()
                || scenes.containsKey(id) || scenes.size() >= OrbAnimationEngine.MAX_SCENES) return false;

        active.removeIf(p -> !p.particle.isAlive());
        int stride = mc.options.particles().get() == ParticleStatus.DECREASED ? 2 : 1;
        var scene = new OrbScene(effect, id, start, focus, strength, startTick, stride, policy);
        scenes.put(id, scene);
        schedule(scene, (int) Math.max(0, mc.level.getGameTime() - startTick));
        return true;
    }

    public boolean stop(UUID id) {
        syncLevel();
        if (scenes.remove(id) == null) return false;
        removeParticles(id);
        active.removeIf(p -> !p.particle.isAlive());
        return true;
    }

    public void clear() {
        active.forEach(p -> p.particle.remove());
        active.clear();
        scenes.clear();
    }

    private boolean disabled() { return Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL; }

    private void syncLevel() {
        var level = Minecraft.getInstance().level;
        if (lastLevel == level) return;
        clear();
        lastLevel = level;
        peak = bursts = 0;
        maxAcceleration = maxSpeed = 0;
        lastTick = Long.MIN_VALUE;
    }

    private void schedule(OrbScene scene, int age) {
        try(var appearance=dev.particlefxlib.api.style.ParticleAppearance.forOwner(scene.owner)){
        spawnLayers(scene, age);
        playSounds(scene, age);
        if (!scene.burst && age >= scene.effect.timeline().phase("burst").start()) {
            scene.burst = true;
            bursts++;
        }
        peak = Math.max(peak, active.size());
        }
    }

    private void spawnLayers(OrbScene scene, int age) {
        int base = 0;
        for (int layerIndex = 0; layerIndex < scene.effect.layers().size(); layerIndex++) {
            var layer = scene.effect.layers().get(layerIndex);
            int birth = scene.effect.timeline().phase(layer.phase()).start();
            if (!scene.layers.get(layerIndex) && age >= birth) {
                scene.layers.set(layerIndex);
                if (age < birth + layer.life()) {
                    for (int i = 0; i < layer.count(); i += scene.stride) {
                        if (!admit(scene)) break;
                        var particle = new AnimatedOrb(Minecraft.getInstance().level, this, scene, layer, i, base + i, age);
                        if (particle.motion.alive(age)) {
                            Minecraft.getInstance().particleEngine.add(particle);
                            active.add(new Active(scene.id, particle));
                        }
                    }
                }
            }
            base += layer.count();
        }
    }

    private boolean admit(OrbScene scene) {
        return active.size() < OrbAnimationEngine.MAX_ACTIVE && scene.policy.particle(scene.id);
    }

    private void playSounds(OrbScene scene, int age) {
        for (int i = 0; i < scene.effect.sounds().size(); i++) {
            var cue = scene.effect.sounds().get(i);
            int when = scene.effect.timeline().phase(cue.phase()).start() + cue.offset();
            if (scene.sounds.get(i) || age < when) continue;
            scene.sounds.set(i);
            var id = ResourceLocation.tryParse(cue.id());
            if (age - when <= 5 && id != null && BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
                scene.policy.sound(scene.focus, BuiltInRegistries.SOUND_EVENT.get(id), cue.volume(), cue.pitch());
            }
        }
    }

    public void tick() {
        syncLevel();
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || disabled()) {
            clear();
            return;
        }
        active.removeIf(p -> !p.particle.isAlive());
        long tick = mc.level.getGameTime();
        if (tick == lastTick) return;
        lastTick = tick;
        scenes.entrySet().removeIf(entry -> {
            var scene = entry.getValue();
            long age = tick - scene.tick;
            boolean expired = !scene.policy.enabled() || age >= scene.effect.timeline().duration() || age < -2
                || scene.focus.distanceToSqr(mc.player.position()) > 32 * 32;
            if (expired) removeParticles(entry.getKey());
            return expired;
        });
        active.removeIf(p -> !p.particle.isAlive());
        for (var scene : scenes.values()) {
            int age = (int) Math.max(0, tick - scene.tick);
            schedule(scene, age);
            emitTrail(scene, age);
        }
    }

    private void removeParticles(UUID scene) {
        for (var particle : active) if (particle.scene.equals(scene)) particle.particle.remove();
    }

    private void emitTrail(OrbScene scene, int age) {
        try(var appearance=dev.particlefxlib.api.style.ParticleAppearance.forOwner(scene.owner)) {
        var trail = scene.effect.trail();
        var timeline = scene.effect.timeline();
        if (trail == null || age < timeline.phase("gather").end() / 2
                || age >= timeline.phase("burst").start() || age % (trail.cadence() * scene.stride) != 0) return;
        var sources = active.stream().filter(p -> p.scene.equals(scene.id)
            && p.particle instanceof AnimatedOrb orb && orb.motion.layer().role() == trail.source() && orb.isAlive())
            .map(p -> (AnimatedOrb) p.particle).toList();
        if (sources.isEmpty()) return;
        for (int i = 0; i < trail.count(); i++) {
            if (!admit(scene)) break;
            var source = sources.get(Math.floorMod(age + i * 3, sources.size()));
            var velocity = source.motion.velocity().scale(.18);
            var tail = SoftOrbParticle.spawn(scene.world(source.motion.position(), age),
                new Vec3(velocity.x(), velocity.y() + .006, velocity.z()), trail.size(), trail.life(), trail.color());
            if (tail != null) {
                tail.style(trail.style()).curves(trail.curves());
                active.add(new Active(scene.id, tail));
            }
        }
        peak = Math.max(peak, active.size());

        }
}
}
