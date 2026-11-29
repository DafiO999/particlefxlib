package dev.particlefxlib.qa;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** Verifies all authored rows through both vertex formats and the legacy appearance inputs. */
final class ShaderOptimizationQa {
    private static final int SIZE=384;
    private static final OrbStyle.Shape[] SHAPES=OrbStyle.Shape.values();

    static void run(Minecraft mc) {
        var target=new TextureTarget(SIZE,SIZE,true,Minecraft.ON_OSX);
        target.setClearColor(0,0,0,1);
        boolean blend=GL11.glIsEnabled(GL11.GL_BLEND),depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),cull=GL11.glIsEnabled(GL11.GL_CULL_FACE);
        var previous=RenderSystem.getShader();int texture=RenderSystem.getShaderTexture(0);
        try {
            RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            for(boolean casting:new boolean[]{false,true}) {
                var format=casting ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.PARTICLE;
                try(var shader=new ShaderInstance(mc.getResourceManager(),id(casting ? "casting_orb" : "soft_orb"),format);
                    var normal=mesh(casting,1,1);var legacy=mesh(casting,4,0);
                    var first=draw(mc,target,shader,normal,0);
                    var edited=draw(mc,target,shader,legacy,0);
                    var early=draw(mc,target,shader,normal,.00022f);
                    var next=draw(mc,target,shader,normal,.00042f)) {
                    for(int row=0;row<SHAPES.length;row++) {
                        int colored=0,changed=0;
                        for(int y=row*SIZE/SHAPES.length;y<(row+1)*SIZE/SHAPES.length;y++)for(int x=0;x<SIZE;x++) {
                            int sample=first.getPixelRGBA(x,y);
                            require(sample==edited.getPixelRGBA(x,y),"Legacy controls changed the rendered material");
                            if((sample&0xFFFFFF)!=0)colored++;
                            if(sample!=early.getPixelRGBA(x,y) || sample!=next.getPixelRGBA(x,y))changed++;
                        }
                        require(colored>50 && changed>10,"Missing artwork or frame animation for "+SHAPES[row]);
                    }
                }
            }
            LogUtils.getLogger().info("PARTICLE SHADER QA PASS: six animated rows on native and casting formats; fixed artwork");
        } catch(IOException e) {
            throw new IllegalStateException("Particle shader check failed",e);
        } finally {
            VertexBuffer.unbind();target.destroyBuffers();mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.setShader(() -> previous);RenderSystem.setShaderTexture(0,texture);
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
        }
    }

    private static VertexBuffer mesh(boolean casting,float sharpness,float pixels) {
        var builder=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
            casting ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.PARTICLE);
        for(int row=0;row<SHAPES.length;row++) {
            int shape=SHAPES[row].code();
            int metadata=AppearanceData.pack(139+row*743,16384+shape*256+255,AppearanceData.sharpnessCode(sharpness));
            float top=1-row*2f/SHAPES.length-.025f,bottom=1-(row+1)*2f/SHAPES.length+.025f;
            quad(builder,casting,metadata,AppearanceData.pixelizationOffset(pixels),top,bottom);
        }
        var buffer=new VertexBuffer(VertexBuffer.Usage.STATIC);buffer.bind();buffer.upload(builder.buildOrThrow());VertexBuffer.unbind();return buffer;
    }

    private static void quad(BufferBuilder builder,boolean casting,int metadata,float offset,float top,float bottom) {
        for(int corner=0;corner<4;corner++) {
            boolean left=corner==0 || corner==3;
            boolean low=corner<2;
            var vertex=builder.addVertex(left ? -.3f : .3f,low ? bottom : top,0)
                .setUv(offset+(left ? 0 : 1),low ? 1 : 0).setColor(1f,1f,1f,1f);
            if(casting)vertex.setOverlay(metadata).setLight(0xF000F0).setNormal(0,0,1);
            else vertex.setLight(metadata);
        }
    }

    private static NativeImage draw(Minecraft mc,TextureTarget target,ShaderInstance shader,VertexBuffer mesh,float time) {
        target.clear(Minecraft.ON_OSX);target.bindWrite(true);
        shader.getUniform("ModelViewMat").set(new Matrix4f());shader.getUniform("ProjMat").set(new Matrix4f());
        shader.getUniform("ColorModulator").set(1f,1f,1f,1f);shader.getUniform("GameTime").set(time);
        shader.getUniform("FogShape").set(0);shader.getUniform("FogStart").set(100f);shader.getUniform("FogEnd").set(200f);
        shader.getUniform("FogColor").set(0f,0f,0f,0f);
        int sheet=mc.getTextureManager().getTexture(id("textures/particle/materials.png")).getId();
        shader.setSampler("Sampler0",sheet);
        if(shader.getUniform("SceneLayerCount")!=null) {
            shader.getUniform("SceneLayerCount").set(0);shader.getUniform("ScreenSize").set((float)SIZE,(float)SIZE);
            shader.setSampler("OpaqueDepth",sheet);
            for(int i=0;i<5;i++) {shader.setSampler("SceneColor"+i,sheet);shader.setSampler("SceneDepth"+i,sheet);}
        }
        mesh.bind();shader.apply();mesh.draw();shader.clear();
        return Screenshot.takeScreenshot(target);
    }

    private static ResourceLocation id(String name) {return ResourceLocation.fromNamespaceAndPath("particlefxlib",name);}
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("PARTICLE SHADER QA FAIL: "+message);}
}
