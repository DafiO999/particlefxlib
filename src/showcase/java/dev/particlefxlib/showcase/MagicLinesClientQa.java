package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.MagicLines;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.MagicLineStyle;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.ShowcaseAppearance;
import dev.particlefxlib.examples.ShowcaseDebug;
import dev.particlefxlib.examples.ShowcaseDebugMenu;
import dev.particlefxlib.internal.client.MagicLineRenderer;
import dev.particlefxlib.internal.client.ReferenceVortexRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Exercises the actual menu, rendered ribbons, finite lifecycle, settings and ownership. */
final class MagicLinesClientQa {
    private static final List<MagicLines> owned=new ArrayList<>();
    private static MagicLines reduced,frozen;
    private static SoftOrbParticle unrelated;
    private static int rendered;
    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(System.getProperty("particlefxlib.showcase.scene","").equals("reference-vortex")) {
            reference(frame,mc,center);return;
        }
        if(System.getProperty("particlefxlib.showcase.scene","").equals("magic-lines-refine")) {
            refine(frame,mc);return;
        }
        if(frame==0) {
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"experimental").onPress();
            button(mc,"bloom_current").onPress();
            require(!button(mc,"experimental").active && !button(mc,"bloom_current").active,"Experimental selection missing");
            require(button(mc,"flower_flow").active && button(mc,"spinning_rings").active && button(mc,"magic_lines").active,"New presets missing");
            require(mc.screen.children().stream().noneMatch(AbstractSliderButton.class::isInstance),"The particle menu exposed appearance controls");
            LogUtils.getLogger().info("MAGIC LINES QA: experimental menu selected");
        }
        if(frame==10)Screenshot.grab(mc.gameDirectory,"particle-magic-lines-menu.png",mc.getMainRenderTarget(),message -> {});
        if(frame==15) {button(mc,"play").onPress();require(mc.screen==null && ShowcaseDebug.isPlaying(),"Menu Play failed");}
        if(frame==75) {
            require(MagicLineRenderer.qaDraws()>100,"Ribbons did not render");
            Screenshot.grab(mc.gameDirectory,"particle-bloom-current.png",mc.getMainRenderTarget(),message -> {});
        }
        if(frame==185) {
            require(!ShowcaseDebug.isPlaying(),"Preview failed to expire");
            unrelated=Particles.orb().life(600).spawn(center.add(0,4,0));
            require(unrelated!=null,"Unrelated particle failed to spawn");
            require(ShowcaseDebug.playMagicLines(new ShowcaseAppearance(4,4))==null,"Styled preview rejected");
        }
        if(frame==195) {
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"stop").onPress();mc.screen.onClose();
            require(!ShowcaseDebug.isPlaying() && unrelated.isAlive(),"Stop touched another effect");
            mc.options.particles().set(ParticleStatus.DECREASED);
            var builder=Particles.magicLines().bloomCurrent().blur(.5f).pixelization(1).seed(999).direction(new Vec3(1,0,0));
            reduced=builder.spawn(center);builder.spinningRings().blur(4).length(10);
            require(reduced.isPlaying() && reduced.pattern()==MagicLinePattern.BLOOM_CURRENT
                && reduced.style().sharpness()==2 && reduced.style().length()==8,"Builder changed an existing effect");
            rendered=MagicLineRenderer.qaDraws();
        }
        if(frame==210) {
            require(MagicLineRenderer.qaDraws()>rendered,"Decreased did not render");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(!MagicLines.spawn(center).isPlaying(),"Minimal admitted ribbons");
        }
        if(frame==215) {
            require(!reduced.isPlaying(),"Minimal failed to clear ribbons");
            mc.options.particles().set(ParticleStatus.ALL);
            require(!MagicLines.spawn(center.add(100,0,0)).isPlaying(),"Distant effect admitted");
            for(var pattern:java.util.Arrays.stream(MagicLinePattern.values()).limit(4).toList()) {var effect=MagicLines.builder().pattern(pattern).life(20).spawn(center);owned.add(effect);require(effect.isPlaying(),"Budget rejected valid effect");}
            require(!MagicLines.spawn(center).isPlaying(),"Concurrent cap exceeded");
        }
        if(frame==240) {
            require(owned.stream().noneMatch(MagicLines::isPlaying),"Short effects failed to expire");
            frozen=MagicLines.builder().spinningRings().speed(0).life(10).direction(new Vec3(0,1,0)).spawn(center);
            require(frozen.isPlaying(),"Vertical frozen effect rejected");
        }
        if(frame==255) {
            require(!frozen.isPlaying(),"Frozen motion disabled expiry");
            frozen.close();frozen.close();
        }
        if(frame==260) {
            owned.forEach(MagicLines::close);ShowcaseDebug.stop();unrelated.remove();
            preview(mc,"flower_flow");rendered=MagicLineRenderer.qaDraws();
        }
        if(frame==310) {
            require(MagicLineRenderer.qaDraws()>rendered,"Flower did not render");
            Screenshot.grab(mc.gameDirectory,"particle-flower-flow.png",mc.getMainRenderTarget(),message -> {});
        }
        if(frame==320) {ShowcaseDebug.stop();preview(mc,"spinning_rings");rendered=MagicLineRenderer.qaDraws();}
        if(frame==370) {
            require(MagicLineRenderer.qaDraws()>rendered,"Rings did not render");
            Screenshot.grab(mc.gameDirectory,"particle-spinning-rings.png",mc.getMainRenderTarget(),message -> {});
        }
        if(frame==380) {
            ShowcaseDebug.stop();unrelated=Particles.orb().life(1000).spawn(center.add(0,4,0));
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"all").onPress();
            require(ShowcaseDebug.isPlaying() && mc.screen==null,"Play All failed");
            LogUtils.getLogger().info("MAGIC LINES QA: captures complete; checking finite full-preset tour");
        }
        int tourEnd=380+MagicLinePattern.values().length*180;
        if(frame>=410 && frame<=tourEnd-150 && (frame-410)%180==0) {
            require(ShowcaseDebug.isPlaying(),"Tour ended before all presets");
            require(MagicLineRenderer.qaDraws()>rendered,"Tour slot did not render");rendered=MagicLineRenderer.qaDraws();
        }
        if(frame==tourEnd+5)require(!ShowcaseDebug.isPlaying(),"Tour failed to finish");
        if(frame==tourEnd+10)require(ShowcaseDebug.playMagicLines(MagicLinePattern.FLOWER_FLOW,ShowcaseAppearance.DEFAULT,true)==null,"Second tour rejected");
        if(frame==tourEnd+15) {
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"stop").onPress();mc.screen.onClose();
            require(!ShowcaseDebug.isPlaying() && unrelated.isAlive(),"Tour Stop touched unrelated particles");
            require(ShowcaseDebug.playMagicLines(MagicLinePattern.BLOOM_CURRENT,ShowcaseAppearance.DEFAULT,true)==null,"Minimal tour setup failed");
            mc.options.particles().set(ParticleStatus.MINIMAL);
        }
        if(frame==tourEnd+20) {
            require(!ShowcaseDebug.isPlaying(),"Minimal retained the tour");
            mc.options.particles().set(ParticleStatus.ALL);unrelated.remove();
            require(ParticleAppearance.sharpness()==1 && ParticleAppearance.pixelization()==0,"Global appearance changed");
            require(MagicLineStyle.DEFAULT.sharpness()==1,"Default style mutated");
            LogUtils.getLogger().info("MAGIC LINES QA PASS: flower petals/current/spinning rings/bloom rendered; full menu/Play/Play All/Stop; finite tour and expiry; immutable pattern/style snapshots; Decreased/Minimal; range; cap; frozen vertical axis; scoped cleanup; globals unchanged");
            mc.stop();
        }
    }
    private static void reference(int frame,Minecraft mc,Vec3 center) {
        if(frame==0) {
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"experimental").onPress();
            require(!button(mc,"reference_vortex").active,"Reference effect must be selected initially");
        }
        if(frame==5)capture(mc,"particle-reference-vortex-menu");
        if(frame==10) {button(mc,"play").onPress();require(ShowcaseDebug.isPlaying(),"Reference Play failed");}
        if(frame==65) {
            require(ReferenceVortexRenderer.qaDraws()>100,"Fluid ribbons did not render");
            capture(mc,"particle-reference-vortex");
        }
        if(frame==180) {
            require(!ShowcaseDebug.isPlaying(),"Reference preview failed to expire");
            unrelated=Particles.orb().life(400).spawn(center.add(0,5,0));
            var builder=Particles.magicLines().referenceVortex().life(12).blur(4).pixelization(4);
            reduced=builder.spawn(center);builder.flowerFlow().blur(1);
            require(reduced.pattern()==MagicLinePattern.REFERENCE_VORTEX && reduced.style().sharpness()==.25f,"Snapshot changed");
        }
        if(frame==195) {
            require(!reduced.isPlaying() && unrelated.isAlive(),"Short styled reference failed expiry or touched another effect");
            mc.options.particles().set(ParticleStatus.DECREASED);
            reduced=Particles.magicLines().referenceVortex().spawn(center);rendered=ReferenceVortexRenderer.qaDraws();
        }
        if(frame==210) {
            require(ReferenceVortexRenderer.qaDraws()>rendered,"Decreased reference failed to render");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(!Particles.magicLines().referenceVortex().spawn(center).isPlaying(),"Minimal reference admitted");
        }
        if(frame==215) {
            require(!reduced.isPlaying(),"Minimal retained reference");mc.options.particles().set(ParticleStatus.ALL);
            require(!Particles.magicLines().referenceVortex().spawn(center.add(100,0,0)).isPlaying(),"Distant reference admitted");
            frozen=Particles.magicLines().referenceVortex().speed(0).life(10).spawn(center);
        }
        if(frame==230) {
            require(!frozen.isPlaying(),"Frozen reference failed to expire");
            require(ShowcaseDebug.playMagicLines(MagicLinePattern.REFERENCE_VORTEX,ShowcaseAppearance.DEFAULT,false)==null,"Second preview rejected");
        }
        if(frame==235) {
            mc.setScreen(new ShowcaseDebugMenu());button(mc,"stop").onPress();mc.screen.onClose();
            require(!ShowcaseDebug.isPlaying() && unrelated.isAlive(),"Reference Stop touched unrelated particles");unrelated.remove();
            require(ParticleAppearance.sharpness()==1 && ParticleAppearance.pixelization()==0,"Reference changed engine appearance");
            LogUtils.getLogger().info("REFERENCE VORTEX QA PASS: menu/Play/Stop; flowing shader and loop/current rendered; expiry; immutable snapshots; Blur/Pixel; Decreased/Minimal; range; frozen lifetime; scoped cleanup");
            mc.stop();
        }
    }

    private static void capture(Minecraft mc,String name) {
        String requested=System.getProperty("particlefxlib.showcase.capture","all");
        if(requested.equals("all") || requested.equals(name)) {
            Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),message -> {});
        }
    }
    private static void refine(int frame,Minecraft mc) {
        if(frame==0)preview(mc,"bloom_current");
        if(frame==60)Screenshot.grab(mc.gameDirectory,"particle-bloom-current.png",mc.getMainRenderTarget(),message -> {});
        if(frame==70) {ShowcaseDebug.stop();preview(mc,"flower_flow");}
        if(frame==120)Screenshot.grab(mc.gameDirectory,"particle-flower-flow.png",mc.getMainRenderTarget(),message -> {});
        if(frame==130) {
            ShowcaseDebug.stop();
            require(MagicLineRenderer.qaDraws()>100,"Refined flowers did not render");
            LogUtils.getLogger().info("MAGIC LINES VISUAL PASS: refined flower and bloom joins rendered, owned effects stopped");
            mc.stop();
        }
    }
    private static void preview(Minecraft mc,String key) {
        mc.setScreen(new ShowcaseDebugMenu());
        if(button(mc,"experimental").active)button(mc,"experimental").onPress();
        button(mc,key).onPress();button(mc,"play").onPress();
        require(mc.screen==null && ShowcaseDebug.isPlaying(),key+" Play failed");
    }
    private static Button button(Minecraft mc,String key) {
        var label=Component.translatable("particlefxlib.debug."+key).getString();
        return mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("MAGIC LINES QA FAIL: "+message);}
    private MagicLinesClientQa() {}
}
