package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.client.OrbAnimationEngine;
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.client.SoftSpellPaths;
import dev.particlefxlib.examples.AuroraHelix;
import dev.particlefxlib.examples.ShowcaseEffects;
import dev.particlefxlib.examples.StellarBloom;
import dev.particlefxlib.examples.SharpnessBloom;
import dev.particlefxlib.examples.ShowcaseDebug;
import dev.particlefxlib.examples.ShowcaseDebugMenu;
import dev.particlefxlib.examples.SpriteAttacks;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.internal.client.PixelSpriteParticle;
import java.util.List;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Native screenshot fixture only. Builds an observatory and plays the reusable example sources. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class ShowcaseClient {
    private static final boolean BANNER=System.getProperty("particlefxlib.showcase.scene","").equals("banner");
    private static final Vec3 CENTER=new Vec3(.5,164.4,.5), CAMERA=new Vec3(.5,161,13.5);
    private static boolean booted,created,started;
    private static volatile boolean ready;
    private static int tick,captures;
    private static AuroraHelix aurora;
    private static SharpnessBloom sharpnessBloom;
    private static net.minecraft.client.particle.Particle independentSprite;
    private static SpriteAttacks attackProbe;
    private static final List<String> SCENES=switch(System.getProperty("particlefxlib.showcase.scene","all")) {
        case "all" -> List.of("celestial","aurora","bloom");
        case "celestial" -> List.of("celestial");case "aurora" -> List.of("aurora");case "bloom" -> List.of("bloom");
        case "sharpness" -> List.of("sharpness");
        case "banner" -> List.of("banner");
        case "simple" -> List.of("simple");
        case "sprites" -> List.of("sprites");
        case "sprite-attacks" -> List.of("sprite-attacks");
        case "release" -> List.of("release");
        case "particle-art", "pixelization", "release-pixelization" -> List.of("particle-art");
        case "appearance-menu" -> List.of("appearance-menu");
        case "magic-lines", "magic-lines-refine", "reference-vortex" -> List.of("magic-lines");
        case "emitters" -> List.of("emitters");
        case "emitter-controls" -> List.of("emitter-controls");
        case "surfaces" -> List.of("surfaces");
        case "gallery", "gallery-captures" -> List.of("gallery");
        default -> throw new IllegalArgumentException("Unknown particle showcase scene");
    };

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("particlefxlib.showcase"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen instanceof AccessibilityOnboardingScreen screen)click(screen.children(),"gui.continue");
        if(!booted && mc.screen instanceof TitleScreen) {
            booted=true;mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);
            CreateWorldScreen.openFresh(mc,mc.screen);
        }
        if(!created && mc.screen instanceof CreateWorldScreen screen) {
            created=true;
            screen.getUiState().setName("ParticleFXLib Release Showcase");
            screen.getUiState().setSeed("437898123");
            screen.getUiState().setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            screen.getUiState().setAllowCommands(true);screen.getUiState().setGenerateStructures(false);
            click(screen.children(),"selectWorld.create");
        }
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
        if(!started) {
            started=true;
            mc.getSingleplayerServer().execute(() -> {
                var server=mc.getSingleplayerServer();var player=server.getPlayerList().getPlayers().getFirst();
                var level=player.serverLevel();
                level.setDayTime(17000);level.setWeatherParameters(6000,0,false,false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);
                level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,server);
                observatory(level);
                player.setGameMode(GameType.CREATIVE);player.getInventory().clearContent();
                player.teleportTo(CAMERA.x,CAMERA.y,CAMERA.z);player.containerMenu.broadcastChanges();ready=true;
            });
        }
        if(!ready || mc.player.distanceToSqr(CAMERA)>.25)return;
        if(mc.screen!=null && !(mc.screen instanceof dev.particlefxlib.examples.ShowcaseDebugMenu))return;
        if(tick==0) {
            mc.options.hideGui=true;mc.options.bobView().set(false);mc.options.fov().set(60);
            mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.particles().set(ParticleStatus.ALL);
            mc.options.graphicsMode().set(GraphicsStatus.FANCY);mc.options.cloudStatus().set(CloudStatus.OFF);
            mc.options.gamma().set(.65);mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,720);
            mc.levelRenderer.allChanged();
        }
        mc.player.lookAt(EntityAnchorArgument.Anchor.EYES,CENTER);
        if(SCENES.equals(List.of("magic-lines"))) {
            MagicLinesClientQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("surfaces"))) {
            SurfaceReleaseQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("emitters")) || SCENES.equals(List.of("emitter-controls"))) {
            EmitterUpdateQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("appearance-menu"))) {
            AppearanceMenuQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("particle-art"))) {
            PixelizationExperiment.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("release"))) {
            ReleaseFeaturesCapture.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("simple"))) {
            SimpleParticlesClientQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("sprites"))) {
            sprites(tick++-100,mc);
            return;
        }
        if(SCENES.equals(List.of("sprite-attacks"))) {
            spriteAttacks(tick++-100,mc);
            return;
        }
        if(BANNER) {
            ShowcaseBannerCapture.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("gallery"))) {
            ShowcaseGalleryQa.tick(tick++-100,mc,CENTER);
            return;
        }
        if(SCENES.equals(List.of("sharpness"))) {
            sharpness(tick++-100,mc);
            return;
        }
        int sceneIndex=tick/220,frame=tick++%220;
        if(sceneIndex>=SCENES.size()) {
            require(captures==SCENES.size(),"A showcase capture is missing");
            LogUtils.getLogger().info("PARTICLE SHOWCASE PASS: {} native scenes, public API examples, styles, continuous trails and finite lifecycle",captures);
            mc.stop();return;
        }
        String scene=SCENES.get(sceneIndex);
        if(frame==0)clear(mc);
        if(frame==10)switch(scene) {
            case "celestial" -> require(OrbAnimationEngine.play(ShowcaseEffects.CELESTIAL_ENGINE,CENTER),"Celestial engine rejected");
            case "aurora" -> aurora=AuroraHelix.spawn(CENTER);
            case "bloom" -> require(OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM,CENTER),"Stellar bloom rejected");
        }
        if(scene.equals("bloom") && frame==75)require(StellarBloom.emit(CENTER)>=120,"Stellar emitter was culled");
        int captureFrame=scene.equals("bloom") ? 95 : 75;
        if(frame==captureFrame) {
            int[] live={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())live[0]++;});
            require(SoftOrbParticle.ready() && SoftSpellPaths.qaTrailDraws()>0 && live[0]>=70,"Scene failed to render native particles/trails: "+scene+" count="+live[0]);
            String file=switch(scene) {case "celestial" -> "01-celestial-engine.png";case "aurora" -> "02-aurora-helix.png";default -> "03-stellar-bloom.png";};
            Screenshot.grab(mc.gameDirectory,file,mc.getMainRenderTarget(),message ->
                LogUtils.getLogger().info("PARTICLE SHOWCASE screenshot: {}",message.getString()));
            captures++;LogUtils.getLogger().info("PARTICLE SHOWCASE CAPTURE {}: {} live native particles",scene,live[0]);
        }
        if(frame==219) {
            require(OrbAnimationEngine.qaStats()[0]==0,"Timed example did not expire: "+scene);
            require(aurora==null || aurora.liveParticles()==0,"Aurora did not expire");
        }
    }

    private static void sprites(int frame,Minecraft mc) {
        if(frame==0) {
            mc.setScreen(new ShowcaseDebugMenu());
            pressPreviewButton(mc,"sprites");
            pressPreviewButton(mc,"all");
            require(mc.screen==null && ShowcaseDebug.isPlaying(),"Sprite preview did not start");
        }
        if(frame==10) {
            require(liveSprites(mc)==12,"Expected three sprites per preset");
            Screenshot.grab(mc.gameDirectory,"particle-pixel-sprites.png",mc.getMainRenderTarget(),message ->
                LogUtils.getLogger().info("PIXEL SPRITES QA screenshot: {}",message.getString()));
        }
        if(frame==18) {
            independentSprite=Particles.pixel(PixelParticle.CINDER).life(12).spawn(CENTER);
            require(independentSprite!=null && independentSprite.getLifetime()==12,"Pixel API did not apply lifetime");
            mc.setScreen(new ShowcaseDebugMenu());
            pressPreviewButton(mc,"stop");
            mc.screen.onClose();
        }
        if(frame==22)require(!ShowcaseDebug.isPlaying() && independentSprite.isAlive() && liveSprites(mc)==1,
            "Stop did not isolate preview particles");
        if(frame==36) {
            require(!independentSprite.isAlive() && liveSprites(mc)==0,"Pixel sprite did not expire");
            LogUtils.getLogger().info("PIXEL SPRITES QA PASS: all four presets, native particle count, scoped Stop and lifetime");
            mc.stop();
        }
    }

    private static void spriteAttacks(int frame, Minecraft mc) {
        var origin=CENTER.add(-2.725,0,5);
        var impact=CENTER.add(2.725,-.12,5);
        if(frame==0) {
            mc.setScreen(new ShowcaseDebugMenu());
            pressPreviewButton(mc,"sprites");
            pressPreviewButton(mc,"attack.cinder_fan");
            pressPreviewButton(mc,"play");
            require(mc.screen==null && ShowcaseDebug.isPlaying(),"Attack demo did not start from the menu");
        }
        if(frame==8)require(liveSprites(mc)>0,"Menu attack did not spawn native sprites");
        if(frame==10) {
            attackProbe=SpriteAttacks.play(SpriteAttacks.Attack.FROST_VOLLEY,origin,impact);
            require(attackProbe.isPlaying(),"Independent frost volley rejected");
            mc.setScreen(new ShowcaseDebugMenu());
            pressPreviewButton(mc,"stop");
            mc.screen.onClose();
        }
        if(frame==17) {
            require(!ShowcaseDebug.isPlaying() && attackProbe.isPlaying() && liveSprites(mc)>0,
                "Menu Stop removed the independent attack");
            attackProbe.close();
            mc.options.particles().set(ParticleStatus.DECREASED);
        }
        if(frame==22)attackProbe=SpriteAttacks.tour(origin,impact);
        if(frame>=30 && frame<=156 && (frame-30)%42==0) {
            var attack=SpriteAttacks.Attack.values()[(frame-30)/42];
            require(attackProbe.isPlaying() && attackProbe.attack()==attack && liveSprites(mc)>0,
                "Attack tour skipped "+attack);
        }
        if(frame==195) {
            require(!attackProbe.isPlaying() && liveSprites(mc)==0,"Attack tour leaked sprites");
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(!SpriteAttacks.play(SpriteAttacks.Attack.RUNE_BREAK,origin,impact).isPlaying(),"Minimal admitted an attack");
            mc.options.particles().set(ParticleStatus.ALL);
            LogUtils.getLogger().info("SPRITE ATTACKS QA PASS: menu playback and scoped Stop, all four tour moves, density and expiry");
            mc.stop();
        }
    }

    private static void pressPreviewButton(Minecraft mc,String key) {
        String label=Component.translatable("particlefxlib.debug."+key).getString();
        var button=mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.active && b.getMessage().getString().equals(label)).findFirst().orElseThrow();
        button.onPress();
    }

    private static int liveSprites(Minecraft mc) {
        int[] live={0};
        mc.particleEngine.iterateParticles(p -> {if(p instanceof PixelSpriteParticle && p.isAlive())live[0]++;});
        return live[0];
    }

    private static void sharpness(int frame,Minecraft mc) {
        if(frame<0)return; // Finish the observatory's terrain meshes before recording.
        if(frame==0) {clear(mc);ParticleAppearance.setSharpness(1);}
        if(frame==60) {
            sharpnessBloom=SharpnessBloom.spawn(CENTER);
            require(sharpnessBloom.liveParticles()==65,"Sharpness bloom did not submit all 65 particles");
        }
        if(frame>=50 && frame<210 && frame%2==0) {
            String name=String.format(java.util.Locale.ROOT,"sharpness-bloom-%03d.png",(frame-50)/2);
            Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),message -> {});
        }
        if(frame==125) {
            int[] live={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())live[0]++;});
            require(live[0]==65 && SoftSpellPaths.qaTrailDraws()>0,"Sharpness bloom did not render its particles/wakes");
            Screenshot.grab(mc.gameDirectory,"04-sharpness-bloom.png",mc.getMainRenderTarget(),message -> {});
            LogUtils.getLogger().info("SHARPNESS BLOOM CAPTURE: {} native particles, soft mist, 0.5–3.5 sweep and crisp sparks",live[0]);
        }
        if(frame==220) {
            require(sharpnessBloom!=null && sharpnessBloom.liveParticles()==0,"Sharpness bloom did not expire");
            mc.options.particles().set(ParticleStatus.DECREASED);
            var reduced=SharpnessBloom.spawn(CENTER);
            require(reduced.liveParticles()==33,"Reduced bloom density failed");reduced.close();
            mc.options.particles().set(ParticleStatus.MINIMAL);
            require(SharpnessBloom.spawn(CENTER).liveParticles()==0,"Minimal admitted the bloom");
            mc.options.particles().set(ParticleStatus.ALL);
            require(SharpnessBloom.spawn(mc.player.position().add(100,0,0)).liveParticles()==0,"Distant bloom admitted");
        }
        if(frame==240) {
            for(int i=0;i<80;i++) require(new java.io.File(mc.gameDirectory,
                String.format(java.util.Locale.ROOT,"screenshots/sharpness-bloom-%03d.png",i)).isFile(),"Missing GIF frame: "+i);
            require(ParticleAppearance.sharpness()==1,"Example changed engine appearance");
            LogUtils.getLogger().info("SHARPNESS BLOOM PASS: 80 native GIF frames at 10 fps, finite lifecycle, Reduced/Minimal and distance culling");
            mc.stop();
        }
    }

    private static void observatory(ServerLevel level) {
        for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++) {
            double radius=Math.hypot(x,z);if(radius>16)continue;
            for(int y=161;y<=172;y++)put(level,x,y,z,Blocks.AIR);
            put(level,x,158,z,Blocks.DEEPSLATE_BRICKS);
            put(level,x,159,z,Blocks.POLISHED_DEEPSLATE);
            Block floor=radius>15 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES;
            if(Math.abs(radius-6.6)<.38 || Math.abs(radius-12.6)<.32)floor=Blocks.WAXED_OXIDIZED_COPPER;
            if(Math.abs(radius-10)<.35)floor=Blocks.POLISHED_BLACKSTONE;
            if(radius<4.4) {floor=Blocks.WATER;put(level,x,159,z,(x*x+z*z)%7==0 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE_BRICKS);}
            if(radius>10.5 && radius<11.6 && (Math.abs(x)%4==0 || Math.abs(z)%4==0)) {
                floor=Blocks.CYAN_STAINED_GLASS;put(level,x,159,z,Blocks.SEA_LANTERN);
            }
            if(radius>5 && radius<13 && (x==0 || z==0))floor=Blocks.CALCITE;
            put(level,x,160,z,floor);
        }
        for(int side:new int[]{-1,1}) {
            for(int y=161;y<=166;y++)put(level,side*7,y,-6,Blocks.DEEPSLATE_BRICKS);
            put(level,side*7,167,-6,Blocks.AMETHYST_BLOCK);
            put(level,side*7,168,-6,Blocks.SEA_LANTERN);
            for(int z:new int[]{-1,7}) {
                for(int y=161;y<=163;y++)put(level,side*11,y,z,Blocks.POLISHED_BASALT);
                put(level,side*11,164,z,Blocks.AMETHYST_BLOCK);
                put(level,side*11,165,z,Blocks.END_ROD);
            }
        }
        for(int i=0;i<=64;i++) {
            double angle=i*Math.PI/64;
            int x=(int)Math.round(7*Math.cos(angle)),y=161+(int)Math.round(7*Math.sin(angle));
            put(level,x,y,-6,Blocks.POLISHED_DEEPSLATE);
            if(i%8==0)put(level,x,y,-7,Blocks.WAXED_OXIDIZED_COPPER);
        }
    }
    private static void put(ServerLevel level,int x,int y,int z,Block block) {
        level.setBlock(new BlockPos(x,y,z),block.defaultBlockState(),2);
    }
    private static void click(List<? extends net.minecraft.client.gui.components.events.GuiEventListener> children,String key) {
        children.stream().filter(widget -> widget instanceof Button b && b.getMessage().getString().equals(Component.translatable(key).getString()))
            .map(widget -> (Button)widget).findFirst().orElseThrow().onPress();
    }
    private static void clear(Minecraft mc) {
        OrbAnimationEngine.stopAll();if(aurora!=null){aurora.close();aurora=null;}
        if(sharpnessBloom!=null){sharpnessBloom.close();sharpnessBloom=null;}
        mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle)p.remove();});
    }
    private static void require(boolean value,String message) {if(!value)throw new IllegalStateException("PARTICLE SHOWCASE FAIL: "+message);}
    private ShowcaseClient() {}
}
