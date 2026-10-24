package dev.particlefxlib.showcase;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.logging.LogUtils;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.client.ParticleRenderEvent;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.SoftOrbVolumes;
import dev.particlefxlib.api.client.SoftSpellPaths;
import dev.particlefxlib.api.style.ColorGradient;
import dev.particlefxlib.api.style.OrbStyle;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** One native render check for painted/full/reduced surfaces and joined ground currents. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class SurfaceReleaseQa {
    private static final ColorGradient COLORS=ColorGradient.between(0xF595C9,0x75E9E3);
    private static final OrbStyle PIXELS=OrbStyle.GLOW.withPixelization(1);
    private static Vec3 center;
    private static List<Vec3> path;
    private static int draws;
    static void tick(int frame,Minecraft mc,Vec3 position) {
        if(frame<0)return;
        if(frame==0) {
            if(!mc.getWindow().isFullscreen())mc.getWindow().toggleFullScreen();
            center=position.add(0,-.8,0);
            path=IntStream.rangeClosed(0,16).mapToObj(i->{double x=-4+i*.5;return new Vec3(center.x+x,161.25,center.z+2+Math.sin(x)*.5);}).toList();
        }
        if(frame==140) {
            if(draws<10)throw new IllegalStateException("SURFACE RELEASE QA FAIL: custom surfaces did not render");
            Screenshot.grab(mc.gameDirectory,"particle-surfaces.png",mc.getMainRenderTarget(),message->{});
        }
        if(frame==160)center=null;
        if(frame==240) {
            LogUtils.getLogger().info("SURFACE RELEASE QA PASS: uniform, painted full/reduced, pixelized surfaces and joined current rendered; {} draws",draws);
            mc.stop();
        }
    }
    @SubscribeEvent public static void render(ParticleRenderEvent event) {
        if(center==null)return;
        var mc=Minecraft.getInstance();var eye=event.camera().getPosition();
        var vertices=SoftOrbParticle.RENDER_TYPE.begin(Tesselator.getInstance(),mc.getTextureManager());
        SoftOrbVolumes.hemisphere(vertices,eye,center.add(-3,0,0),1.2f,0xFFD38B,.85f,OrbStyle.GLOW,false);
        SoftOrbVolumes.paintedHemisphere(vertices,eye,center,1.2f,n->COLORS.sample((float)n.y),.85f,OrbStyle.GLOW,false);
        SoftOrbVolumes.paintedHemisphere(vertices,eye,center.add(3,0,0),1.2f,n->COLORS.sample((float)n.y),.85f,PIXELS,true);
        SoftSpellPaths.surface(vertices,eye,path,.3f,0x85EFFF,.6f);
        var mesh=vertices.build();if(mesh!=null)BufferUploader.drawWithShader(mesh);
        draws++;
    }
    private SurfaceReleaseQa() {}
}
