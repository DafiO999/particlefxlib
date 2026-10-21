package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import net.minecraft.world.phys.Vec3;

/** Smooth world-oriented orb surfaces drawn in the existing particle depth/fog pass. */
public final class SoftOrbVolumes {
    private record Patch(Vec3 a,Vec3 b,Vec3 c,Vec3 d,Vec3 normal) {}
    private static final Patch[] FULL=patches(96,32), REDUCED=patches(64,24);

    /** One continuous upper hemisphere, with its equator fixed to the horizontal base plane. */
    public static boolean hemisphere(VertexConsumer vertices,Vec3 eye,Vec3 base,float radius,
                                     int color,float opacity,OrbStyle style,boolean reduced) {
        if(radius<=0 || opacity<=.001f)return false;
        int metadata=AppearanceData.pack(0,16384+OrbStyle.Shape.GLOW.code()*256,
            AppearanceData.sharpnessCode(style.sharpness()));
        var relative=base.subtract(eye);
        float pixelOffset=AppearanceData.pixelizationOffset(style.pixelization());
        for(var patch:reduced?REDUCED:FULL) {
            // Draw the visible shell once, avoiding bright overlaps from its rear surface.
            if(-patch.normal.dot(relative)<=radius)continue;
            vertex(vertices,relative,patch.a,radius,color,opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,patch.b,radius,color,opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,patch.c,radius,color,opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,patch.d,radius,color,opacity*style.opacity(),metadata,pixelOffset);
        }
        return true;
    }

    private static void vertex(VertexConsumer vertices,Vec3 base,Vec3 normal,float radius,
                               int color,float opacity,int metadata,float pixelOffset) {
        double x=base.x+normal.x*radius,y=base.y+normal.y*radius,z=base.z+normal.z*radius;
        double distance=Math.sqrt(x*x+y*y+z*z);
        double facing=Math.max(0,-(normal.x*x+normal.y*y+normal.z*z)/Math.max(.001,distance));
        // Use the same sharp orb material at the silhouette, with a smooth orange interior.
        double rim=1-Math.clamp(facing/.20,0,1),profile=.24+.35*rim*rim;
        float heat=(float)Math.min(1,.84+.12*normal.y+.06*facing);
        vertices.addVertex((float)x,(float)y,(float)z).setUv(pixelOffset+(float)(.5+profile*.5),.5f)
            .setColor((color>>16&255)/255f*heat,(color>>8&255)/255f*heat,(color&255)/255f*heat,opacity)
            .setLight(metadata);
    }

    private static Patch[] patches(int segments,int rings) {
        var patches=new Patch[segments*rings];int index=0;
        for(int ring=0;ring<rings;ring++)for(int segment=0;segment<segments;segment++) {
            double a=segment*Math.PI*2/segments,b=(segment+1)*Math.PI*2/segments;
            double low=ring*Math.PI/(2*rings),high=(ring+1)*Math.PI/(2*rings);
            patches[index++]=new Patch(normal(a,low),normal(a,high),normal(b,high),normal(b,low),normal((a+b)/2,(low+high)/2));
        }
        return patches;
    }
    private static Vec3 normal(double angle,double elevation) {
        return new Vec3(Math.cos(angle)*Math.cos(elevation),Math.sin(elevation),Math.sin(angle)*Math.cos(elevation));
    }
    private SoftOrbVolumes() {}
}
