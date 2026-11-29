package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.internal.client.RenderBackend;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import java.util.Objects;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/** Soft flowing surface for tracked projectiles, independent of particle settings. */
public final class CastingOrbMaterial {
    public static final Identifier SOFT = Identifier.fromNamespaceAndPath("particlefxlib", "textures/particle/soft_orb.png");
    public static final Identifier AIR = Identifier.fromNamespaceAndPath("particlefxlib", "textures/particle/air_orb.png");
    private static final Identifier MATERIAL_SHEET = Identifier.fromNamespaceAndPath("particlefxlib", "textures/particle/materials.png");
    private static RenderType type;

    static void registerMaterials() {
        type = RenderBackend.INSTANCE.material(MATERIAL_SHEET);
    }

    static RenderType type(boolean air) { return type; }
    public static boolean ready() { return type != null; }

    public static void draw(PoseStack.Pose pose, SubmitNodeCollector collector, float size, int color, int entityId, boolean air) {
        draw(pose, collector, size, color, entityId, air, air ? OrbStyle.SPARK : OrbStyle.DEFAULT);
    }

    public static void draw(PoseStack.Pose pose, SubmitNodeCollector collector, float size, int color, int entityId, OrbStyle style) {
        draw(pose, collector, size, color, entityId, false, style);
    }

    public static void draw(PoseStack.Pose pose, SubmitNodeCollector collector, float size, int color, int entityId,
                            boolean air, OrbStyle style) {
        Objects.requireNonNull(style, "style");
        var poses = new PoseStack();
        poses.last().set(pose);
        int seed = Math.floorMod(entityId * 1597, 4096);
        int material = 16384 + style.shape().code() * 256 + 191;
        int metadata = AppearanceData.pack(seed, material, AppearanceData.sharpnessCode(style.sharpness()));
        float pixelOffset = AppearanceData.pixelizationOffset(style.pixelization());
        collector.submitCustomGeometry(poses, type(air), (transform, vertices) ->
            quad(transform, vertices, size, color, style.opacity(), metadata, pixelOffset));
    }

    static void quad(PoseStack.Pose pose, VertexConsumer vertices, float size, int color, float opacity,
                     int metadata, float pixelOffset) {
        int alpha = Math.round(Math.clamp(opacity, 0, 1) * 255);
        for (int corner = 0; corner < 4; corner++) {
            boolean left = corner == 0 || corner == 3;
            boolean bottom = corner < 2;
            vertices.addVertex(pose, left ? -size : size, bottom ? -size : size, 0)
                .setUv(pixelOffset + (left ? 0 : 1), bottom ? 1 : 0)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).setLight(metadata);
        }
    }

    private CastingOrbMaterial() {}
}
