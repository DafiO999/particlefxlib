package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.*;
import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Client-only wakes share the particle compositor, including its terrain/cloud occlusion. */
public final class CastingOrbTrails {
    private static final Map<Integer,Wake> WAKES=new LinkedHashMap<>();
    private static Object lastLevel;
    private static final class Wake {
        final Entity entity;
        OrbTrail history=new OrbTrail();
        TrailStyle style=TrailStyle.TRACKED;
        long seen;
        float size;
        int color;
        Wake(Entity entity) { this.entity=entity; }
    }

    private static void level() {
        var level=Minecraft.getInstance().level;
        if(lastLevel!=level) { WAKES.clear();lastLevel=level; }
    }

    static void tick() {
        level();
        var level=Minecraft.getInstance().level;
        if(level!=null) {
            WAKES.values().removeIf(w -> level.getGameTime()-w.seen>5);
            for(var wake:WAKES.values())if(!wake.entity.isRemoved())record(wake);
        }
    }

    private static void record(Wake wake) {
        var entity=wake.entity;
        wake.history.update(entity.tickCount,entity.xOld,entity.yOld,entity.zOld,
            entity.getX(),entity.getY(),entity.getZ());
    }

    public static void position(Entity entity,float partial,PoseStack poses,float size,int color) {
        position(entity, partial, poses, size, color, TrailStyle.TRACKED);
    }

    /** Call from an entity renderer before drawing the orb. Size is the orb's half-size. */
    public static void position(Entity entity,float partial,PoseStack poses,float size,int color,TrailStyle style) {
        java.util.Objects.requireNonNull(style, "style");
        level();
        var wake=WAKES.get(entity.getId());
        if(wake==null || wake.entity!=entity) {
            if(WAKES.size()>=128)WAKES.remove(WAKES.keySet().iterator().next());
            wake=new Wake(entity);WAKES.put(entity.getId(),wake);
        }
        if (wake.style.historySize() != style.historySize()) wake.history = new OrbTrail(style.historySize());
        wake.style = style;
        record(wake);
        wake.size=size;wake.color=color;wake.seen=entity.level().getGameTime();
        var point=wake.history.sample(partial,0);
        poses.translate(point.x()-Mth.lerp(partial,entity.xOld,entity.getX()),
            point.y()-Mth.lerp(partial,entity.yOld,entity.getY()),point.z()-Mth.lerp(partial,entity.zOld,entity.getZ()));
    }

    static void render(Camera camera,float partial) {
        level();
        var mc=Minecraft.getInstance();
        if(mc.level==null || WAKES.isEmpty())return;
        long now=mc.level.getGameTime();
        WAKES.values().removeIf(w -> now-w.seen>5);
        var vertices=SoftOrbParticle.RENDER_TYPE.begin(Tesselator.getInstance(),mc.getTextureManager());
        Vec3 eye=camera.getPosition();
        for(var wake:WAKES.values()) {
            float fade=wake.seen==now && !wake.entity.isRemoved() ? 1 : (float)Math.clamp(1-(now-wake.seen+partial)/5,0,1);
            if(wake.entity.position().distanceToSqr(eye)>64*64)continue;
            SoftSpellPaths.materialTrail(vertices,eye,wake.history,wake.seen==now ? partial : 1,
                wake.size*wake.style.width(),wake.color,wake.style.opacity()*fade*fade,
                wake.style.ticks(),wake.style.taper(),OrbStyle.Shape.SPARK,wake.entity.getId());
        }
        var mesh=vertices.build();if(mesh!=null)BufferUploader.drawWithShader(mesh);
    }
    public static int qaCount() { return WAKES.size(); }
    private CastingOrbTrails() {}
}
