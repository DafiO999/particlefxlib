package dev.particlefxlib.internal.client.animation;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.animation.OrbMotion;
import dev.particlefxlib.api.client.SoftOrbParticle;
import net.minecraft.client.multiplayer.ClientLevel;

/** Adapts the Java-only simulation to Minecraft's particle lifecycle. */
final class AnimatedOrb extends SoftOrbParticle {
    final OrbMotion motion;
    private final OrbScene scene;
    private final OrbPlayback playback;

    AnimatedOrb(ClientLevel level, OrbPlayback playback, OrbScene scene, OrbEffect.Layer layer,
                int index, int globalIndex, int currentAge) {
        super(level, scene.start.x, scene.start.y, scene.start.z, 0, 0, 0, SoftOrbParticle.sprites());
        this.scene = scene;
        this.playback = playback;
        style(layer.style());
        curves(layer.curves());
        motion = new OrbMotion(scene.effect, layer, index, globalIndex, scene.id.hashCode(), scene.strength);
        lifetime = scene.effect.timeline().duration();
        motion.advanceTo(currentAge);
        update(currentAge);
        xo = x; yo = y; zo = z;
    }

    private void update(int time) {
        var point = scene.world(motion.position(), time);
        setPos(point.x, point.y, point.z);
        var appearance = motion.appearance(time);
        quadSize = motion.layer().size() * appearance.scale();
        alpha = appearance.alpha();
        int rgb = motion.layer().color(), pearl = 0xFFF0DE;
        float mix = appearance.pearl();
        setColor(((rgb >> 16 & 255) * (1 - mix) + (pearl >> 16 & 255) * mix) / 255f,
            ((rgb >> 8 & 255) * (1 - mix) + (pearl >> 8 & 255) * mix) / 255f,
            ((rgb & 255) * (1 - mix) + (pearl & 255) * mix) / 255f);
        playback.recordMotion(motion);
    }

    @Override public void tick() {
        xo = x; yo = y; zo = z;
        age++;
        int time = (int) Math.max(0, level.getGameTime() - scene.tick);
        if (!playback.contains(scene.id) || !motion.alive(time)) {
            remove();
            return;
        }
        motion.advanceTo(time);
        update(time);
    }

    @Override protected float curveProgress(float partialTick) {
        int birth=scene.effect.timeline().phase(motion.layer().phase()).start();
        int duration=Math.max(1,Math.min(motion.layer().life(),scene.effect.timeline().duration()-birth));
        return Math.clamp((level.getGameTime()-scene.tick-birth-1+partialTick)/duration,0,1);
    }
}
