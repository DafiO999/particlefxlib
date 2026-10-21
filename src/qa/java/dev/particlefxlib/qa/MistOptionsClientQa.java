package dev.particlefxlib.qa;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.SoftOrbRender;
import dev.particlefxlib.api.style.MistStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/** Native checks for the reusable cloud API, then one rendered size/shape/profile comparison. */
final class MistOptionsClientQa {
    private static final Vec3 CENTER=new Vec3(.5,123,.5);
    private static Particles.CloudBuilder seeded;
    private static List<Vec3> initial;

    static void tick(int frame,Minecraft mc) {
        if(frame==1) {
            var legacy=Particles.mist().life(1).opacity(0).spawn(CENTER);
            require(legacy!=null && legacy.mistStyle().equals(MistStyle.DEFAULT),"Legacy default profile changed");
            rejects(()->Particles.cloud().count(33));rejects(()->Particles.cloud().size(-1));
            rejects(()->Particles.cloud().radius(5));rejects(()->Particles.cloud().puffSize(1.51f));
            rejects(()->Particles.cloud().stretch(1,-1,1));rejects(()->Particles.cloud().spread(Double.NaN));
            rejects(()->Particles.cloud().growth(1,3.1));rejects(()->Particles.cloud().fade(-.1,.5));
        }
        if(frame==3) {
            seeded=Particles.cloud().count(8).radius(.8).puffSize(.1f).opacity(0).life(6)
                .growth(.5,.5).spread(0).rise(0).gravity(0).seed(123);
            require(seeded.spawn(CENTER)==8,"Seeded cloud rejected");
        }
        if(frame==4) {
            var p=particles(mc);require(p.size()==8,"Seed probe density mismatch");
            initial=p.stream().map(orb -> orb.getBoundingBox().getCenter()).toList();
        }
        if(frame==5)require(seeded.spawn(CENTER)==8,"Reusable builder rejected");
        if(frame==6) {
            var p=particles(mc);require(p.size()==16,"Reused builder count mismatch");
            for(int i=0;i<8;i++)require(p.get(i+8).getBoundingBox().getCenter().distanceToSqr(initial.get(i))<1e-16,
                "Seeded cloud layout was not repeatable");
            require(seeded.radius(1.6).growth(1.2,1.2).spawn(CENTER)==8,"Changed builder rejected");
        }
        if(frame==7) {
            var p=particles(mc);require(p.size()==24,"Changed cloud density mismatch");
            for(int i=0;i<24;i++)require(p.get(i).mistStyle().startScale()==(i<16 ? .5 : 1.2),
                "Changing the builder modified existing particles");
            for(int i=0;i<8;i++) {
                var point=p.get(i+16).getBoundingBox().getCenter();var before=initial.get(i);
                require(Math.abs(point.x-CENTER.x-2*(before.x-CENTER.x))<1e-8
                    && Math.abs(point.z-CENTER.z-2*(before.z-CENTER.z))<1e-8,"Cloud size did not scale the volume");
            }
        }
        if(frame==14)require(particles(mc).isEmpty(),"Seed probes did not expire");
        if(frame==15) {
            require(Particles.cloud().color(0x83CFEC).count(8).size(.6).puffSize(.26f).life(90)
                .growth(.8,1.1).fade(.08,.4).spread(0).rise(0).gravity(0).seed(1)
                .spawn(CENTER.add(-4,0,0))==8,"Small cloud failed");
            require(Particles.cloud().color(0xB9A1E8).count(12).radius(.8).puffSize(.55f).life(90)
                .growth(.5,1.8).fade(.08,.5).spread(.01).rise(.015).gravity(0).friction(.98f).seed(2)
                .spawn(CENTER)==12,"Growing cloud failed");
            require(Particles.cloud().color(0x72D6CC).count(18).size(2.5).stretch(1.15,.1,.6).puffSize(.5f).life(90)
                .growth(1,1).fade(.08,.5).spread(0).rise(0).gravity(0).sharpness(.7f).seed(3)
                .spawn(CENTER.add(4,-.2,0))==18,"Flat fog failed");
        }
        if(frame==55) {
            require(particles(mc).size()==38 && SoftOrbRender.qaPasses()>0,"Cloud variants failed to render");
            Screenshot.grab(mc.gameDirectory,"particle-mist-options.png",mc.getMainRenderTarget(),message -> {});
            if(System.getProperty("particlefxlib.qa.scene","").equals("optimization"))ShaderOptimizationQa.run(mc);
        }
        if(frame==110)require(particles(mc).isEmpty(),"Configured clouds failed to expire");
        if(frame==115) {
            mc.options.particles().set(ParticleStatus.DECREASED);
            require(Particles.cloud().count(13).life(8).spawn(CENTER)==7,"Reduced density failed");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(Particles.cloud().spawn(CENTER)==0,"Minimal admitted a cloud");
            mc.options.particles().set(ParticleStatus.ALL);
            require(Particles.cloud().spawn(mc.player.position().add(100,0,0))==0,"Distant cloud admitted");
        }
        if(frame==120)for(int i=0;i<12;i++)Particles.cloud().count(32).puffSize(.1f).opacity(0).life(5).spawn(CENTER);
        if(frame==123)require(!particles(mc).isEmpty() && particles(mc).size()<=256,"Clouds bypassed the native cap");
        if(frame==130) {
            require(particles(mc).isEmpty(),"Final cloud cleanup failed");
            LogUtils.getLogger().info("MIST OPTIONS QA PASS: cloud/puff size, count, ellipsoid shape, growth/fade, repeatable seeds, reusable-builder snapshots, finite expiry, Reduced/Minimal/range and native cap");
            mc.stop();
        }
    }

    private static List<SoftOrbParticle> particles(Minecraft mc) {
        var result=new ArrayList<SoftOrbParticle>();
        mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle orb && orb.isAlive())result.add(orb);});
        return result;
    }
    private static void rejects(Runnable call) {
        try {call.run();throw new IllegalStateException("Invalid cloud settings admitted");}
        catch(IllegalArgumentException expected) {}
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("MIST OPTIONS QA FAIL: "+message);}
}
