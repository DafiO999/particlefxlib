package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.style.ParticleAppearance;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.neoforged.bus.api.Event;

/** Submit camera-relative geometry to ParticleFXLib's depth-tested translucent world pass. */
public final class ParticleRenderEvent extends Event {
    private final Camera camera;
    private final float partialTick;
    private final SubmitNodeCollector collector;

    ParticleRenderEvent(Camera camera, float partialTick, SubmitNodeCollector collector) {
        this.camera = camera;
        this.partialTick = partialTick;
        this.collector = collector;
    }

    public Camera camera() { return camera; }
    public float partialTick() { return partialTick; }
    public SubmitNodeCollector collector() { return collector; }

    /**
     * Queues quads in the soft-orb vertex format (position, UV, color, packed light).
     * The callback runs when Minecraft prepares the world geometry for this frame.
     * The vertex consumer is valid only during the callback.
     */
    public void submit(Consumer<VertexConsumer> render) {
        Objects.requireNonNull(render, "render");
        var owner = ParticleAppearance.owner();
        collector.submitCustomGeometry(new PoseStack(), CastingOrbMaterial.type(false), (pose, vertices) -> {
            try (var appearance = ParticleAppearance.forOwner(owner)) {
                render.accept(vertices);
            }
        });
    }
}
