package dev.particlefxlib.qa;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.particlefxlib.api.client.CastingOrbMaterial;
import dev.particlefxlib.api.client.MagicLines;
import dev.particlefxlib.api.client.ParticleRenderEvent;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.SoftOrbRender;
import dev.particlefxlib.api.client.SoftSpellPaths;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Exercises the public render submission and native particles using only the distributed JAR. */
@EventBusSubscriber(modid = "particlefxlib_smoke", value = Dist.CLIENT)
public final class CompatibilitySmoke {
    private static int frames;
    private static int ticks;
    private static boolean submitted;
    private static SoftOrbParticle orb;
    private static MagicLines lines;
    private static Vec3 center;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        if (game.level == null || game.player == null || game.isPaused()) return;
        if (++ticks % 180 == 30) {
            center = game.player.getEyePosition().add(game.player.getLookAngle().scale(7));
            orb = Particles.orb(OrbStyle.GLOW).color(0xFFA65E).size(.28f).life(220)
                .trail(TrailStyle.RIBBON).velocity(0, .025, 0).spawn(center.add(-1, 0, 0));
            lines = Particles.magicLines().referenceVortex().life(240).spawn(center);
            if (orb == null || !lines.isPlaying()) throw new IllegalStateException("ParticleFXLib smoke spawn failed");
        }
        if (ticks == 65) {
            if (!submitted || frames == 0 || !orb.qaTrailRendered() || SoftOrbRender.qaPasses() == 0) {
                throw new IllegalStateException("ParticleFXLib smoke did not draw its particle, trail and submitted geometry");
            }
            System.out.println("PARTICLEFXLIB_26_SMOKE_PASS");
        }
    }

    @SubscribeEvent
    public static void render(ParticleRenderEvent event) {
        if (center == null) return;
        frames++;
        Vec3 eye = event.camera().position();
        var poses = new PoseStack();
        var orbPosition = center.subtract(eye).add(0, -1.1, 0);
        poses.translate(orbPosition.x, orbPosition.y, orbPosition.z);
        poses.last().pose().rotate(event.camera().rotation());
        CastingOrbMaterial.draw(poses.last(), event.collector(), .3f, 0xFFCB75, 1, true);
        event.submit(vertices -> {
            SoftSpellPaths.surface(vertices, eye, List.of(center.add(-1, -.7, 0), center.add(0, -.3, 0),
                center.add(1, -.7, 0)), .16f, 0x9CE5FF, .7f);
            submitted = true;
        });
    }

    private CompatibilitySmoke() {}
}
