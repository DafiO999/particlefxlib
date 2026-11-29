package dev.particlefxlib.qa;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.SoftOrbRender;
import dev.particlefxlib.api.client.SoftSpellPaths;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.UUID;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Opt-in standalone smoke test and material gallery, excluded from published artifacts. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT)
public final class LibraryClientQa {
    private static boolean booted, created, started;
    private static boolean artShadersChecked;
    private static volatile boolean ready;
    private static int tick;
    private static SoftOrbParticle mistProbe;

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("particlefxlib.qa")) return;
        var mc = Minecraft.getInstance();
        if (System.getProperty("particlefxlib.qa.scene", "").equals("art-shaders")) {
            if (!artShadersChecked && mc.level!=null && SoftOrbParticle.ready()) {
                ShaderOptimizationQa.run(mc);
                artShadersChecked=true;
            }
            return;
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof AccessibilityOnboardingScreen screen) {
            screen.children().stream().filter(widget -> widget instanceof Button button
                && button.getMessage().getString().equals(Component.translatable("gui.continue").getString()))
                .map(widget -> (Button) widget).findFirst().orElseThrow().onPress();
        }
        if (!booted && mc.screen instanceof TitleScreen) {
            booted = true;
            CreateWorldScreen.openFresh(mc, mc.screen);
        }
        if (!created && mc.screen instanceof CreateWorldScreen screen) {
            created = true;
            screen.getUiState().setName("ParticleFXLib QA");
            screen.getUiState().setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            screen.getUiState().setAllowCommands(true);
            screen.children().stream().filter(widget -> widget instanceof Button button
                && button.getMessage().getString().equals(Component.translatable("selectWorld.create").getString()))
                .map(widget -> (Button) widget).findFirst().orElseThrow().onPress();
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (!started) {
            started = true;
            mc.getSingleplayerServer().execute(() -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                level.setDayTime(12500);
                level.setWeatherParameters(6000, 0, false, false);
                for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 120, z), Blocks.STONE_BRICKS.defaultBlockState());
                    for (int y = 121; y < 130; y++) level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(.5, 121, 7.5);
                ready = true;
            });
        }
        if (!ready || mc.player.distanceToSqr(.5, 121, 7.5) > .25) return;
        if (mc.screen != null && !(mc.screen instanceof dev.particlefxlib.examples.ShowcaseDebugMenu)) return;
        int frame = ++tick;
        mc.player.setYRot(180);
        mc.player.setXRot(0);
        if (frame == 1) {
            mc.options.hideGui = true;
            mc.options.bobView().set(false);
            mc.options.fov().set(70);
            mc.options.graphicsMode().set(GraphicsStatus.FANCY);
            mc.options.particles().set(ParticleStatus.ALL);
            mc.options.cloudStatus().set(CloudStatus.FANCY);
            mc.options.renderDistance().set(4);
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
        }
        if (System.getProperty("particlefxlib.qa.scene", "materials").equals("mist")) {
            mist(frame, mc);
            return;
        }
        if (System.getProperty("particlefxlib.qa.scene", "materials").equals("mist-options")
                || System.getProperty("particlefxlib.qa.scene", "materials").equals("optimization")) {
            MistOptionsClientQa.tick(frame,mc);
            return;
        }
        if (System.getProperty("particlefxlib.qa.scene", "materials").equals("sharpness")) {
            if (frame==30) {
                ShaderOptimizationQa.run(mc);
                mc.stop();
            }
            return;
        }
        if (System.getProperty("particlefxlib.qa.scene", "materials").equals("commands")) {
            CommandClientQa.tick(frame, mc);
            return;
        }
        if (frame == 10) {
            OrbStyle[] styles = {OrbStyle.DEFAULT, OrbStyle.GLOW, OrbStyle.RING, OrbStyle.SPARK};
            TrailStyle[] trails = {TrailStyle.DEFAULT, TrailStyle.WISP, TrailStyle.NONE, TrailStyle.RIBBON};
            int[] colors = {0xFFCC77, 0x77DDFF, 0xBB99FF, 0xFF99BB};
            for (int i = 0; i < styles.length; i++) {
                double x = -2.5 + i * 2;
                require(Particles.orb(styles[i]).size(.45f).color(colors[i]).life(110)
                    .spawn(new Vec3(x, 124.1, .5)) != null, "Material spawn failed");
                mc.particleEngine.add(new CurvedOrb(mc, x, colors[i], styles[i].withTrail(trails[i])));
            }
        }
        if (frame == 25) require(OrbAnimationEngine.play(OrbEffects.vortex(0x85FFE6),
            new Vec3(.5, 120.5, -1.5)), "Standalone preset rejected");
        if (frame == 70) Screenshot.grab(mc.gameDirectory, "particle-library-gallery.png",
            mc.getMainRenderTarget(), message -> {});
        if (frame == 150) {
            if(System.getProperty("particlefxlib.qa.scene","").equals("trail-optimization"))TrailOptimizationQa.run();
            require(OrbAnimationEngine.qaStats()[0] == 0, "Preset failed to expire");
            require(SoftSpellPaths.qaTrailDraws() > 0, "Configured wakes never rendered");
            require(OrbAnimationEngine.play(OrbEffects.burst(0xFFAA77), new Vec3(.5, 123, 0)), "Burst rejected");
        }
        if (frame == 185) {
            require(OrbAnimationEngine.qaStats()[0] == 0, "Burst failed to expire");
            mc.options.particles().set(ParticleStatus.DECREASED);
            require(Particles.orb(OrbStyle.SPARK).burst(new Vec3(.5, 123, 0), 13, .1) == 7, "Reduced density failed");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(Particles.orb().spawn(new Vec3(.5, 123, 0)) == null, "Minimal admitted a particle");
            mc.options.particles().set(ParticleStatus.ALL);
            var id = UUID.randomUUID();
            var point = new Vec3(.5, 123, 0);
            var preset = OrbEffects.orbit(0xFFFFFF);
            require(OrbAnimationEngine.play(preset, id, point, point, 1, mc.level.getGameTime()), "Scene rejected");
            require(!OrbAnimationEngine.play(preset, id, point, point, 1, mc.level.getGameTime()), "Duplicate scene admitted");
            require(OrbAnimationEngine.stop(id) && !OrbAnimationEngine.stop(id), "Cancellation failed");
            require(OrbAnimationEngine.qaStats()[0] == 0 && OrbAnimationEngine.qaStats()[1] == 0, "Cancellation retained particles");
            LogUtils.getLogger().info("PARTICLE LIBRARY QA PASS: standalone materials, custom trails, presets, expiry, Reduced/Minimal density and scene cancellation");
            mc.stop();
        }
    }

    private static void mist(int frame, Minecraft mc) {
        var center = new Vec3(.5, 123, .5);
        if (frame == 10) {
            mistProbe = Particles.mist().color(0x83CFEC).size(.7f).life(70).spawn(center);
            require(mistProbe != null, "Mist provider unavailable");
            try {
                Particles.mist().size(1.51f);
                throw new IllegalStateException("Oversized mist admitted");
            } catch (IllegalArgumentException expected) { }
        }
        if (frame >= 12 && frame <= 60 && frame % 4 == 0) {
            require(Particles.mist().color(0xB9A1E8).size(.42f).life(65)
                .velocity(new Vec3(0, .04, 0)).spawn(new Vec3(-2.7, 122, .5)) != null, "Fume spawn failed");
        }
        if (frame == 25) require(Particles.mist().color(0x72D6CC).size(.7f).life(75)
            .cloud(center, 14, .65) == 14, "Cloud submission failed");
        if (frame == 35) require(Particles.mist().color(0xE9A1BD).size(.48f).life(65)
            .burst(new Vec3(3.5, 123, .5), 16, .065) == 16, "Mist splash failed");
        if (frame == 65) {
            require(SoftOrbRender.qaPasses() > 0 && !mistProbe.qaTrailRendered(), "Mist must use shared rendering without wakes");
            Screenshot.grab(mc.gameDirectory, "particle-mist-gallery.png", mc.getMainRenderTarget(), message -> {});
        }
        if (frame == 70) {
            mc.options.particles().set(ParticleStatus.DECREASED);
            require(Particles.mist().life(8).cloud(center, 13, .5) == 7, "Reduced cloud density failed");
            require(Particles.mist().life(8).burst(center, 13, .03) == 7, "Reduced mist splash failed");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(Particles.mist().cloud(center) == 0 && Particles.mist().spawn(center) == null
                && Particles.mist().burst(center, 12, .03) == 0, "Minimal admitted mist");
            mc.options.particles().set(ParticleStatus.ALL);
            require(Particles.mist().cloud(mc.player.position().add(100, 0, 0)) == 0, "Distant cloud admitted");
            for (int i = 0; i < 12; i++) Particles.mist().size(.1f).opacity(0).life(6).cloud(center, 32, 1);
        }
        if (frame == 73) {
            int count = nativeOrbs(mc);
            require(count > 0 && count <= 256, "Mist exceeded the shared native particle budget: " + count);
            LogUtils.getLogger().info("MIST QA: shared native cap held at {} particles after overload", count);
        }
        if (frame == 145) {
            require(!mistProbe.isAlive() && nativeOrbs(mc) == 0, "Mist failed to expire");
            LogUtils.getLogger().info("PARTICLE MIST QA PASS: cloud, rising fumes, splash, shared renderer/cap, expiry, Reduced/Minimal and distance culling");
            mc.stop();
        }
    }

    private static int nativeOrbs(Minecraft mc) {
        int[] count = {0};
        mc.particleEngine.iterateParticles(p -> { if (p instanceof SoftOrbParticle && p.isAlive()) count[0]++; });
        return count[0];
    }

    private static final class CurvedOrb extends SoftOrbParticle {
        private final double centerX;
        CurvedOrb(Minecraft mc, double x, int color, OrbStyle style) {
            super(mc.level, x + .5, 122.7, .5, 0, 0, 0, sprites());
            centerX = x;
            quadSize = .28f;
            lifetime = 110;
            style(style);
            setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        }
        @Override public void tick() {
            super.tick();
            setPos(centerX + .5 * Math.cos(age * .17), 122.7 + .35 * Math.sin(age * .17), .5);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("PARTICLE LIBRARY QA FAIL: " + message);
    }
    private LibraryClientQa() {}
}
