package dev.particlefxlib.qa;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.logging.LogUtils;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.api.client.*;
import dev.particlefxlib.api.style.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Opt-in three-row comparison: softer, original, sharper; never included in release JARs. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT)
public final class SharpnessClientQa {
    private static final float[] FACTORS = {.5f, 1, 3};
    private static final OrbStyle[] STYLES = {OrbStyle.DEFAULT, OrbStyle.GLOW, OrbStyle.RING, OrbStyle.SPARK, OrbStyle.MIST};
    private static final int[] COLORS = {0xFFCC77, 0x77DDFF, 0xBB99FF, 0xFF99BB, 0x85CFC9};
    private static final List<SoftOrbParticle> particles = new ArrayList<>();
    private static int frame;
    private static boolean softGlobalChecked, castingGlobalChecked;

    static void tick(int tick, Minecraft mc) {
        // Let the teleported platform finish rebuilding its terrain meshes before the comparison.
        frame = tick - 100;
        if (frame < 1) return;
        if (frame == 1) ParticleAppearance.setSharpness(1);
        if (frame == 10) {
            for (int row = 0; row < FACTORS.length; row++) {
                double y = 124.2 - row * 1.3;
                for (int column = 0; column < STYLES.length; column++) {
                    var particle = Particles.orb(STYLES[column].withTrail(TrailStyle.NONE)).sharpness(FACTORS[row])
                        .size(column == 4 ? .55f : .38f).color(COLORS[column]).life(100)
                        .spawn(new Vec3(-5.5 + column * 2, y, .5));
                    require(particle != null, "Gallery particle rejected");
                    particles.add(particle);
                }
                var wake = new MovingOrb(mc, y, FACTORS[row]);
                mc.particleEngine.add(wake);
                particles.add(wake);
            }
        }
        if (frame == 60) {
            require(particles.stream().allMatch(p -> p.isAlive()), "Gallery expired before capture");
            require(particles.stream().anyMatch(SoftOrbParticle::qaTrailRendered), "Styled wake did not render");
            Screenshot.grab(mc.gameDirectory, "particle-sharpness-gallery.png", mc.getMainRenderTarget(), message -> {});
        }
        if (frame == 75) {
            ParticleAppearance.setSharpness(2);
            require(OrbAnimationEngine.play(OrbEffects.burst(0x85FFE6).withSharpness(2), new Vec3(.5, 122, -2)),
                "Sharpened effect rejected");
        }
        if (frame == 85) {
            require(softGlobalChecked && castingGlobalChecked, "Global sharpness did not reach both material shaders");
            ParticleAppearance.setSharpness(1);
        }
        if (frame == 130) {
            require(particles.stream().noneMatch(SoftOrbParticle::isAlive), "Sharpness changed particle lifetime");
            require(OrbAnimationEngine.qaStats()[0] == 0 && OrbAnimationEngine.qaStats()[1] == 0,
                "Sharpened effect failed to expire");
            require(ParticleAppearance.sharpness() == 1, "Original engine setting was not restored");
            LogUtils.getLogger().info("PARTICLE SHARPNESS QA PASS: .5/1/3 profiles, all five shapes, particle wakes, casting materials, paths, live engine multiplier, effect/particle expiry");
            mc.stop();
        }
    }

    @SubscribeEvent public static void render(ParticleRenderEvent event) {
        if (frame < 10 || frame > 110 || !System.getProperty("particlefxlib.qa.scene", "").equals("sharpness")) return;
        var mc = Minecraft.getInstance();
        var eye = event.camera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        for (int row = 0; row < FACTORS.length; row++) {
            double y = 124.2 - row * 1.3;
            var poses = new PoseStack();
            poses.translate(6.2 - eye.x, y - eye.y, .5 - eye.z);
            poses.mulPose(event.camera().rotation());
            CastingOrbMaterial.draw(poses.last(), buffers, .25f, 0xFFD099, 17, OrbStyle.DEFAULT.withSharpness(FACTORS[row]));
            poses.translate(.65, 0, 0);
            CastingOrbMaterial.draw(poses.last(), buffers, .25f, 0xFFAACC, 17, OrbStyle.RING.withSharpness(FACTORS[row]));
        }
        buffers.endBatch();
        // Entity render types clear their depth state; restore it for the library's soft pass.
        RenderSystem.enableDepthTest();
        if (frame > 75 && frame < 85) {
            castingGlobalChecked |= RenderSystem.getShader().getUniform("Sharpness").getFloatBuffer().get(0) == 2;
        }
        var vertices = SoftOrbParticle.RENDER_TYPE.begin(Tesselator.getInstance(), mc.getTextureManager());
        for (int row = 0; row < FACTORS.length; row++) {
            double y = 123.75 - row * 1.3;
            SoftSpellPaths.path(vertices, eye, List.of(new Vec3(5.8, y, .5), new Vec3(6.1, y, .5),
                new Vec3(6.4, y, .5), new Vec3(6.7, y, .5), new Vec3(7, y, .5)), .12f, 0xCCAAFF, .8f, false, FACTORS[row]);
        }
        var mesh = vertices.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        if (frame > 75 && frame < 85) {
            softGlobalChecked |= RenderSystem.getShader().getUniform("Sharpness").getFloatBuffer().get(0) == 2;
        }
    }

    private static final class MovingOrb extends SoftOrbParticle {
        private final double centerY;
        MovingOrb(Minecraft mc, double y, float sharpness) {
            super(mc.level, 5, y, .5, 0, 0, 0, sprites());
            centerY = y;
            quadSize = .22f;
            lifetime = 100;
            style(OrbStyle.GLOW.withTrail(TrailStyle.RIBBON).withSharpness(sharpness));
            setColor(.6f, .85f, 1);
        }
        @Override public void tick() {
            super.tick();
            setPos(4.5 + .5 * Math.cos(age * .17), centerY + .2 * Math.sin(age * .17), .5);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("PARTICLE SHARPNESS QA FAIL: " + message);
    }

    private SharpnessClientQa() {}
}
