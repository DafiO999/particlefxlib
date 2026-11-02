package dev.particlefxlib.internal.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.style.MagicLineStyle;
import dev.particlefxlib.internal.render.AppearanceData;
import net.minecraft.world.phys.Vec3;

/** Joined Gaussian strips in the existing depth-aware compositor; no particle per segment. */
public final class MagicLineRenderer {
    private static int draws;
    public static int qaDraws() {return draws;}
    public static void draw(VertexConsumer out,Vec3 eye,Vec3[] points,MagicLineStyle style,float fade,double time,int strand) {
        draw(out,eye,points,style,fade,time,strand,false,false);
    }
    public static void draw(VertexConsumer out,Vec3 eye,Vec3[] points,MagicLineStyle style,float fade,double time,int strand,
                            boolean closed,boolean energized) {
        if(fade<=0)return;
        int last=points.length-1;
        var sides=new Vec3[points.length];var widths=new float[points.length];var alpha=new float[points.length];
        var bendLimits=new double[points.length];
        for(int i=0;i<=last;i++) {
            double u=i/(double)last;
            int before=closed ? (i+last-1)%last : Math.max(0,i-1);
            int after=closed ? (i+1)%last : Math.min(last,i+1);
            var tangent=points[after].subtract(points[before]).normalize();
            var incoming=points[i].subtract(points[before]);var outgoing=points[after].subtract(points[i]);
            double a=incoming.length(),b=outgoing.length();
            double bend=Math.sqrt(Math.max(0,(1-incoming.normalize().dot(outgoing.normalize()))*.5));
            // A halo wider than the bend radius folds back through itself and makes radial seams.
            bendLimits[i]=bend<1e-5 || a<1e-6 || b<1e-6 ? Double.MAX_VALUE : .7*(a+b)/(4*bend);
            var side=tangent.cross(eye.subtract(points[i])).normalize();
            if(side.lengthSqr()<.01)side=tangent.cross(new Vec3(0,1,0)).normalize();
            if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
            // Keep adjacent edges aligned when a curve points almost directly into the camera.
            if(i>0 && side.dot(sides[i-1])<0)side=side.scale(-1);
            sides[i]=side;
            double taper=closed ? 1 : Math.pow(Math.max(0,Math.sin(Math.PI*u)),.65);
            double pulse=.78+.22*Math.sin(u*18-time*style.speed()*.14+strand);
            double weight=strand==0 ? 1.9 : strand==1 ? 1.25 : .5+.15*(strand%4);
            if(energized) {
                double distance=(u-time*style.speed()*.013-strand*.23)%1;
                if(distance<0)distance++;
                double flow=Math.exp(-Math.pow((distance-.13)/.13,2));
                pulse=.65+.65*flow;
                weight=closed ? .85 : strand%3==0 ? 1.6 : .85;
                alpha[i]=fade*(float)(Math.min(1,taper*3)*(.45+.55*flow));
            } else alpha[i]=fade*(float)Math.min(1,taper*3);
            widths[i]=style.width()*(float)(taper*pulse*weight);
        }
        int metadata=AppearanceData.pack(0,1024,AppearanceData.sharpnessCode(style.sharpness()));
        float pixel=AppearanceData.pixelizationOffset(style.pixelization());
        for(int layer=0;layer<3;layer++) {
            float scale=layer==0 ? energized ? 11 : 8 : layer==1 ? energized ? 2.3f : 1.7f : .30f;
            float opacity=layer==0 ? energized ? .38f : .24f : layer==1 ? .65f : .9f;
            int color=layer==0 ? style.color() : layer==1 ? pale(style.color(),.35f) : 0xEFFFFF;
            for(int i=0;i<last;i++) {
                var a=points[i].subtract(eye);var b=points[i+1].subtract(eye);
                double wa=widths[i]*scale,wb=widths[i+1]*scale;
                if(energized) {wa=Math.min(wa,bendLimits[i]);wb=Math.min(wb,bendLimits[i+1]);}
                var sa=sides[i].scale(wa);var sb=sides[i+1].scale(wb);
                vertex(out,a.subtract(sa),pixel,color,alpha[i]*opacity,metadata);
                vertex(out,a.add(sa),pixel+1,color,alpha[i]*opacity,metadata);
                vertex(out,b.add(sb),pixel+1,color,alpha[i+1]*opacity,metadata);
                vertex(out,b.subtract(sb),pixel,color,alpha[i+1]*opacity,metadata);
            }
        }
        draws++;
    }
    private static int pale(int rgb,float white) {
        int result=0;
        for(int shift:new int[]{16,8,0})result|=Math.round((rgb>>shift&255)*(1-white)+255*white)<<shift;
        return result;
    }
    private static void vertex(VertexConsumer out,Vec3 point,float u,int color,float alpha,int metadata) {
        out.addVertex((float)point.x,(float)point.y,(float)point.z).setUv(u,0)
            .setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha).setLight(metadata);
    }
    private MagicLineRenderer() {}
}
