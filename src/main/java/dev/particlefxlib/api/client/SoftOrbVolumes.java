package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import java.util.Arrays;
import java.util.ArrayDeque;
import java.util.function.ToIntFunction;
import net.minecraft.world.phys.Vec3;

/** Smooth world-oriented orb surfaces drawn in the existing particle depth/fog pass. */
public final class SoftOrbVolumes {
    private record Patch(int a,int b,int c,int d,Vec3 normal) {}
    private record Surface(Vec3[] normals,Patch[] patches,ArrayDeque<int[]> colorBuffers) {}
    private static final Surface FULL=patches(256,128), REDUCED=patches(128,64);
    // Internal shader surface material; it preserves painted colors without a milky orb center.
    private static final int PAINTED_SURFACE=5;
    private static final int GLOW_SURFACE=7;

    /** One continuous upper hemisphere, with its equator fixed to the horizontal base plane. */
    public static boolean hemisphere(VertexConsumer vertices,Vec3 eye,Vec3 base,float radius,
                                     int color,float opacity,OrbStyle style,boolean reduced) {
        return surface(vertices,eye,base,radius,normal->color,opacity,style,reduced,GLOW_SURFACE);
    }

    /**
     * Paint a continuous hemisphere from outward unit normals. Call during ParticleRenderEvent on
     * the render thread; the callback returns 0xRRGGBB and may draw another surface. The caller owns
     * its animation clock. Radius is in blocks; opacity is 0..1 and multiplies the style opacity.
     */
    public static boolean paintedHemisphere(VertexConsumer vertices,Vec3 eye,Vec3 base,float radius,
                                            ToIntFunction<Vec3> colors,float opacity,OrbStyle style,boolean reduced) {
        return surface(vertices,eye,base,radius,colors,opacity,style,reduced,PAINTED_SURFACE);
    }

    private static boolean surface(VertexConsumer vertices,Vec3 eye,Vec3 base,float radius,
                                   ToIntFunction<Vec3> colors,float opacity,OrbStyle style,boolean reduced,int material) {
        if(radius<=0 || opacity<=.001f)return false;
        int metadata=AppearanceData.pack(0,16384+material*256,
            AppearanceData.sharpnessCode(style.sharpness()));
        var relative=base.subtract(eye);
        float pixelOffset=AppearanceData.pixelizationOffset(style.pixelization());
        var surface=reduced?REDUCED:FULL;
        // Each draw owns its scratch buffer, including nested calls from the color callback.
        // Return it afterward so steady rendering does not allocate a large array every frame.
        var painted=surface.colorBuffers.pollFirst();
        if(painted==null)painted=new int[surface.normals.length];
        Arrays.fill(painted,-1);
        try {
        for(var patch:surface.patches) {
            // Draw the visible shell once, avoiding bright overlaps from its rear surface.
            if(-patch.normal.dot(relative)<=radius)continue;
            vertex(vertices,relative,surface.normals[patch.a],radius,color(surface,painted,patch.a,colors),opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,surface.normals[patch.b],radius,color(surface,painted,patch.b,colors),opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,surface.normals[patch.c],radius,color(surface,painted,patch.c,colors),opacity*style.opacity(),metadata,pixelOffset);
            vertex(vertices,relative,surface.normals[patch.d],radius,color(surface,painted,patch.d,colors),opacity*style.opacity(),metadata,pixelOffset);
        }
        return true;
        } finally {surface.colorBuffers.addFirst(painted);}
    }

    private static int color(Surface surface,int[] painted,int index,ToIntFunction<Vec3> colors) {
        if(painted[index]<0)painted[index]=colors.applyAsInt(surface.normals[index])&0xFFFFFF;
        return painted[index];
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

    private static Surface patches(int segments,int rings) {
        var normals=new Vec3[(segments+1)*(rings+1)];
        for(int ring=0;ring<=rings;ring++)for(int segment=0;segment<=segments;segment++)
            normals[ring*(segments+1)+segment]=normal(segment*Math.PI*2/segments,ring*Math.PI/(2*rings));
        var patches=new Patch[segments*rings];int index=0;
        for(int ring=0;ring<rings;ring++)for(int segment=0;segment<segments;segment++) {
            double a=segment*Math.PI*2/segments,b=(segment+1)*Math.PI*2/segments;
            double low=ring*Math.PI/(2*rings),high=(ring+1)*Math.PI/(2*rings);
            int start=ring*(segments+1)+segment,above=start+segments+1;
            patches[index++]=new Patch(start,above,above+1,start+1,normal((a+b)/2,(low+high)/2));
        }
        return new Surface(normals,patches,new ArrayDeque<>());
    }
    private static Vec3 normal(double angle,double elevation) {
        return new Vec3(Math.cos(angle)*Math.cos(elevation),Math.sin(elevation),Math.sin(angle)*Math.cos(elevation));
    }
    private SoftOrbVolumes() {}
}
