package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import dev.particlefxlib.examples.ShowcaseDebug;
import dev.particlefxlib.examples.ShowcaseDebugMenu;
import dev.particlefxlib.examples.ShowcasePlayer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.ClientCommandHandler;
import net.neoforged.neoforge.client.ClientCommandSourceStack;

/** Real menu/Play input, then legacy API modes and equal-motion comparisons. */
final class ShowcaseGalleryQa {
    private static final Variant[] VARIANTS=Variant.values();
    private static final int TEST_SLOT=86,GALLERY_END=VARIANTS.length*TEST_SLOT;
    private static SoftOrbParticle unrelated;
    private static int menuAt=-1,autoStart=-1;
    private static boolean menuCaptured;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(frame==0) {
            ParticleAppearance.setSharpness(1);
            var root=ClientCommandHandler.getDispatcher().getRoot().getChild("particlefx");
            require(root!=null && root.getChildren().isEmpty(),"Animation commands must be replaced by the menu");
            LogUtils.getLogger().info("SHOWCASE MENU QA READY: use /particlefx on the isolated display, then click Play after the menu capture");
        }
        if(autoStart<0) {
            if(mc.screen instanceof ShowcaseDebugMenu menu) {
                if(menuAt<0)menuAt=frame;
                if(!menuCaptured && frame>=menuAt+8) {
                    require(menu.children().stream().filter(Button.class::isInstance).count()==18,"Menu must expose 2 categories, 12 animations and 4 actions");
                    require(menu.children().stream().filter(net.minecraft.client.gui.components.AbstractSliderButton.class::isInstance).count()==2,"Menu must expose Blur and Pixel sliders");
                    for(var variant:VARIANTS)button(menu,variant.title);
                    var play=button(menu,text("play"));double scale=mc.getWindow().getGuiScale();
                    Screenshot.grab(mc.gameDirectory,"particle-debug-menu.png",mc.getMainRenderTarget(),message -> {});
                    LogUtils.getLogger().info("SHOWCASE MENU QA CAPTURE: vanilla menu; Play pixel center {}, {}",
                        Math.round((play.getX()+play.getWidth()/2.)*scale),Math.round((play.getY()+play.getHeight()/2.)*scale));
                    menuCaptured=true;
                }
            }
            if(menuCaptured && mc.screen==null && ShowcaseDebug.isPlaying())autoStart=frame+12;
            return;
        }
        if(frame==autoStart-8)require(nativeParticles(mc).size()==VARIANTS[0].count,"Real Play must default to an original smooth preview");
        if(frame==autoStart-3) {
            stop(mc);
            try {
                var p=mc.player;
                require(ClientCommandHandler.getDispatcher().execute("particlefx",new ClientCommandSourceStack(p,p.position(),p.getRotationVector(),
                    0,p.getName().getString(),p.getDisplayName(),p))==1,"Menu command failed without OP");
            } catch(com.mojang.brigadier.exceptions.CommandSyntaxException e) {throw new IllegalStateException(e);}
        }
        if(frame==autoStart-1) {require(mc.screen instanceof ShowcaseDebugMenu,"Menu opener did not defer correctly");mc.screen.onClose();}
        frame-=autoStart;
        if(frame<0)return;
        if(frame<GALLERY_END) {
            var variant=VARIANTS[frame/TEST_SLOT];int local=frame%TEST_SLOT;
            if(local==0 || local==5 || local==10)start(mc,variant,Mode.values()[local/5],false);
            if(local==3 || local==8 || local==13)require(nativeParticles(mc).size()==variant.count,"Single mode density mismatch: "+variant.id);
            if(local==15)start(mc,variant,null,false);
            if(local==60) {
                var particles=nativeParticles(mc);
                require(particles.size()==variant.count*3,"Wrong comparison density for "+variant.id);
                for(int i=0;i<variant.count;i++) {
                    var left=particles.get(i);var middle=particles.get(i+variant.count);var right=particles.get(i+2*variant.count);
                    var l=left.getBoundingBox().getCenter();var m=middle.getBoundingBox().getCenter();var r=right.getBoundingBox().getCenter();
                    require(Math.abs((m.x-l.x)-ShowcaseCatalog.COMPARISON_SPACING)<1e-5
                        && Math.abs((r.x-m.x)-ShowcaseCatalog.COMPARISON_SPACING)<1e-5
                        && Math.abs(l.y-m.y)<1e-6 && Math.abs(r.y-m.y)<1e-6
                        && Math.abs(l.z-m.z)<1e-5 && Math.abs(r.z-m.z)<1e-5,"Unequal motion in "+variant.id);
                    require(left.qaColor()==middle.qaColor() && right.qaColor()==middle.qaColor()
                        && left.getQuadSize(0)==middle.getQuadSize(0) && right.getQuadSize(0)==middle.getQuadSize(0),
                        "Comparison changed color/size in "+variant.id);
                }
                Screenshot.grab(mc.gameDirectory,"showcase-"+variant.id+"-comparison.png",mc.getMainRenderTarget(),message -> {});
                LogUtils.getLogger().info("SHOWCASE GALLERY CAPTURE {}: {} native particles; standard three-mode poses/colors/sizes match",variant.id,particles.size());
            }
            if(local==75)stop(mc);
            if(local==80)require(nativeParticles(mc).isEmpty(),"Menu Stop retained particles");
            return;
        }
        int tail=frame-GALLERY_END;
        if(tail==0 && System.getProperty("particlefxlib.showcase.scene","").equals("gallery-captures")) {
            LogUtils.getLogger().info("SHOWCASE GALLERY CAPTURES PASS: real menu and Play, menu opener, all 12 themes / 36 modes and standard comparisons");
            mc.stop();return;
        }
        if(tail==0) {
            unrelated=Particles.orb().life(500).spawn(center.add(0,5,0));
            start(mc,Variant.NEBULA,Mode.SHARP,false);
        }
        if(tail==165)require(nativeParticles(mc).size()==1 && unrelated.isAlive(),"Single expiry affected other particles");
        if(tail==170)start(mc,Variant.ORBITS,null,true);
        if(tail==335)require(nativeParticles(mc).size()==1,"Tour must leave a clean gap");
        if(tail==355) {
            require(nativeParticles(mc).size()==VARIANTS[1].count*3+1,"Play All did not advance with the same comparison view");
            stop(mc);
        }
        if(tail==360) {
            require(unrelated.isAlive() && nativeParticles(mc).size()==1,"Menu Stop touched unrelated particles");
            unrelated.remove();mc.options.particles().set(ParticleStatus.DECREASED);start(mc,Variant.ORBITS,null,false);
        }
        if(tail==365) {
            require(nativeParticles(mc).size()==72,"Reduced comparison did not halve all columns");
            stop(mc);mc.options.particles().set(ParticleStatus.MINIMAL);
            mc.setScreen(new ShowcaseDebugMenu());press((ShowcaseDebugMenu)mc.screen,text("play"));
            require(mc.screen instanceof ShowcaseDebugMenu && !ShowcaseDebug.isPlaying(),"Minimal must show a menu error");
            mc.screen.onClose();mc.options.particles().set(ParticleStatus.ALL);
            require(!ShowcasePlayer.compare(Variant.ORBITS,new Vec3(1000,165,0)).isPlaying(),"Distant showcase admitted");
        }
        if(tail==370) {
            require(nativeParticles(mc).isEmpty() && ParticleAppearance.sharpness()==1,"Menu leaked particles or changed engine appearance");
            LogUtils.getLogger().info("SHOWCASE GALLERY QA PASS: vanilla menu, real menu/Play, all 36 variants and 12 standard comparisons, natural expiry, Play All transition/gap, owned Stop, Reduced/Minimal/range checks");
            mc.stop();
        }
    }

    private static void start(Minecraft mc,Variant variant,Mode mode,boolean all) {
        mc.setScreen(null);
        require(ShowcaseDebug.play(variant,mode,all)==null,"Legacy comparison API failed");
        require(mc.screen==null && ShowcaseDebug.isPlaying(),"Menu Play failed for "+variant.id);
    }
    private static void stop(Minecraft mc) {
        mc.setScreen(new ShowcaseDebugMenu());press((ShowcaseDebugMenu)mc.screen,text("stop"));mc.screen.onClose();
        require(!ShowcaseDebug.isPlaying(),"Stop did not release the owned preview");
    }
    private static String text(String key) {return Component.translatable("particlefxlib.debug."+key).getString();}
    private static Button button(ShowcaseDebugMenu menu,String title) {
        return menu.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.getMessage().getString().equals(title)).findFirst().orElseThrow(() -> new IllegalStateException("Missing button: "+title));
    }
    private static void press(ShowcaseDebugMenu menu,String title) {var b=button(menu,title);if(b.active)b.onPress();}
    private static List<SoftOrbParticle> nativeParticles(Minecraft mc) {
        var list=new ArrayList<SoftOrbParticle>();
        mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle orb && orb.isAlive())list.add(orb);});
        require(list.size()<=192,"Showcase exceeded the bounded demo budget");return list;
    }
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("SHOWCASE GALLERY QA FAIL: "+message);}
}
