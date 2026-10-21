package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Real virtual-display slider input, then local material and tour regressions. */
final class AppearanceMenuQa {
    private static final ShowcaseAppearance[] LOOKS={ShowcaseAppearance.DEFAULT,
        new ShowcaseAppearance(.25f,4),new ShowcaseAppearance(4,0),new ShowcaseAppearance(.7f,1.3f)};
    private static final int CASES=ShowcaseCatalog.Variant.values().length+SimpleParticleCatalog.Variant.values().length;
    private static int menuAt=-1,autoAt=-1;
    private static boolean low,high,pixelHigh,keyboardLeft,captured;
    private static SoftOrbParticle unrelated;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(frame==0)LogUtils.getLogger().info("APPEARANCE MENU QA READY: open /particlefx; test Blur min/max, Pixel max, Left then Right, then Play");
        if(autoAt<0) {
            if(mc.screen instanceof ShowcaseDebugMenu menu) {
                var sliders=menu.children().stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast).toList();
                require(sliders.size()==2,"Expected exactly Blur and Pixel sliders");
                if(menuAt<0) {
                    menuAt=frame;
                    require(sliders.get(0).getMessage().getString().equals("Blur: 1.00")
                        && sliders.get(1).getMessage().getString().equals("Pixel: 0.00"),"Wrong default appearance");
                    double scale=mc.getWindow().getGuiScale();
                    for(var s:sliders)LogUtils.getLogger().info("APPEARANCE SLIDER {}: min {}, max {}, y {}",
                        s.getMessage().getString(),(s.getX()+4)*scale,(s.getX()+s.getWidth()-4)*scale,(s.getY()+10)*scale);
                }
                float blur=number(sliders.get(0)),pixel=number(sliders.get(1));
                low|=blur==.25f;high|=blur==4;pixelHigh|=pixel==4;
                keyboardLeft|=pixelHigh && pixel>3.8 && pixel<3.99;
                if(!captured && low && high && pixelHigh && keyboardLeft && blur==4 && pixel==4) {
                    Screenshot.grab(mc.gameDirectory,"particle-debug-menu.png",mc.getMainRenderTarget(),message -> {});
                    var play=button(mc,"play");double scale=mc.getWindow().getGuiScale();
                    LogUtils.getLogger().info("APPEARANCE MENU CAPTURE: bounds and keyboard checked; click Play at {}, {}",
                        (play.getX()+play.getWidth()/2)*scale,(play.getY()+10)*scale);
                    captured=true;
                }
            }
            if(captured && mc.screen==null && ShowcaseDebug.isPlaying())autoAt=frame+5;
            return;
        }
        if(frame==autoAt) {
            check(mc,ShowcaseCatalog.Variant.ORBITS.count,new ShowcaseAppearance(4,4));
            ShowcaseDebug.stop();
            mc.setScreen(new ShowcaseDebugMenu());
            var sliders=mc.screen.children().stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast).toList();
            require(number(sliders.get(0))==4 && number(sliders.get(1))==4,"Reopening reset sliders");
            button(mc,"simple").onPress();
            sliders=mc.screen.children().stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast).toList();
            require(number(sliders.get(0))==4 && number(sliders.get(1))==4,"Category switch reset sliders");
            button(mc,"play").onPress();
        }
        if(frame==autoAt+4) {check(mc,3,new ShowcaseAppearance(4,4));ShowcaseDebug.stop();}
        int t=frame-autoAt-8;if(t<0)return;
        int end=CASES*LOOKS.length*6;
        if(t<end) {
            int index=t/6,which=index%CASES;var look=LOOKS[index/CASES];
            if(t%6==0) {
                var error=which<12 ? ShowcaseDebug.playStyled(ShowcaseCatalog.Variant.values()[which],look,false)
                    : ShowcaseDebug.playSimpleStyled(SimpleParticleCatalog.Variant.values()[which-12],look,false);
                require(error==null,"Custom preview rejected");
            }
            if(t%6==3)check(mc,which<12 ? ShowcaseCatalog.Variant.values()[which].count : 3,look);
            if(t%6==4)ShowcaseDebug.stop();
            return;
        }
        int tail=t-end;
        if(tail==0) {
            unrelated=Particles.orb().life(500).spawn(center.add(0,5,0));
            require(ShowcaseDebug.playStyled(ShowcaseCatalog.Variant.ORBITS,LOOKS[3],true)==null,"Tour rejected");
        }
        if(tail==165)require(particles(mc).size()==1,"Tour gap retained preview particles");
        if(tail==185) {
            var own=particles(mc).stream().filter(p -> p!=unrelated).toList();
            require(own.size()==ShowcaseCatalog.Variant.HELIX.count,"Tour failed to advance");
            own.forEach(p -> checkStyle(p,LOOKS[3]));
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"stop").onPress();mc.screen.onClose();
        }
        if(tail==190) {
            require(unrelated.isAlive() && particles(mc).size()==1,"Stop touched another effect");unrelated.remove();
            require(ParticleAppearance.sharpness()==1 && ParticleAppearance.pixelization()==0,"Preview leaked global appearance");
            require(ShowcaseDebug.playSimpleStyled(SimpleParticleCatalog.Variant.FLOWING,LOOKS[1],true)==null,"Simple tour rejected");
        }
        if(tail==375)check(mc,3,LOOKS[1]);
        if(tail==380)ShowcaseDebug.stop();
        if(tail==385) {
            require(particles(mc).isEmpty(),"Cleanup retained particles");
            LogUtils.getLogger().info("APPEARANCE MENU QA PASS: real slider bounds/keyboard/Play; persisted settings and category; all 12 animations and 9 simple presets at 4 looks; both tours retain settings; scoped Stop; globals unchanged");
            mc.stop();
        }
    }

    private static float number(AbstractSliderButton slider) {return Float.parseFloat(slider.getMessage().getString().split(": ")[1]);}
    private static Button button(Minecraft mc,String key) {
        String label=Component.translatable("particlefxlib.debug."+key).getString();
        return mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }
    private static List<SoftOrbParticle> particles(Minecraft mc) {
        var result=new ArrayList<SoftOrbParticle>();
        mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle orb && orb.isAlive())result.add(orb);});return result;
    }
    private static void check(Minecraft mc,int expected,ShowcaseAppearance look) {
        var p=particles(mc);require(p.size()==expected,"Wrong preview density: "+p.size()+" vs "+expected);p.forEach(orb -> checkStyle(orb,look));
    }
    private static void checkStyle(SoftOrbParticle p,ShowcaseAppearance look) {
        require(Math.abs(p.style().sharpness()-1/look.blur())<1e-6 && p.style().pixelization()==look.pixelization(),
            "Expected sharpness/pixel "+(1/look.blur())+"/"+look.pixelization()+", got "+p.style().sharpness()+"/"+p.style().pixelization());
    }
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("APPEARANCE MENU QA FAIL: "+message);}
}
