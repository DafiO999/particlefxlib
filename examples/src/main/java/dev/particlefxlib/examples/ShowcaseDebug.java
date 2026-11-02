package dev.particlefxlib.examples;

import com.mojang.blaze3d.platform.InputConstants;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.MagicLines;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;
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
    private static Object level;
    private static boolean openRequested;

    /** Deferred so the chat screen can finish closing before the menu opens. */
    public static void requestOpen() {openRequested=true;}
    public static boolean isPlaying() {return playback!=null && playback.isPlaying() || magicPreview!=null && magicPreview.playing;}
    public static void stop() {
        if(playback!=null) {playback.close();playback=null;}
        if(magicPreview!=null) {magicPreview.close();magicPreview=null;}
    }

    /** Experimental preview using only local Blur/Pixel settings. Null result means success. */
    public static Component playMagicLines(ShowcaseAppearance appearance) {
        return playMagicLines(MagicLinePattern.WAVY,appearance,false);
    }

    /** Selected experimental preset, or a finite tour of all presets. Null result means success. */
    public static Component playMagicLines(MagicLinePattern pattern,ShowcaseAppearance appearance,boolean all) {
        java.util.Objects.requireNonNull(appearance,"appearance");
        java.util.Objects.requireNonNull(pattern,"pattern");
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !SoftOrbParticle.ready())
            return Component.translatable("particlefxlib.debug.unavailable");
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)
            return Component.translatable("particlefxlib.debug.minimal");
        syncLevel();stop();
        var center=mc.player.getEyePosition().add(mc.player.getLookAngle().scale(ShowcaseCatalog.PREVIEW_DISTANCE));
        magicPreview=new ExperimentalPreview(pattern,appearance,center,all);
        if(!magicPreview.playing) {stop();return Component.translatable("particlefxlib.debug.budget");}
        return null;
    }

    /** Null mode means the standard soft/original/sharp comparison. Null result means success. */
    public static Component play(Variant variant,Mode mode,boolean all) {
        return start(center -> all ? mode==null ? ShowcasePlayer.tour(center) : ShowcasePlayer.tour(mode,center)
            : mode==null ? ShowcasePlayer.compare(variant,center) : ShowcasePlayer.play(variant,mode,center));
    }

    public static Component playSimple(SimpleParticleCatalog.Variant variant,Mode mode,boolean all) {
        return start(center -> all ? mode==null ? ShowcasePlayer.simpleTour(center) : ShowcasePlayer.simpleTour(mode,center)
            : mode==null ? ShowcasePlayer.compareSimple(variant,center) : ShowcasePlayer.playSimple(variant,mode,center));
    }

    /** Slider settings belong only to this preview, including every slot in Play All. */
    public static Component playStyled(Variant variant,ShowcaseAppearance appearance,boolean all) {
        return start(center -> all ? ShowcasePlayer.tour(appearance,center) : ShowcasePlayer.play(variant,appearance,center));
    }

    public static Component playSimpleStyled(SimpleParticleCatalog.Variant variant,ShowcaseAppearance appearance,boolean all) {
        return start(center -> all ? ShowcasePlayer.simpleTour(appearance,center) : ShowcasePlayer.playSimple(variant,appearance,center));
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

    private static final class ExperimentalPreview {
        private static final MagicLinePattern[] PATTERNS=MagicLinePattern.values();
        private final ShowcaseAppearance appearance;
        private final net.minecraft.world.phys.Vec3 center;
        private final boolean tour;
        private MagicLines effect;
        private boolean playing;
        private int age,index;
        ExperimentalPreview(MagicLinePattern pattern,ShowcaseAppearance appearance,net.minecraft.world.phys.Vec3 center,boolean tour) {
            this.appearance=appearance;this.center=center;this.tour=tour;
            spawn(tour ? PATTERNS[0] : pattern);
        }
        private void spawn(MagicLinePattern pattern) {
            effect=MagicLines.builder().pattern(pattern).blur(appearance.blur()).pixelization(appearance.pixelization()).spawn(center);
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
