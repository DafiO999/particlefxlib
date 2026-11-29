package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.TrailStyle;
import dev.particlefxlib.internal.client.PixelSpriteParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/** Side-by-side view of the six authored materials and four original atlas sprites. */
final class PixelizationExperiment {
    private static final OrbStyle[] MATERIALS = {
        OrbStyle.DEFAULT, OrbStyle.GLOW, OrbStyle.RING, OrbStyle.SPARK, OrbStyle.MIST, OrbStyle.MOTE
    };
    private static final PixelParticle[] SPRITES = PixelParticle.values();

    static void tick(int frame, Minecraft mc, Vec3 center) {
        if (frame == 0) {
            AppearanceMenuQa.check(mc);
            // Stress the fixed render path with old engine and builder settings.
            ParticleAppearance.setPixelization(4);
            ParticleAppearance.setBlur(4);
            Vec3 row = center.add(0, -.95, 6);
            for (int i = 0; i < MATERIALS.length; i++) {
                var anchor = row.add(-1.92 + i % 3 * .68, .60 - i / 3 * 1.10, 0);
                var style = MATERIALS[i].withTrail(TrailStyle.NONE).withBlur(.25f).withPixelization(0);
                var orb = Particles.orb(style).color(0xFFFFFF).size(.46f).life(32)
                    .velocity(new Vec3(.002 * (i % 3 - 1), i == 4 ? .012 : -.002, 0)).spawn(anchor);
                require(orb != null, "Material spawn failed");
            }
            for (int i = 0; i < SPRITES.length; i++) {
                var anchor = row.add(.71 + i % 2 * .86, .55 - i / 2 * 1.12, 0);
                require(Particles.pixel(SPRITES[i]).size(.46f).spawn(anchor) != null, "Reference sprite spawn failed");
            }
        }
        if (frame == 8) {
            require(live(mc) == MATERIALS.length + SPRITES.length, "Missing comparison particles");
            Screenshot.grab(mc.gameDirectory, "particle-art-side-by-side.png", mc.getMainRenderTarget(), message ->
                LogUtils.getLogger().info("PARTICLE ART QA screenshot: {}", message.getString()));
        }
        if (frame == 50) {
            require(live(mc) == 0, "Comparison particles failed to expire");
            ParticleAppearance.setPixelization(0);
            ParticleAppearance.setBlur(1);
            LogUtils.getLogger().info("PARTICLE ART QA PASS: six authored materials and four atlas sprites, fixed menu, legacy inputs and finite expiry");
            mc.stop();
        }
    }

    private static int live(Minecraft mc) {
        int[] count = {0};
        mc.particleEngine.iterateParticles(particle -> {
            if (particle.isAlive() && (particle instanceof SoftOrbParticle || particle instanceof PixelSpriteParticle)) count[0]++;
        });
        return count[0];
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("PARTICLE ART QA FAIL: " + message);
    }
}
