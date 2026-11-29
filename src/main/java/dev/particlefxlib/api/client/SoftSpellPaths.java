package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.Pixelization;
import dev.particlefxlib.internal.render.AppearanceData;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Fading motion wakes and paths in the shared particle pass. */
public final class SoftSpellPaths {
    private static final int WIDE_BANDS = 1024;
    private static final int STAMP = 1032;
    private static int trailDraws;
    public static int qaTrailDraws() { return trailDraws; }


    /** Continuous tapered wake attached to the interpolated head, with no satellite particles. */
    public static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                      float width, int color, float opacity) {
        return trail(vertices,eye,history,partial,width,color,opacity,5);
    }
    public static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                         float width, int color, float opacity, float ticks) {
        return trail(vertices, eye, history, partial, width, color, opacity, ticks, 1.6f);
    }
    public static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                         float width, int color, float opacity, float ticks, float taper) {
        return trail(vertices,eye,history,partial,width,color,opacity,ticks,taper,1);
    }
    public static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                         float width, int color, float opacity, float ticks, float taper, float sharpness) {
        return trail(vertices,eye,history,partial,width,color,opacity,ticks,taper,sharpness,0);
    }
    public static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                         float width, int color, float opacity, float ticks, float taper, float sharpness,float pixelization) {
        return trail(vertices, eye, history, partial, width, color, opacity, ticks, taper,
            AppearanceData.pack(0, WIDE_BANDS, AppearanceData.sharpnessCode(sharpness)),
            AppearanceData.pixelizationOffset(pixelization), false);
    }

    static boolean materialTrail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                                 float width, int color, float opacity, float ticks, float taper,
                                 OrbStyle.Shape shape, int seed) {
        return trail(vertices, eye, history, partial, width, color, opacity, ticks, taper,
            AppearanceData.pack(seed, STAMP + shape.code(), 0), 0, true);
    }

    private static boolean trail(VertexConsumer vertices, Vec3 eye, OrbTrail history, float partial,
                                 float width, int color, float opacity, float ticks, float taper,
                                 int metadata, float pixelOffset, boolean stamped) {
        if (opacity<=.001f || width<=0 || ticks<=0 || history.size()<3 || !history.hasMotion() || SoftOrbParticle.sprites()==null) return false;
        final int count=16;
        double span=Math.min(ticks,history.size()-2+partial);
        // Primitive staging keeps this call reentrant without allocating a graph
        // of point, tangent, edge and corner vectors for every rendered wake.
        var points=new double[count*3];
        var distances=stamped ? new float[count] : null;
        double length=0;
        for (int i=0;i<count;i++) {
            var point=history.sample(partial,span*(1-i/(double)(count-1)));
            int at=i*3;points[at]=point.x();points[at+1]=point.y();points[at+2]=point.z();
            if(i>0) {
                double x=points[at]-points[at-3],y=points[at+1]-points[at-2],z=points[at+2]-points[at-1];
                length+=Math.sqrt(x*x+y*y+z*z);
                if (stamped) distances[i]=(float)length;
            }
        }
        if(length<.015) return false;
        if (stamped) {
            // Sprite silhouettes cover less of each quad than the continuous bands.
            width *= 1.2f;
            opacity = Math.min(1, opacity * 1.65f);
        }
        opacity*=Math.min(1,length/Math.max(.04,width*2));
        float tilesPerBlock=stamped ? tilesPerBlock(length,width) : 0;
        var edges=new double[count*3];var alphas=new float[count];
        for(int i=0;i<count;i++) {
            double t=i/(double)(count-1);
            int at=i*3,before=Math.max(0,i-1)*3,after=Math.min(count-1,i+1)*3;
            trailEdge(edges,at,points[after]-points[before],points[after+1]-points[before+1],points[after+2]-points[before+2],
                eye.x-points[at],eye.y-points[at+1],eye.z-points[at+2],width*Math.sqrt(t));
            alphas[i]=opacity*(float)Math.pow(t,taper);
        }
        for(int i=0;i<count-1;i++) {
            int a=i*3,b=a+3;
            double ax=points[a]-eye.x,ay=points[a+1]-eye.y,az=points[a+2]-eye.z;
            double bx=points[b]-eye.x,by=points[b+1]-eye.y,bz=points[b+2]-eye.z;
            float av=stamped ? (distances[i]-(float)length)*tilesPerBlock : 0;
            float bv=stamped ? (distances[i+1]-(float)length)*tilesPerBlock : 0;
            trailVertex(vertices,ax-edges[a],ay-edges[a+1],az-edges[a+2],pixelOffset,av,color,alphas[i],metadata);
            trailVertex(vertices,ax+edges[a],ay+edges[a+1],az+edges[a+2],pixelOffset+1,av,color,alphas[i],metadata);
            trailVertex(vertices,bx+edges[b],by+edges[b+1],bz+edges[b+2],pixelOffset+1,bv,color,alphas[i+1],metadata);
            trailVertex(vertices,bx-edges[b],by-edges[b+1],bz-edges[b+2],pixelOffset,bv,color,alphas[i+1],metadata);
        }
        trailDraws++;
        return true;
    }

    private static float tilesPerBlock(double length,float halfWidth) {
        return (float)(Math.clamp(length / Math.max(.08,halfWidth * 4),1,32) / length);
    }

    private static void normalize(double[] result,int at,double x,double y,double z) {
        double length=Math.sqrt(x*x+y*y+z*z);
        if(length<1e-4)result[at]=result[at+1]=result[at+2]=0;
        else {result[at]=x/length;result[at+1]=y/length;result[at+2]=z/length;}
    }

    private static void trailEdge(double[] result,int at,double tx,double ty,double tz,double x,double y,double z,double width) {
        double length=Math.sqrt(tx*tx+ty*ty+tz*tz);
        if(length<1e-4)tx=ty=tz=0;else {tx/=length;ty/=length;tz/=length;}
        normalize(result,at,ty*z-tz*y,tz*x-tx*z,tx*y-ty*x);
        if(result[at]*result[at]+result[at+1]*result[at+1]+result[at+2]*result[at+2]<.01) {
            normalize(result,at,ty*0-tz,tz*0-tx*0,tx-ty*0);
            if(result[at]*result[at]+result[at+1]*result[at+1]+result[at+2]*result[at+2]<.01) {
                result[at]=1;result[at+1]=result[at+2]=0;
            }
        }
        result[at]*=width;result[at+1]*=width;result[at+2]*=width;
    }

    public static void path(VertexConsumer vertices, Vec3 eye, List<Vec3> points, float width,
                     int color, float opacity, boolean closed) {
        path(vertices,eye,points,width,color,opacity,closed,1);
    }

    public static void path(VertexConsumer vertices, Vec3 eye, List<Vec3> points, float width,
                     int color, float opacity, boolean closed, float sharpness) {
        path(vertices,eye,points,width,color,opacity,closed,sharpness,Pixelization.MINECRAFT);
    }
    public static void path(VertexConsumer vertices, Vec3 eye, List<Vec3> points, float width,
                     int color, float opacity, boolean closed, float sharpness,float pixelization) {
        AppearanceData.pixelizationOffset(pixelization);
        if (SoftOrbParticle.sprites() == null || points.size() < 2 || opacity <= 0) return;
        AppearanceData.sharpnessCode(sharpness);
        int metadata=AppearanceData.pack(0,STAMP + OrbStyle.Shape.MOTE.code(),0);
        int count = points.size();
        var distances = new double[count];
        for (int i = 1; i < count; i++) distances[i] = distances[i-1] + points.get(i-1).distanceTo(points.get(i));
        double length = distances[count-1] + (closed ? points.getLast().distanceTo(points.getFirst()) : 0);
        if (length < .001) return;
        double tiles = tilesPerBlock(length,width) * length;
        if (closed) tiles = Math.round(tiles);
        var edges = new Vec3[count];
        for (int i = 0; i < count; i++) {
            Vec3 before = points.get(closed ? Math.floorMod(i - 1, count) : Math.max(0, i - 1));
            Vec3 after = points.get(closed ? (i + 1) % count : Math.min(count - 1, i + 1));
            Vec3 tangent = after.subtract(before).normalize();
            edges[i] = edge(tangent,eye.subtract(points.get(i))).scale(width);
        }
        // Joined vertices carry distance through bends so each sprite keeps its proportions.
        for (int i = 0; i < (closed ? count : count - 1); i++) {
            int next = (i + 1) % count;
            Vec3 a = points.get(i).subtract(eye), b = points.get(next).subtract(eye);
            float alphaA = opacity * (closed ? 1 : Math.min(1, Math.min(i, count - 1 - i) / 2f));
            float alphaB = opacity * (closed ? 1 : Math.min(1, Math.min(next, count - 1 - next) / 2f));
            float av=(float)(distances[i]*tiles/length), bv=(float)((next==0 ? length : distances[next])*tiles/length);
            vertex(vertices, a.subtract(edges[i]), 0, av, color, alphaA, metadata);
            vertex(vertices, a.add(edges[i]), 1, av, color, alphaA, metadata);
            vertex(vertices, b.add(edges[next]), 1, bv, color, alphaB, metadata);
            vertex(vertices, b.subtract(edges[next]), 0, bv, color, alphaB, metadata);
        }
    }

    private static Vec3 edge(Vec3 tangent,Vec3 toEye) {
        Vec3 edge=tangent.cross(toEye).normalize();
        if(edge.lengthSqr()<.01) {
            edge=tangent.cross(new Vec3(0,1,0)).normalize();
            if(edge.lengthSqr()<.01)edge=new Vec3(1,0,0);
        }
        return edge;
    }

    /**
     * Joined, world-horizontal light surface, suitable for rivers and ground currents.
     * Call on the render thread during {@link ParticleRenderEvent}. Points are ordered world
     * positions; halfWidth is in blocks and must be positive, opacity is 0..1. The Gaussian
     * cross-section, smooth endpoint fade and narrowing are automatic. Unlike {@link #path},
     * the surface does not roll to face the camera. Default local sharpness is .65.
     */
    public static void surface(VertexConsumer vertices,Vec3 eye,List<Vec3> points,float halfWidth,int color,float opacity) {
        surface(vertices,eye,points,halfWidth,color,opacity,.65f);
    }

    /** Same world-horizontal surface with explicit local sharpness (.25..4). */
    public static void surface(VertexConsumer vertices,Vec3 eye,List<Vec3> points,float halfWidth,int color,float opacity,float sharpness) {
        if(!Float.isFinite(halfWidth) || halfWidth<=0)throw new IllegalArgumentException("Surface half-width must be positive blocks");
        if(!Float.isFinite(opacity) || opacity<0 || opacity>1)throw new IllegalArgumentException("Surface opacity must be 0..1");
        dev.particlefxlib.api.style.ParticleAppearance.checkedSharpness(sharpness);
        if(points.size()<2 || opacity==0)return;
        int count=points.size();var distances=new double[count];
        for(int i=1;i<count;i++)distances[i]=distances[i-1]+points.get(i-1).distanceTo(points.get(i));
        double length=distances[count-1];if(length<.001)return;
        int metadata=AppearanceData.pack(0,WIDE_BANDS,AppearanceData.sharpnessCode(sharpness));
        float pixelOffset=AppearanceData.pixelizationOffset(0);
        var sides=new Vec3[count];var alphas=new float[count];var previous=new Vec3(1,0,0);
        for(int i=0;i<count;i++) {
            var tangent=points.get(Math.min(count-1,i+1)).subtract(points.get(Math.max(0,i-1)));
            var side=new Vec3(-tangent.z,0,tangent.x);
            if(side.lengthSqr()>1e-8)previous=side.normalize();
            double t=Math.min(1,Math.min(distances[i],length-distances[i])/Math.min(1.75,length*.4));
            double ease=t*t*t*(t*(t*6-15)+10);
            sides[i]=previous.scale(halfWidth*(.22+.78*ease));
            alphas[i]=opacity*(float)ease;
        }
        for(int i=0;i<count-1;i++) {
            var a=points.get(i).subtract(eye);var b=points.get(i+1).subtract(eye);
            var leftA=a.subtract(sides[i]);var rightA=a.add(sides[i]);
            var leftB=b.subtract(sides[i+1]);var rightB=b.add(sides[i+1]);
            if(eye.y>=(points.get(i).y+points.get(i+1).y)*.5) {
                surfaceVertex(vertices,leftA,pixelOffset,color,alphas[i],metadata);
                surfaceVertex(vertices,rightA,pixelOffset+1,color,alphas[i],metadata);
                surfaceVertex(vertices,rightB,pixelOffset+1,color,alphas[i+1],metadata);
                surfaceVertex(vertices,leftB,pixelOffset,color,alphas[i+1],metadata);
            } else {
                surfaceVertex(vertices,rightA,pixelOffset+1,color,alphas[i],metadata);
                surfaceVertex(vertices,leftA,pixelOffset,color,alphas[i],metadata);
                surfaceVertex(vertices,leftB,pixelOffset,color,alphas[i+1],metadata);
                surfaceVertex(vertices,rightB,pixelOffset+1,color,alphas[i+1],metadata);
            }
        }
    }
    private static void surfaceVertex(VertexConsumer vertices,Vec3 point,float u,int color,float opacity,int metadata) {
        trailVertex(vertices,point.x,point.y,point.z,u,0,color,opacity,metadata);
    }

    private static void vertex(VertexConsumer vertices, Vec3 point, float u, float v, int color, float alpha, int metadata) {
        vertices.addVertex((float) point.x, (float) point.y, (float) point.z)
            .setUv(u, v).setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, alpha).setLight(metadata);
    }

    private static void trailVertex(VertexConsumer vertices,double x,double y,double z,float u,float v,int color,float alpha,int metadata) {
        vertices.addVertex((float)x,(float)y,(float)z).setUv(u,v)
            .setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha)
            .setLight(metadata);
    }

    private SoftSpellPaths() {}
}
