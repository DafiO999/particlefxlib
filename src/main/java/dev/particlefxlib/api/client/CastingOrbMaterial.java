package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.internal.render.AppearanceData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** One shared, soft flowing surface for tracked projectiles, independent of particle settings. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CastingOrbMaterial {
    private static ShaderInstance shader;
    public static final ResourceLocation SOFT = ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"textures/particle/soft_orb.png");
    public static final ResourceLocation AIR = ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"textures/particle/air_orb.png");
    private static final RenderType SOFT_TYPE = material("soft", SOFT);
    private static final RenderType AIR_TYPE = material("air", AIR);

    private static RenderType material(String name, ResourceLocation texture) {
        return RenderType.create("particlefxlib_casting_orb_"+name,DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,1536,true,true,
            RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(() -> shader))
                .setTextureState(new RenderStateShard.TextureStateShard(texture,false,false))
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE).createCompositeState(true));
    }
    @SubscribeEvent public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID,"casting_orb"),DefaultVertexFormat.NEW_ENTITY),loaded -> shader=loaded);
    }
    public static boolean ready() { return shader != null; }

    public static void draw(PoseStack.Pose pose, MultiBufferSource buffers, float size, int color, int entityId, boolean air) {
        draw(pose, buffers, size, color, entityId, air, OrbStyle.DEFAULT);
    }

    public static void draw(PoseStack.Pose pose, MultiBufferSource buffers, float size, int color, int entityId, OrbStyle style) {
        draw(pose, buffers, size, color, entityId, false, style);
    }

    public static void draw(PoseStack.Pose pose, MultiBufferSource buffers, float size, int color, int entityId,
                            boolean air, OrbStyle style) {
        java.util.Objects.requireNonNull(style, "style");
        if (shader != null) {
            shader.getUniform("Sharpness").set(ParticleAppearance.sharpness());
            shader.getUniform("Pixelization").set(ParticleAppearance.pixelization());
        }
        var vertices=buffers.getBuffer(air ? AIR_TYPE : SOFT_TYPE);
        int seed=Math.floorMod(entityId*1597,4096);
        int metadata=AppearanceData.pack(seed,255+style.shape().code()*256,AppearanceData.sharpnessCode(style.sharpness()));
        float pixelOffset=AppearanceData.pixelizationOffset(style.pixelization());
        for (int corner=0;corner<4;corner++) {
            float x=corner==0||corner==3 ? -size : size, y=corner<2 ? -size : size;
            vertices.addVertex(pose,x,y,0).setColor(color>>16&255,color>>8&255,color&255,Math.round(style.opacity()*255))
                .setUv(pixelOffset+(corner==0||corner==3 ? 0 : 1),corner<2 ? 1 : 0)
                .setOverlay(metadata).setLight(0xF000F0).setNormal(pose,0,0,1);
        }
    }
    private CastingOrbMaterial() {}
}
