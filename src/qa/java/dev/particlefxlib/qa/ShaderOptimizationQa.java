package dev.particlefxlib.qa;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import dev.particlefxlib.internal.render.AppearanceData;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

/** Same GPU, vertices, uniforms and framebuffer; frozen original shaders versus production shaders. */
final class ShaderOptimizationQa {
    private static final int WIDTH=384,HEIGHT=640;

    static void run(Minecraft mc) {
        var target=new TextureTarget(WIDTH,HEIGHT,true,Minecraft.ON_OSX);
        target.setClearColor(.025f,.025f,.04f,1);
        boolean blend=GL11.glIsEnabled(GL11.GL_BLEND),depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),cull=GL11.glIsEnabled(GL11.GL_CULL_FACE);
        var previous=RenderSystem.getShader();int texture=RenderSystem.getShaderTexture(0);
        try(var contact=new NativeImage(WIDTH*4,HEIGHT,false)) {
            RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            int maximum=0;long totalDifference=0,totalChannels=0;
            for(boolean casting:new boolean[]{false,true}) {
                String name=casting ? "casting_orb" : "soft_orb";
                var format=casting ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.PARTICLE;
                try(var reference=new ShaderInstance(mc.getResourceManager(),id("qa_"+name),format);
                    var optimized=new ShaderInstance(mc.getResourceManager(),id(name),format);
                    var mesh=mesh(casting,false)) {
                    for(float time:new float[]{0,.021f,.351f,.999f})for(float sharpness:new float[]{.5f,1,3}) {
                        try(var before=draw(mc,target,reference,mesh,time,sharpness);
                            var after=draw(mc,target,optimized,mesh,time,sharpness)) {
                            long difference=0;int max=0;
                            for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++) {
                                int a=before.getPixelRGBA(x,y),b=after.getPixelRGBA(x,y);
                                for(int channel=0;channel<4;channel++) {
                                    int delta=Math.abs((a>>>(channel*8)&255)-(b>>>(channel*8)&255));
                                    max=Math.max(max,delta);difference+=delta;
                                }
                                if(time==.351f && sharpness==1) {
                                    int left=casting ? WIDTH*2 : 0;
                                    contact.setPixelRGBA(left+x,y,a);contact.setPixelRGBA(left+WIDTH+x,y,b);
                                }
                            }
                            require(max<=1 && difference/(double)(WIDTH*HEIGHT*4)<.01,
                                name+" visual difference at time="+time+", sharpness="+sharpness+", max="+max+", sum="+difference);
                            maximum=Math.max(maximum,max);totalDifference+=difference;totalChannels+=(long)WIDTH*HEIGHT*4;
                        }
                    }
                    if(!casting)try(var mist=mesh(false,true)) {
                        benchmark(mc,target,reference,optimized,mist);
                    }
                    checkPixelization(mc,target,optimized,casting);
                }
            }
            var path=mc.gameDirectory.toPath().resolve("screenshots/particle-optimization-comparison.png");
            Files.createDirectories(path.getParent());contact.writeToFile(path);
            LogUtils.getLogger().info("PARTICLE OPTIMIZATION SHADER QA PASS: 24 reference/production image pairs, all five materials, three local and engine sharpness modes, four times; maximum channel difference {}, mean {}",
                maximum,totalDifference/(double)totalChannels);
        } catch(IOException e) {throw new IllegalStateException("Shader comparison failed",e);}
        finally {
            VertexBuffer.unbind();target.destroyBuffers();mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.setShader(() -> previous);RenderSystem.setShaderTexture(0,texture);
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
        }
    }

    private static NativeImage draw(Minecraft mc,TextureTarget target,ShaderInstance shader,VertexBuffer mesh,float time,float sharpness) {
        return draw(mc,target,shader,mesh,time,sharpness,0);
    }
    private static NativeImage draw(Minecraft mc,TextureTarget target,ShaderInstance shader,VertexBuffer mesh,float time,float sharpness,float pixelization) {
        target.clear(Minecraft.ON_OSX);target.bindWrite(true);configure(mc,shader,time,sharpness);
        var pixel=shader.getUniform("Pixelization");if(pixel!=null)pixel.set(pixelization);
        mesh.bind();shader.apply();mesh.draw();shader.clear();
        return Screenshot.takeScreenshot(target);
    }

    private static void configure(Minecraft mc,ShaderInstance shader,float time,float sharpness) {
        shader.getUniform("ModelViewMat").set(new Matrix4f());shader.getUniform("ProjMat").set(new Matrix4f());
        shader.getUniform("ColorModulator").set(1f,1f,1f,1f);shader.getUniform("GameTime").set(time);
        shader.getUniform("Sharpness").set(sharpness);shader.getUniform("FogShape").set(0);
        shader.getUniform("FogStart").set(100f);shader.getUniform("FogEnd").set(200f);
        shader.getUniform("FogColor").set(0f,0f,0f,0f);
        int atlas=mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES).getId();
        shader.setSampler("Sampler0",atlas);
        var bounds=shader.getUniform("OrbSpriteBounds");
        if(bounds!=null) {
            var sprite=dev.particlefxlib.api.client.SoftOrbParticle.sprites().get(0,1);
            bounds.set(sprite.getU0(),sprite.getV0(),sprite.getU1(),sprite.getV1());
            shader.getUniform("SceneLayerCount").set(0);shader.getUniform("ScreenSize").set((float)WIDTH,(float)HEIGHT);
            shader.setSampler("OpaqueDepth",atlas);
            for(int i=0;i<5;i++) {shader.setSampler("SceneColor"+i,atlas);shader.setSampler("SceneDepth"+i,atlas);}
        }
    }

    private static VertexBuffer mesh(boolean casting,boolean mistOnly) {
        return mesh(casting,mistOnly,0);
    }
    private static VertexBuffer mesh(boolean casting,boolean mistOnly,float pixelization) {
        return mesh(casting,mistOnly,pixelization,false);
    }
    private static VertexBuffer mesh(boolean casting,boolean mistOnly,float pixelization,boolean includePaths) {
        var builder=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
            casting ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.PARTICLE);
        int rows=includePaths && !casting ? 7 : 5;
        for(int row=0;row<rows;row++)for(int column=0;column<3;column++) {
            int shape=mistOnly ? 4 : row,seed=138+row*743;
            int code=AppearanceData.sharpnessCode(new float[]{.5f,1,3}[column]);
            int material=row==5 ? 1024 : row==6 ? 240 : 16384+shape*256+255;
            int metadata=AppearanceData.pack(seed,material,code);
            float left=-1+column*2/3f+.025f,right=-1+(column+1)*2/3f-.025f;
            float top=1-row*2f/rows-.025f,bottom=1-(row+1)*2f/rows+.025f;
            for(int corner=0;corner<4;corner++) {
                float x=corner==0 || corner==3 ? left : right,y=corner<2 ? bottom : top;
                float u=corner==0 || corner==3 ? 0 : 1,v=corner<2 ? 1 : 0;
                if(row==6) {
                    var sprite=dev.particlefxlib.api.client.SoftOrbParticle.sprites().get(0,1);
                    u=corner==0 || corner==3 ? sprite.getU0() : sprite.getU1();v=(sprite.getV0()+sprite.getV1())*.5f;
                }
                var vertex=builder.addVertex(x,y,0).setUv(AppearanceData.pixelizationOffset(pixelization)+u,v)
                    .setColor(.42f,.76f,.89f,.65f);
                if(casting)vertex.setOverlay(metadata).setLight(0xF000F0).setNormal(0,0,1);
                else vertex.setLight(metadata);
            }
        }
        var buffer=new VertexBuffer(VertexBuffer.Usage.STATIC);buffer.bind();buffer.upload(builder.buildOrThrow());VertexBuffer.unbind();return buffer;
    }

    private static void benchmark(Minecraft mc,TextureTarget target,ShaderInstance before,ShaderInstance after,VertexBuffer mesh) {
        var original=new long[7];var optimized=new long[7];
        measure(mc,target,before,mesh);measure(mc,target,after,mesh);
        for(int i=0;i<7;i++) {
            // Alternate order to avoid consistently favoring the warmer run.
            if(i%2==0) {original[i]=measure(mc,target,before,mesh);optimized[i]=measure(mc,target,after,mesh);}
            else {optimized[i]=measure(mc,target,after,mesh);original[i]=measure(mc,target,before,mesh);}
        }
        Arrays.sort(original);Arrays.sort(optimized);
        LogUtils.getLogger().info("MIST GPU BENCHMARK: original {} ms, optimized {} ms (median, 16 identical draws, {}); microbenchmark, not game FPS",
            original[3]/1e6,optimized[3]/1e6,GL11.glGetString(GL11.GL_RENDERER));
    }
    private static long measure(Minecraft mc,TextureTarget target,ShaderInstance shader,VertexBuffer mesh) {
        target.bindWrite(true);configure(mc,shader,.351f,1);mesh.bind();shader.apply();
        int query=GL15.glGenQueries();
        try {
            GL15.glBeginQuery(GL33.GL_TIME_ELAPSED,query);for(int i=0;i<16;i++)mesh.draw();GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
            return GL33.glGetQueryObjectui64(query,GL15.GL_QUERY_RESULT);
        } finally {GL15.glDeleteQueries(query);shader.clear();}
    }
    private static ResourceLocation id(String name) {return ResourceLocation.fromNamespaceAndPath("particlefxlib",name);}
    private static void checkPixelization(Minecraft mc,TextureTarget target,ShaderInstance shader,boolean casting) {
        try(var smoothMesh=mesh(casting,false,0,true);var smooth=draw(mc,target,shader,smoothMesh,.351f,1)) {
            for(float value:new float[]{.001f,.13f,.5f,1,2,4})try(var localMesh=mesh(casting,false,value,true);
                    var local=draw(mc,target,shader,localMesh,.351f,1);
                    var global=draw(mc,target,shader,smoothMesh,.351f,1,value)) {
                int changed=0;
                for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++) {
                    require(local.getPixelRGBA(x,y)==global.getPixelRGBA(x,y),"Local/global pixelization mismatch: "+value+", casting="+casting);
                    if(local.getPixelRGBA(x,y)!=smooth.getPixelRGBA(x,y))changed++;
                }
                require(changed>1000,"Pixelization had no visible effect: "+value+", casting="+casting);
            }
            LogUtils.getLogger().info("PIXELIZATION GPU QA PASS: {} shader, 6 strengths, pixel-identical local/global settings; all change the smooth image",casting ? "casting" : "native");
        }
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("PARTICLE OPTIMIZATION QA FAIL: "+message);}
}
