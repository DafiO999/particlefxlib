package dev.particlefxlib.examples;

import com.mojang.blaze3d.platform.InputConstants;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.MagicLines;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/** Owns only the debug menu's preview, without changing the engine's global appearance. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class ShowcaseDebug {
    public static final KeyMapping OPEN_MENU=new KeyMapping("key.particlefxlib.debug",
        InputConstants.Type.KEYSYM,InputConstants.UNKNOWN.getValue(),"key.categories.particlefxlib");
    private static ShowcasePlayer playback;
    private static ExperimentalPreview magicPreview;
    private static SpritePreview spritePreview;
    private static SpriteAttacks attackPreview;
    private static Object level;
    private static boolean openRequested;

    /** Deferred so the chat screen can finish closing before the menu opens. */
    public static void requestOpen() {openRequested=true;}
    public static boolean isPlaying() {
        return playback!=null && playback.isPlaying() || magicPreview!=null && magicPreview.playing || spritePreview!=null
            || attackPreview!=null && attackPreview.isPlaying();
    }
    public static void stop() {
        if(playback!=null) {playback.close();playback=null;}
        if(magicPreview!=null) {magicPreview.close();magicPreview=null;}
        if(spritePreview!=null) {spritePreview.clear();spritePreview=null;}
        if(attackPreview!=null) {attackPreview.close();attackPreview=null;}
    }

    /** Experimental preview using only local Blur/Pixel settings. Null result means success. */
    public static Component playMagicLines(ShowcaseAppearance appearance) {
        return playMagicLines(MagicLinePattern.WAVY,appearance,false);
    }

    /** Legacy overload. The selected preset uses its authored appearance. */
    @Deprecated
    public static Component playMagicLines(MagicLinePattern pattern,ShowcaseAppearance appearance,boolean all) {
        java.util.Objects.requireNonNull(appearance,"appearance");
        return playMagicLines(pattern,all);
    }

    static Component playMagicLines(MagicLinePattern pattern,boolean all) {
        java.util.Objects.requireNonNull(pattern,"pattern");
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !SoftOrbParticle.ready())
            return Component.translatable("particlefxlib.debug.unavailable");
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)
            return Component.translatable("particlefxlib.debug.minimal");
        syncLevel();stop();
        var center=mc.player.getEyePosition().add(mc.player.getLookAngle().scale(ShowcaseCatalog.PREVIEW_DISTANCE));
        magicPreview=new ExperimentalPreview(pattern,center,all);
        if(!magicPreview.playing) {stop();return Component.translatable("particlefxlib.debug.budget");}
        return null;
    }

    /** Legacy mode parameter. Null result means success. */
    public static Component play(Variant variant,Mode mode,boolean all) {
        return play(variant,all);
    }

    public static Component playSimple(SimpleParticleCatalog.Variant variant,Mode mode,boolean all) {
        return playSimple(variant,all);
    }

    static Component play(Variant variant,boolean all) {
        return start(center -> all ? ShowcasePlayer.tour(center) : ShowcasePlayer.play(variant,center));
    }

    static Component playSimple(SimpleParticleCatalog.Variant variant,boolean all) {
        return start(center -> all ? ShowcasePlayer.simpleTour(center) : ShowcasePlayer.playSimple(variant,center));
    }

    /** Legacy preview entry point. Uses the authored appearance. */
    @Deprecated
    public static Component playStyled(Variant variant,ShowcaseAppearance appearance,boolean all) {
        java.util.Objects.requireNonNull(appearance,"appearance");
        return play(variant,all);
    }

    @Deprecated
    public static Component playSimpleStyled(SimpleParticleCatalog.Variant variant,ShowcaseAppearance appearance,boolean all) {
        java.util.Objects.requireNonNull(appearance,"appearance");
        return playSimple(variant,all);
    }

    static Component playSprites(PixelParticle kind,boolean all) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null)return Component.translatable("particlefxlib.debug.unavailable");
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)return Component.translatable("particlefxlib.debug.minimal");
        syncLevel();stop();
        var look=mc.player.getLookAngle();
        var center=mc.player.getEyePosition().add(look.scale(6));
        var right=new Vec3(-look.z,0,look.x).normalize();
        spritePreview=new SpritePreview(all ? List.of(PixelParticle.values()) : List.of(kind),center,
            right.lengthSqr()<.1 ? new Vec3(1,0,0) : right);
        return null;
    }

    static Component playAttacks(SpriteAttacks.Attack attack,boolean all) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null)return Component.translatable("particlefxlib.debug.unavailable");
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)return Component.translatable("particlefxlib.debug.minimal");
        syncLevel();stop();
        var look=mc.player.getLookAngle();
        var center=mc.player.getEyePosition().add(look.scale(8)).add(0,-.35,0);
        var right=new Vec3(-look.z,0,look.x).normalize();
        if(right.lengthSqr()<.1)right=new Vec3(1,0,0);
        var origin=center.subtract(right.scale(2.725));
        var impact=center.add(right.scale(2.725)).add(0,-.12,0);
        attackPreview=all ? SpriteAttacks.tour(origin,impact) : SpriteAttacks.play(attack,origin,impact);
        if(!attackPreview.isPlaying()) {attackPreview=null;return Component.translatable("particlefxlib.debug.budget");}
        return null;
    }

    private static Component start(java.util.function.Function<net.minecraft.world.phys.Vec3,ShowcasePlayer> factory) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || SoftOrbParticle.sprites()==null)
            return Component.translatable("particlefxlib.debug.unavailable");
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)
            return Component.translatable("particlefxlib.debug.minimal");
        syncLevel();stop();
        var center=mc.player.getEyePosition().add(mc.player.getLookAngle().scale(ShowcaseCatalog.PREVIEW_DISTANCE));
        playback=factory.apply(center);
        if(!isPlaying()) {stop();return Component.translatable("particlefxlib.debug.budget");}
        return null;
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();syncLevel();
        if(playback!=null && !playback.isPlaying())playback=null;
        if(magicPreview!=null) {
            magicPreview.tick();
            if(!magicPreview.playing)magicPreview=null;
        }
        if(spritePreview!=null && !spritePreview.tick(mc)) {
            spritePreview.clear();
            spritePreview=null;
        }
        if(attackPreview!=null && !attackPreview.isPlaying())attackPreview=null;
        while(OPEN_MENU.consumeClick())if(mc.screen==null)requestOpen();
        if(openRequested) {
            openRequested=false;
            if(mc.level!=null && mc.player!=null)mc.setScreen(new ShowcaseDebugMenu());
        }
    }

    private static void syncLevel() {
        var current=Minecraft.getInstance().level;
        if(level!=current) {stop();level=current;}
    }

    private static final class SpritePreview {
        private static final int WAVE_TICKS=48;
        private final List<PixelParticle> kinds;
        private final Vec3 center,right;
        private final List<Particle> particles=new ArrayList<>();
        private int age;

        SpritePreview(List<PixelParticle> kinds,Vec3 center,Vec3 right) {
            this.kinds=kinds;this.center=center;this.right=right;
        }

        boolean tick(Minecraft mc) {
            if(mc.player==null || mc.options.particles().get()==ParticleStatus.MINIMAL
                || mc.player.position().distanceToSqr(center)>32*32 || age>=3*WAVE_TICKS)return false;
            if(mc.isPaused())return true;
            if(age++%WAVE_TICKS!=0)return true;
            clear();
            for(int i=0;i<kinds.size();i++) {
                var anchor=center.add(right.scale((i-(kinds.size()-1)/2.0)*1.15));
                var sprite=Particles.pixel(kinds.get(i));
                add(sprite.size(.30f).spawn(anchor));
                if(mc.options.particles().get()==ParticleStatus.DECREASED)continue;
                add(sprite.size(.13f).velocity(right.scale(-.012)).spawn(anchor.add(right.scale(-.26)).add(0,-.19,0)));
                add(sprite.velocity(right.scale(.012)).spawn(anchor.add(right.scale(.27)).add(0,.16,0)));
            }
            return !particles.isEmpty();
        }

        private void add(Particle particle) {if(particle!=null)particles.add(particle);}

        void clear() {
            particles.forEach(Particle::remove);
            particles.clear();
        }
    }

    private static final class ExperimentalPreview {
        private static final MagicLinePattern[] PATTERNS=MagicLinePattern.values();
        private final net.minecraft.world.phys.Vec3 center;
        private final boolean tour;
        private MagicLines effect;
        private boolean playing;
        private int age,index;
        ExperimentalPreview(MagicLinePattern pattern,net.minecraft.world.phys.Vec3 center,boolean tour) {
            this.center=center;this.tour=tour;
            spawn(tour ? PATTERNS[0] : pattern);
        }
        private void spawn(MagicLinePattern pattern) {
            effect=MagicLines.builder().pattern(pattern).spawn(center);
            playing=effect.isPlaying();
        }
        void tick() {
            var mc=Minecraft.getInstance();
            if(mc.player==null || mc.options.particles().get()==ParticleStatus.MINIMAL
                || mc.player.position().distanceToSqr(center)>32*32) {close();return;}
            if(!tour) {if(!effect.isPlaying())close();return;}
            if(mc.isPaused())return;
            if(++age%180==0) {
                effect.close();
                if(++index>=PATTERNS.length) {close();return;}
                spawn(PATTERNS[index]);
            }
        }
        void close() {playing=false;if(effect!=null)effect.close();}
    }

    @EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event) {event.register(OPEN_MENU);}
    }
    private ShowcaseDebug() {}
}
