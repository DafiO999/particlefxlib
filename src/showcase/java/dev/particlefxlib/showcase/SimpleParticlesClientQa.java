package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.SimpleParticleCatalog;
import dev.particlefxlib.examples.SimpleParticleCatalog.Variant;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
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

/** Real menu/category/Play input, all nine material grids, and scoped lifecycle checks. */
final class SimpleParticlesClientQa {
    private static final Variant[] VARIANTS=Variant.values();
    private static final int SLOT=76,END=VARIANTS.length*SLOT;
    private static int animationsAt=-1,simpleAt=-1,autoStart=-1;
    private static boolean animationsCaptured,simpleCaptured;
    private static SoftOrbParticle unrelated;
    private static ShowcasePlayer extra;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(frame==0) {
            ParticleAppearance.setSharpness(1);
            LogUtils.getLogger().info("SIMPLE PARTICLE QA READY: use /particlefx through the isolated display");
        }
        if(autoStart<0) {
            if(mc.screen instanceof ShowcaseDebugMenu menu) {
                if(find(menu,VARIANTS[0].title)!=null) {
                    if(simpleAt<0)simpleAt=frame;
                    if(!simpleCaptured && frame>=simpleAt+8) {
                        require(menu.children().stream().filter(Button.class::isInstance).count()==15,"Simple menu layout incomplete");
                        for(var variant:VARIANTS)button(menu,variant.title);
                        capture(mc,"particle-simple-menu.png");
                        logPoint(mc,button(menu,text("play")),"SIMPLE MENU QA CAPTURE: click Play");simpleCaptured=true;
                    }
                } else {
                    if(animationsAt<0)animationsAt=frame;
                    if(!animationsCaptured && frame>=animationsAt+8) {
                        require(menu.children().stream().filter(Button.class::isInstance).count()==18,"Animation menu layout incomplete");
                        for(var variant:ShowcaseCatalog.Variant.values())button(menu,variant.title);
                        capture(mc,"particle-debug-menu.png");
                        logPoint(mc,button(menu,text("simple")),"SIMPLE MENU QA NAV: click Simple Particles");animationsCaptured=true;
                    }
                }
            }
            if(simpleCaptured && mc.screen==null && ShowcaseDebug.isPlaying())autoStart=frame+10;
            return;
        }
        if(frame==autoStart-5)require(particles(mc).size()==3,"Real Play must show the three size/color rows");
        if(frame==autoStart-2)stop(mc);
        frame-=autoStart;if(frame<0)return;
        if(frame<END) {
            var variant=VARIANTS[frame/SLOT];int local=frame%SLOT;
            if(local==0 || local==5 || local==10)start(mc,variant,Mode.values()[local/5],false);
            if(local==3 || local==8 || local==13)require(particles(mc).size()==3,"Single mode must preserve the three size/color rows");
            if(local==15)start(mc,variant,null,false);
            if(local==50) {
                var p=particles(mc);require(p.size()==9,"Simple comparison must have nine particles");
                for(int row=0;row<3;row++) {
                    var middle=p.get(3+row);var m=middle.getBoundingBox().getCenter();
                    for(int column=0;column<3;column++) {
                        var orb=p.get(column*3+row);var point=orb.getBoundingBox().getCenter();
                        require(Math.abs(point.x-m.x-(column-1)*SimpleParticleCatalog.COLUMN_GAP)<1e-5
                            && Math.abs(point.y-m.y)<1e-6 && Math.abs(point.z-m.z)<1e-5,"Comparison motion differs across columns");
                        require(orb.qaColor()==SimpleParticleCatalog.color(row) && orb.getQuadSize(0)==middle.getQuadSize(0),
                            "Comparison changed a row's color or size");
                    }
                }
                capture(mc,"particle-simple-"+variant.id+".png");
                LogUtils.getLogger().info("SIMPLE PARTICLE CAPTURE {}: 9 cells, matching column motion/color/size, three size/color rows",variant.id);
            }
            if(local==65)stop(mc);
            if(local==70)require(particles(mc).isEmpty(),"Menu Stop retained simple particles");
            return;
        }
        int tail=frame-END;
        if(tail==0) {unrelated=Particles.orb().life(500).spawn(center.add(0,5,0));start(mc,VARIANTS[0],null,true);}
        if(tail==165)require(particles(mc).size()==1,"Simple tour must leave a clean gap");
        if(tail==185)require(particles(mc).size()==10,"Simple tour did not advance with its comparison view");
        if(tail==190) {
            stop(mc);require(unrelated.isAlive() && particles(mc).size()==1,"Stop touched unrelated particles");unrelated.remove();
            start(mc,VARIANTS[0],Mode.SHARP,true);
        }
        if(tail==195) {
            require(particles(mc).size()==3,"Play All lost its selected sharp view");stop(mc);
            mc.options.particles().set(ParticleStatus.DECREASED);start(mc,Variant.MIST,null,false);
        }
        if(tail==200) {
            require(particles(mc).size()==9,"Decreased must retain one particle in every comparison cell");stop(mc);
            mc.options.particles().set(ParticleStatus.MINIMAL);mc.setScreen(new ShowcaseDebugMenu());
            press((ShowcaseDebugMenu)mc.screen,text("play"));
            require(mc.screen instanceof ShowcaseDebugMenu && !ShowcaseDebug.isPlaying(),"Minimal admitted simple particles");
            mc.screen.onClose();mc.options.particles().set(ParticleStatus.ALL);
        }
        if(tail==205)require(!ShowcasePlayer.compareSimple(Variant.GLOW,new Vec3(1000,165,0)).isPlaying(),"Distant simple grid admitted");
        if(tail==210) {
            start(mc,Variant.GLOW,null,false);
            extra=ShowcasePlayer.play(ShowcaseCatalog.Variant.ORBITS,Mode.NORMAL,center);
            require(extra.isPlaying(),"Simple and animation handles must share the bounded budget");
            require(!ShowcasePlayer.compareSimple(Variant.MIST,center).isPlaying(),"Third handle exceeded the active limit");
        }
        if(tail==215) {require(particles(mc).size()==57,"Mixed simple/animation density mismatch");stop(mc);}
        if(tail==219) {require(extra.isPlaying() && particles(mc).size()==48,"Menu Stop touched the independent animation handle");extra.close();}
        if(tail==225) {
            require(particles(mc).isEmpty() && ParticleAppearance.sharpness()==1,"Simple showcase leaked state");
            LogUtils.getLogger().info("SIMPLE PARTICLE QA PASS: real menu/category/Play, 9 presets, 81 comparison cells, all single modes, Play All gap/transition/view, owned Stop, Decreased/Minimal/range and shared handle budgets");
            mc.stop();
        }
    }

    private static void start(Minecraft mc,Variant variant,Mode mode,boolean all) {
        mc.setScreen(new ShowcaseDebugMenu());var menu=(ShowcaseDebugMenu)mc.screen;
        if(find(menu,VARIANTS[0].title)==null) {press(menu,text("simple"));menu=(ShowcaseDebugMenu)mc.screen;}
        press(menu,variant.title);mc.screen.onClose();
        require(ShowcaseDebug.playSimple(variant,mode,all)==null,"Legacy simple comparison API failed");
        require(mc.screen==null && ShowcaseDebug.isPlaying(),"Simple menu Play failed");
    }
    private static void stop(Minecraft mc) {mc.setScreen(new ShowcaseDebugMenu());press((ShowcaseDebugMenu)mc.screen,text("stop"));mc.screen.onClose();}
    private static void logPoint(Minecraft mc,Button button,String message) {
        double scale=mc.getWindow().getGuiScale();
        LogUtils.getLogger().info("{} at {}, {}",message,Math.round((button.getX()+button.getWidth()/2.)*scale),Math.round((button.getY()+button.getHeight()/2.)*scale));
    }
    private static void capture(Minecraft mc,String name) {Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),message -> {});}
    private static String text(String key) {return Component.translatable("particlefxlib.debug."+key).getString();}
    private static Button find(ShowcaseDebugMenu menu,String title) {
        return menu.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.getMessage().getString().equals(title)).findFirst().orElse(null);
    }
    private static Button button(ShowcaseDebugMenu menu,String title) {return java.util.Objects.requireNonNull(find(menu,title),"Missing button: "+title);}
    private static void press(ShowcaseDebugMenu menu,String title) {var button=button(menu,title);if(button.active)button.onPress();}
    private static List<SoftOrbParticle> particles(Minecraft mc) {
        var result=new ArrayList<SoftOrbParticle>();mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle orb && orb.isAlive())result.add(orb);});return result;
    }
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("SIMPLE PARTICLE QA FAIL: "+message);}
}
