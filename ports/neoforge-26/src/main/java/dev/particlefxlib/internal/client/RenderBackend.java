package dev.particlefxlib.internal.client;

import net.minecraft.SharedConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public interface RenderBackend {
    RenderBackend INSTANCE = current();

    Camera camera(Minecraft minecraft);
    Screen screen(Minecraft minecraft);
    void setScreen(Minecraft minecraft, Screen screen);
    ParticleRenderType particleGroup();
    void register(RegisterRenderPipelinesEvent event);
    RenderType material(Identifier texture);

    private static RenderBackend current() {
        String version = SharedConstants.getCurrentVersion().id();
        String backend = switch (version) {
            case "26.1", "26.1.1", "26.1.2" -> "RenderBackend261";
            case "26.2" -> "RenderBackend262";
            case "26.3" -> "RenderBackend263";
            default -> throw new IllegalStateException("Unsupported Minecraft version " + version);
        };
        try {
            return Class.forName(RenderBackend.class.getPackageName() + "." + backend)
                .asSubclass(RenderBackend.class).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot initialize ParticleFXLib rendering for " + version, exception);
        }
    }
}
