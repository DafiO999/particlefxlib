package dev.particlefxlib.api.client;

import net.minecraft.client.Camera;
import net.neoforged.bus.api.Event;

/** Client game-bus hook inside the library's soft pass, with shader, scene depth and fog ready.
 * Listeners run on the render thread and must finish their buffers before returning.
 */
public final class ParticleRenderEvent extends Event {
    private final Camera camera;
    private final float partialTick;

    public ParticleRenderEvent(Camera camera, float partialTick) {
        this.camera = camera;
        this.partialTick = partialTick;
    }
    public Camera camera() { return camera; }
    public float partialTick() { return partialTick; }
}
