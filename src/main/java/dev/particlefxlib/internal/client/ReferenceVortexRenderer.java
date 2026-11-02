package dev.particlefxlib.internal.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.style.MagicLineStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import net.minecraft.world.phys.Vec3;

/** The reference preview has a broad flowing body, thin eddies and a feathered cyan aura. */
public final class ReferenceVortexRenderer {
    private static int draws;
    public static int qaDraws() {return draws;}
    public static void draw(VertexConsumer out,Vec3 eye,Vec3[] points,MagicLineStyle style,float fade,double ticks,int strand) {
        if(fade<=0)return;
        int last=points.length-1;
        var sides=new Vec3[points.length];var widths=new double[points.length];var limits=new double[points.length];
        var alpha=new float[points.length];
        var distances=new double[points.length];
        for(int i=1;i<=last;i++)distances[i]=distances[i-1]+points[i].distanceTo(points[i-1]);
        for(int i=0;i<=last;i++) {
            double u=i/(double)last;
            var a=points[i].subtract(points[Math.max(0,i-1)]);
            var b=points[Math.min(last,i+1)].subtract(points[i]);
            var tangent=a.add(b).normalize();
            var side=tangent.cross(eye.subtract(points[i])).normalize();
            if(side.lengthSqr()<.01)side=tangent.cross(new Vec3(0,1,0)).normalize();
            if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
            sides[i]=side;
            double bend=Math.sqrt(Math.max(0,(1-a.normalize().dot(b.normalize()))*.5));
            limits[i]=a.length()<1e-6 || b.length()<1e-6 || bend<1e-5 ? 100 : .72*(a.length()+b.length())/(4*bend);
            double entrance=smooth(Math.min(1,u/.055));
            double wave=.94+.06*Math.sin(u*13-ticks*style.speed()*.10+strand);
            widths[i]=ReferenceVortexShape.width(style,strand,u)*entrance*wave;
            alpha[i]=fade*(float)entrance*(strand>=style.strands() ? .45f : 1);
        }
        int metadata=AppearanceData.pack(0,1025,AppearanceData.sharpnessCode(style.sharpness()));
        float pixel=AppearanceData.pixelizationOffset(style.pixelization());
        // Wide joined strips fold around a tight loop. Overlapping soft, camera-facing
        // glow stamps give the aura a continuous falloff without those radial seams.
        if(strand<2)halo(out,eye,points,style,fade*(strand==0 ? .13f : .065f),pixel);
        for(int layer=1;layer<3;layer++) {
            double scale=layer==1 ? 1.35 : strand<2 ? .28 : .16;
            float opacity=layer==1 ? strand<2 ? .88f : .42f : strand<2 ? .76f : .24f;
            int color=layer==2 ? 0xE1FFFF : style.color();
            for(int i=0;i<last;i++) {
                var a=points[i].subtract(eye);var b=points[i+1].subtract(eye);
                var sa=sides[i].scale(Math.min(widths[i]*scale,limits[i]));
                var sb=sides[i+1].scale(Math.min(widths[i+1]*scale,limits[i+1]));
                float v=(float)(distances[i]*2.2-ticks*style.speed()*.18+strand*.71);
                float nextV=(float)(distances[i+1]*2.2-ticks*style.speed()*.18+strand*.71);
                vertex(out,a.subtract(sa),pixel,v,color,alpha[i]*opacity,metadata);
                vertex(out,a.add(sa),pixel+1,v,color,alpha[i]*opacity,metadata);
                vertex(out,b.add(sb),pixel+1,nextV,color,alpha[i+1]*opacity,metadata);
                vertex(out,b.subtract(sb),pixel,nextV,color,alpha[i+1]*opacity,metadata);
            }
        }
        draws++;
    }
    private static void halo(VertexConsumer out,Vec3 eye,Vec3[] points,MagicLineStyle style,float opacity,float pixel) {
        int metadata=AppearanceData.pack(0,1026,AppearanceData.sharpnessCode(style.sharpness()));
        double radius=style.width()*18;
        for(int i=0;i<points.length;i+=3) {
            double u=i/(double)(points.length-1);
            float alpha=opacity*(float)smooth(Math.min(1,u/.06));
            var point=points[i];var normal=eye.subtract(point).normalize();
            var right=new Vec3(0,1,0).cross(normal).normalize();
            if(right.lengthSqr()<.01)right=new Vec3(1,0,0);
            var up=normal.cross(right).normalize().scale(radius);right=right.scale(radius);
            var p=point.subtract(eye);
            vertex(out,p.subtract(right).subtract(up),pixel,1,style.color(),alpha,metadata);
            vertex(out,p.add(right).subtract(up),pixel+1,1,style.color(),alpha,metadata);
            vertex(out,p.add(right).add(up),pixel+1,0,style.color(),alpha,metadata);
            vertex(out,p.subtract(right).add(up),pixel,0,style.color(),alpha,metadata);
        }
    }
    private static double smooth(double t) {return t*t*(3-2*t);}
    private static void vertex(VertexConsumer out,Vec3 p,float u,float v,int color,float alpha,int metadata) {
        out.addVertex((float)p.x,(float)p.y,(float)p.z).setUv(u,v)
            .setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha).setLight(metadata);
    }
    private ReferenceVortexRenderer() {}
}
