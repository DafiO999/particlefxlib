package dev.particlefxlib.api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.animation.OrbTrail;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;

/** Joined, fading paths: the orb sprite for spells and Gaussian cross-sections for motion wakes. */
public final class SoftSpellPaths {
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
        if (history.size()<3 || !history.hasMotion() || opacity<=.001f || width<=0 || ticks<=0 || SoftOrbParticle.sprites()==null) return false;
        final int count=16;
        double span=Math.min(ticks,history.size()-2+partial);
        var points=new Vec3[count];
        double length=0;
        for (int i=0;i<count;i++) {
            var point=history.sample(partial,span*(1-i/(double)(count-1)));
            points[i]=new Vec3(point.x(),point.y(),point.z());
            if(i>0)length+=points[i].distanceTo(points[i-1]);
        }
        if(length<.015) return false;
        opacity*=Math.min(1,length/Math.max(.04,width*2));
        var edges=new Vec3[count];
        for(int i=0;i<count;i++) {
            double t=i/(double)(count-1);
            var tangent=points[Math.min(count-1,i+1)].subtract(points[Math.max(0,i-1)]).normalize();
            edges[i]=edge(tangent,eye.subtract(points[i])).scale(width*Math.sqrt(t));
        }
        for(int i=0;i<count-1;i++) {
            var a=points[i].subtract(eye);var b=points[i+1].subtract(eye);
            float alphaA=opacity*(float)Math.pow(i/(double)(count-1),taper);
            float alphaB=opacity*(float)Math.pow((i+1)/(double)(count-1),taper);
            trailVertex(vertices,a.subtract(edges[i]),0,color,alphaA);
            trailVertex(vertices,a.add(edges[i]),1,color,alphaA);
            trailVertex(vertices,b.add(edges[i+1]),1,color,alphaB);
            trailVertex(vertices,b.subtract(edges[i+1]),0,color,alphaB);
        }
        trailDraws++;
        return true;
    }

    public static void path(VertexConsumer vertices, Vec3 eye, List<Vec3> points, float width,
                     int color, float opacity, boolean closed) {
        var sprites = SoftOrbParticle.sprites();
        if (sprites == null || points.size() < 2 || opacity <= 0) return;
        var sprite = sprites.get(0, 1);
        float middleV = (sprite.getV0() + sprite.getV1()) * .5f;
        int count = points.size();
        var edges = new Vec3[count];
        for (int i = 0; i < count; i++) {
            Vec3 before = points.get(closed ? Math.floorMod(i - 1, count) : Math.max(0, i - 1));
            Vec3 after = points.get(closed ? (i + 1) % count : Math.min(count - 1, i + 1));
            Vec3 tangent = after.subtract(before).normalize();
            edges[i] = edge(tangent,eye.subtract(points.get(i))).scale(width);
        }
        // Sample the same feathered cross-section along the whole path. Joined vertices
        // avoid the hard corners and bright overlap seams of separate lightning strips.
        for (int i = 0; i < (closed ? count : count - 1); i++) {
            int next = (i + 1) % count;
            Vec3 a = points.get(i).subtract(eye), b = points.get(next).subtract(eye);
            float alphaA = opacity * (closed ? 1 : Math.min(1, Math.min(i, count - 1 - i) / 2f));
            float alphaB = opacity * (closed ? 1 : Math.min(1, Math.min(next, count - 1 - next) / 2f));
            vertex(vertices, a.subtract(edges[i]), sprite.getU0(), middleV, color, alphaA);
            vertex(vertices, a.add(edges[i]), sprite.getU1(), middleV, color, alphaA);
            vertex(vertices, b.add(edges[next]), sprite.getU1(), middleV, color, alphaB);
            vertex(vertices, b.subtract(edges[next]), sprite.getU0(), middleV, color, alphaB);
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

    private static void vertex(VertexConsumer vertices, Vec3 point, float u, float v, int color, float alpha) {
        vertices.addVertex((float) point.x, (float) point.y, (float) point.z)
            .setUv(u, v).setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, alpha).setLight(LightTexture.FULL_BRIGHT);
    }

    private static void trailVertex(VertexConsumer vertices,Vec3 point,float u,int color,float alpha) {
        vertices.addVertex((float)point.x,(float)point.y,(float)point.z).setUv(u,0)
            .setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha)
            .setLight(1024<<16);
    }

    private SoftSpellPaths() {}
}
