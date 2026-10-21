package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.AuroraHelix;
import dev.particlefxlib.examples.ShowcaseEffects;
import dev.particlefxlib.examples.StellarBloom;
import java.io.File;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/** Animated versions of the three original observatory screenshots. Development-only. */
final class ShowcaseBannerCapture {
    private static final String[] THEMES={"celestial","aurora","bloom"};
    private static final int[] FRAMES={220,160,160};
    private static final int SLOT=240;
    private static AuroraHelix aurora;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(frame==0)ParticleAppearance.setSharpness(1);
        int index=frame/SLOT,local=frame%SLOT;
        if(index>=THEMES.length) {
            if(local<15)return;
            for(int theme=0;theme<THEMES.length;theme++)for(int i=0;i<FRAMES[theme];i++)
                require(new File(mc.gameDirectory,"screenshots/"+name(THEMES[theme],i)).isFile(),"Missing frame: "+THEMES[theme]+"/"+i);
            require(ParticleAppearance.sharpness()==1,"Capture changed global appearance");
            LogUtils.getLogger().info("CURSEFORGE BANNER CAPTURE PASS: 3 original observatory scenes, 540 native frames, complete lifetimes, original screenshot camera, no overlays");
            mc.stop();return;
        }
        String scene=THEMES[index];
        if(local==0) {
            OrbAnimationEngine.stopAll();if(aurora!=null)aurora.close();
            mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle)p.remove();});
            switch(scene) {
                case "celestial" -> require(OrbAnimationEngine.play(ShowcaseEffects.CELESTIAL_ENGINE,center),"Celestial rejected");
                case "aurora" -> {aurora=AuroraHelix.spawn(center);require(aurora.liveParticles()==128,"Aurora rejected");}
                case "bloom" -> require(OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM,center),"Bloom rejected");
            }
        }
        if(scene.equals("bloom") && local==65)require(StellarBloom.emit(center)>=120,"Bloom burst rejected");
        if(local>=2 && local<FRAMES[index]+2)
            Screenshot.grab(mc.gameDirectory,name(scene,local-2),mc.getMainRenderTarget(),message -> {});
        if(local==95) {
            int[] live={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())live[0]++;});
            require(live[0]>=(scene.equals("aurora") ? 128 : scene.equals("bloom") ? 120 : 100),"Missing native scene particles: "+scene);
        }
        if(local==230) {
            int[] live={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())live[0]++;});
            require(live[0]==0 && OrbAnimationEngine.qaStats()[0]==0,"Scene did not expire: "+scene);
            LogUtils.getLogger().info("CURSEFORGE BANNER RECORDED {}: {} native frames, original observatory view, finite lifecycle",scene,FRAMES[index]);
        }
    }
    private static String name(String theme,int index) {return String.format(Locale.ROOT,"banner-%s-%03d.png",theme,index);}
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("CURSEFORGE BANNER QA FAIL: "+message);}
}
