package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.internal.client.RenderBackend;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Native particle lifecycle with custom translucent geometry for orb heads, wakes and paths. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT)
public final class SoftOrbRender {
    private static int passes;
    public static int qaPasses() { return passes; }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        RenderBackend.INSTANCE.register(event);
        CastingOrbMaterial.registerMaterials();
    }

    @SubscribeEvent
    public static void registerGroups(RegisterParticleGroupsEvent event) {
        event.register(SoftOrbParticle.RENDER_TYPE, OrbGroup::new);
    }

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !SoftOrbParticle.ready()) return;
        var frame = new ParticleRenderEvent(RenderBackend.INSTANCE.camera(mc),
            mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), event.getSubmitNodeCollector());
        NeoForge.EVENT_BUS.post(frame);
        CastingOrbTrails.render(frame);
        passes++;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        CastingOrbTrails.tick();
    }

    private static final class OrbGroup extends ParticleGroup<SoftOrbParticle> {
        OrbGroup(ParticleEngine engine) { super(engine); }

        @Override public void tickParticles() {
            super.tickParticles();
            for (var orb : particles) if (orb.isAlive()) orb.recordMotion();
        }

        @Override public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
            var visible = particles.stream().filter(orb -> orb.isAlive() && frustum.isVisible(orb.getBoundingBox())).toList();
            return (collector, state) -> {
                if (visible.isEmpty()) return;
                collector.submitCustomGeometry(new PoseStack(), CastingOrbMaterial.type(false), (pose, vertices) -> {
                    for (var orb : visible) orb.render(vertices, camera, partialTick);
                });
            };
        }
    }

    private SoftOrbRender() {}
}
