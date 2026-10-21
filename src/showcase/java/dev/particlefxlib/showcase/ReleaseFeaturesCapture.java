package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.SharpnessBloom;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcasePlayer;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/** Three effects-only release photos in the existing observatory, with its original camera and lighting. */
final class ReleaseFeaturesCapture {
    private static final String[] FILES={"04-colored-mist.png","05-sharpness-comparison.png","06-sharpness-bloom.png"};
    private static ShowcasePlayer comparison;
    private static SharpnessBloom bloom;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(frame>=FILES.length*180) {
            for(var name:FILES)require(new File(mc.gameDirectory,"screenshots/"+name).isFile(),"Missing release photo: "+name);
            require(count(mc)==0 && ParticleAppearance.sharpness()==1,"Release capture retained particles or changed global appearance");
            LogUtils.getLogger().info("PARTICLE RELEASE FEATURES PASS: 3 effects-only native photos, same observatory/camera/lighting, colored clouds/fog, equal sharpness comparison, mixed-sharpness bloom, finite expiry; no HUD, menus or labels");
            mc.stop();return;
        }
        int scene=frame/180,local=frame%180;
        if(local==0) {
            if(comparison!=null) {comparison.close();comparison=null;}
            if(bloom!=null) {bloom.close();bloom=null;}
            require(count(mc)==0,"Previous release scene did not expire");
            ParticleAppearance.setSharpness(1);
        }
        if(local==10)switch(scene) {
            case 0 -> {
                require(Particles.cloud().color(0x7EDDEB).count(16).size(2.1).stretch(.9,1.2,.8)
                    .puffSize(.75f).opacity(.5f).life(140).growth(.8,1.45).fade(.12,.45)
                    .spread(.009).rise(.012).gravity(-.004f).friction(.98f).sharpness(.7f).seed(11)
                    .spawn(center.add(-3.4,-.4,0))==16,"Cyan cloud rejected");
                require(Particles.cloud().color(0xBA95EC).count(20).size(2.8).stretch(1.15,.3,.8)
                    .puffSize(.8f).opacity(.45f).life(140).growth(.7,1.5).fade(.12,.45)
                    .spread(.008).rise(0).gravity(0).friction(.98f).sharpness(.55f).seed(22)
                    .spawn(center.add(0,-1.2,-.4))==20,"Violet fog rejected");
                require(Particles.cloud().color(0xF4CFA0).count(14).size(1.5).stretch(.7,1.3,.7)
                    .puffSize(.6f).opacity(.5f).life(140).growth(.5,1.8).fade(.12,.45)
                    .spread(.006).rise(.025).gravity(-.008f).friction(.98f).sharpness(1.3f).seed(33)
                    .spawn(center.add(3.4,-.7,0))==14,"Golden fume rejected");
            }
            case 1 -> {comparison=ShowcasePlayer.compare(ShowcaseCatalog.Variant.ORBITS,center);require(comparison.isPlaying(),"Comparison rejected");}
            case 2 -> {bloom=SharpnessBloom.spawn(center);require(bloom.liveParticles()==65,"Bloom rejected");}
        }
        if(local==76) {
            require(mc.screen==null && mc.options.hideGui,"Release photos must contain effects only");
            int expected=scene==0 ? 50 : scene==1 ? 144 : 65;
            require(SoftOrbParticle.ready() && count(mc)==expected,"Missing native release particles");
            Screenshot.grab(mc.gameDirectory,FILES[scene],mc.getMainRenderTarget(),message -> {});
            LogUtils.getLogger().info("PARTICLE RELEASE FEATURE CAPTURE: {}, {} native particles",FILES[scene],expected);
        }
    }
    private static int count(Minecraft mc) {
        int[] count={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())count[0]++;});return count[0];
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("PARTICLE RELEASE CAPTURE FAIL: "+message);}
}
