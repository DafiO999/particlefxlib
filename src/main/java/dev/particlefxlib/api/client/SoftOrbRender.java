package dev.particlefxlib.api.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.particlefxlib.ParticleFXLib;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.opengl.GL11;

/** Native particles and soft spell paths share the orb material after clouds, with real terrain depth. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class SoftOrbRender {
    private record Fog(float start,float end,float[] color,FogShape shape) {
        static Fog capture() { return new Fog(RenderSystem.getShaderFogStart(),RenderSystem.getShaderFogEnd(),RenderSystem.getShaderFogColor().clone(),RenderSystem.getShaderFogShape()); }
        void apply() { RenderSystem.setShaderFogStart(start);RenderSystem.setShaderFogEnd(end);RenderSystem.setShaderFogColor(color[0],color[1],color[2],color[3]);RenderSystem.setShaderFogShape(shape); }
    }
    private static Fog worldFog;
    private static Object lastLevel;
    private static RenderTarget opaqueDepth;
    private static int passes;
    public static int qaPasses() { return passes; }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void render(RenderLevelStageEvent event) {
        var mc=Minecraft.getInstance();
        if(lastLevel!=mc.level) { releaseDepth();worldFog=null;lastLevel=mc.level;passes=0; }
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            worldFog=Fog.capture();var particles=event.getLevelRenderer().getParticlesTarget();
            if(particles!=null) {
                var main=mc.getMainRenderTarget();
                // Fabulous' final post-process clears main depth. Keep the opaque
                // scene before compositing, without borrowing particle/transparent depth.
                if(opaqueDepth==null)opaqueDepth=new TextureTarget(main.width,main.height,true,Minecraft.ON_OSX);
                else if(opaqueDepth.width!=main.width || opaqueDepth.height!=main.height)opaqueDepth.resize(main.width,main.height,Minecraft.ON_OSX);
                opaqueDepth.copyDepthFrom(main);particles.bindWrite(false);
            } else releaseDepth();
            return;
        }
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || mc.level==null || !SoftOrbParticle.ready())return;
        var shader=SoftOrbParticle.shader();var renderer=event.getLevelRenderer();
        var sprite=SoftOrbParticle.sprites().get(0,1);
        shader.getUniform("OrbSpriteBounds").set(sprite.getU0(),sprite.getV0(),sprite.getU1(),sprite.getV1());
        // Fabulous keeps translucent surfaces in separate color/depth layers.
        // Tint particles behind those surfaces just as the native compositor does.
        RenderTarget[] targets={renderer.getCloudsTarget(),renderer.getTranslucentTarget(),renderer.getItemEntityTarget(),renderer.getParticlesTarget(),renderer.getWeatherTarget()};
        int count=0;for(var target:targets)if(target!=null)count++;
        shader.getUniform("SceneLayerCount").set(count==targets.length ? count : 0);
        shader.getUniform("ScreenSize").set((float)mc.getMainRenderTarget().width,(float)mc.getMainRenderTarget().height);
        int atlas=mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES).getId();
        shader.setSampler("OpaqueDepth",opaqueDepth==null ? atlas : opaqueDepth.getDepthTextureId());
        for(int i=0;i<targets.length;i++) {
            shader.setSampler("SceneColor"+i,targets[i]==null ? atlas : targets[i].getColorTextureId());
            shader.setSampler("SceneDepth"+i,targets[i]==null ? atlas : targets[i].getDepthTextureId());
        }
        var stack=RenderSystem.getModelViewStack();var previousShader=RenderSystem.getShader();var previousFog=Fog.capture();
        boolean blend=GL11.glIsEnabled(GL11.GL_BLEND),depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),writeDepth=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        stack.pushMatrix();stack.mul(event.getModelViewMatrix());RenderSystem.applyModelViewMatrix();
        try {
            if(worldFog!=null)worldFog.apply();SoftOrbParticle.drawingLate=true;
            RenderSystem.enableDepthTest();
            NeoForge.EVENT_BUS.post(new ParticleRenderEvent(event.getCamera(),event.getPartialTick().getGameTimeDeltaPartialTick(false)));
            CastingOrbTrails.render(event.getCamera(),event.getPartialTick().getGameTimeDeltaPartialTick(false));
            mc.particleEngine.render(mc.gameRenderer.lightTexture(),event.getCamera(),event.getPartialTick().getGameTimeDeltaPartialTick(false),event.getFrustum(),type -> type==SoftOrbParticle.RENDER_TYPE);
            passes++;
        } finally {
            SoftOrbParticle.drawingLate=false;stack.popMatrix();RenderSystem.applyModelViewMatrix();previousFog.apply();
            RenderSystem.setShader(() -> previousShader);RenderSystem.depthMask(writeDepth);
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
        }
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        CastingOrbTrails.tick();
        Minecraft.getInstance().particleEngine.iterateParticles(p -> {
            if(p instanceof SoftOrbParticle orb && orb.isAlive())orb.recordMotion();
        });
        if(Minecraft.getInstance().level==null)releaseDepth();
    }
    private static void releaseDepth() { if(opaqueDepth!=null) { opaqueDepth.destroyBuffers();opaqueDepth=null; } }
    private SoftOrbRender() {}
}
