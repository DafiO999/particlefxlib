package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.animation.MistCloud;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.TrailStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/** Chosen centered grid: matched materials, then matched clouds. Native photos have no labels. */
final class PixelizationExperiment {
    private static final boolean RELEASE=System.getProperty("particlefxlib.showcase.scene","").equals("release-pixelization");
    private static final float[] VALUES={0,.5f,1,2};
    private static Particles.CloudBuilder probe;
    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        int scene=frame/180,local=frame%180;
        if(scene>=(RELEASE ? 1 : 2)) {
            require(count(mc)==0,"Pixelized particles failed to expire");
            require(ParticleAppearance.pixelization()==0 && ParticleAppearance.sharpness()==1,"Preview changed global appearance");
            if(RELEASE)LogUtils.getLogger().info("PIXELIZATION RELEASE PASS: one native effects-only photo; same observatory/camera/lighting; five materials, smooth/0.5/1/2 columns, builder snapshots, finite expiry; no UI or labels");
            else LogUtils.getLogger().info("PIXELIZATION EXPERIMENT PASS: centered material grid, five materials, smooth/0.5/1/2 columns, matched smooth/1/2 clouds, builder snapshots, finite expiry; no UI or labels");
            mc.stop();return;
        }
        if(local==0) {
            if(RELEASE && !mc.getWindow().isFullscreen())mc.getWindow().toggleFullScreen();
            require(count(mc)==0,"Previous comparison retained particles");
            ParticleAppearance.setPixelization(0);ParticleAppearance.setSharpness(1);
            if(scene==0) {
                probe=Particles.cloud().count(3).life(4).opacity(0).pixelization(1).seed(123);
                require(probe.spawn(center)==3,"Pixelized cloud builder failed");
            }
        }
        if(scene==0 && local==2) {
            probe.pixelization(2);
            mc.particleEngine.iterateParticles(p -> {
                if(p instanceof SoftOrbParticle orb && orb.isAlive())require(orb.style().pixelization()==1,"Builder edit changed an existing puff");
            });
        }
        if(local==10) {
            if(scene==0)for(int row=0;row<5;row++)for(int col=0;col<4;col++)
                mc.particleEngine.add(new Sample(mc,center,row,col));
            else for(int col=0;col<3;col++)for(int i=0;i<12;i++)mc.particleEngine.add(new Puff(mc,center,col,i));
        }
        if(local==70) {
            require(count(mc)==(scene==0 ? 20 : 36),"Missing comparison particles");
            require(mc.options.hideGui && mc.screen==null,"Comparison must contain effects only");
            if(RELEASE)require(mc.getMainRenderTarget().width==1280 && mc.getMainRenderTarget().height==720,"Release photo must be 1280x720");
            String name=RELEASE ? "07-pixelization.png" : scene==0 ? "pixelization-materials.png" : "pixelization-clouds.png";
            Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),message -> {});
            if(RELEASE)LogUtils.getLogger().info("PIXELIZATION RELEASE CAPTURE: {}, 20 native particles, 1280x720",name);
        }
    }
    private static final class Sample extends SoftOrbParticle {
        Sample(Minecraft mc,Vec3 center,int row,int col) {
            super(mc.level,center.x+(col-1.5)*2.5,center.y+(2-row)*1.4+.8,center.z,0,0,0,sprites(),43789+row*97);
            var shape=OrbStyle.Shape.values()[row];
            style(new OrbStyle(shape,shape==OrbStyle.Shape.MIST ? .7f : 1,TrailStyle.NONE).withPixelization(VALUES[col]));
            mistStyle(MistStyle.DEFAULT.withGrowth(1,1).withFade(.08,.2));
            int rgb=new int[]{0x75E9E3,0xC09AFF,0xFFD28A,0xF69ABB,0x87D9D0}[row];
            setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f);quadSize=.6f;lifetime=140;
        }
    }
    private static final class Puff extends SoftOrbParticle {
        Puff(Minecraft mc,Vec3 center,int col,int index) {
            super(mc.level,center.x+(col-1)*3.6,center.y,center.z,0,0,0,sprites(),1234+index*97);
            var offset=MistCloud.DEFAULT.offset(index,.3);
            setPos(x+offset.x(),y+offset.y(),z+offset.z());xo=x;yo=y;zo=z;
            var drift=MistCloud.Motion.DEFAULT.velocity(new MistCloud(12,1).offset(index,.3));
            xd=drift.x();yd=drift.y();zd=drift.z();
            style(OrbStyle.MIST.withOpacity(.5f).withPixelization(col));physics(-.0125f,.94f,false);
            setColor(.63f,.52f,.89f);quadSize=.65f;lifetime=140;
        }
    }
    private static int count(Minecraft mc) {
        int[] n={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())n[0]++;});return n[0];
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("PIXELIZATION QA FAIL: "+message);}
}
