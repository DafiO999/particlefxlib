package dev.particlefxlib.qa;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.examples.ShowcaseDebug;
import dev.particlefxlib.examples.ShowcaseDebugMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.ClientCommandHandler;
import net.neoforged.neoforge.client.ClientCommandSourceStack;

/** The former command fixture now checks the single menu opener and native menu actions. */
final class CommandClientQa {
    static void tick(int frame,Minecraft mc) {
        if(frame==100) {
            var root=ClientCommandHandler.getDispatcher().getRoot().getChild("particlefx");
            require(root!=null && root.getChildren().isEmpty(),"Only the menu opener should remain");
            try {
                var p=mc.player;
                require(ClientCommandHandler.getDispatcher().execute("particlefx",new ClientCommandSourceStack(p,p.position(),p.getRotationVector(),
                    0,p.getName().getString(),p.getDisplayName(),p))==1,"Menu opener failed without OP");
            } catch(com.mojang.brigadier.exceptions.CommandSyntaxException e) {throw new IllegalStateException(e);}
        }
        if(frame==104)require(mc.screen instanceof ShowcaseDebugMenu,"Deferred menu did not open");
        if(frame==106)press(mc,"play");
        if(frame==112)require(count(mc)==144 && ShowcaseDebug.isPlaying(),"Menu must default to a three-mode comparison");
        if(frame==120)mc.setScreen(new ShowcaseDebugMenu());
        if(frame==124)press(mc,"stop");
        if(frame==128) {
            require(count(mc)==0 && !ShowcaseDebug.isPlaying(),"Menu Stop retained particles");
            Screenshot.grab(mc.gameDirectory,"particle-debug-menu.png",mc.getMainRenderTarget(),message -> {});
        }
        if(frame==130) {press(mc,"sharp");press(mc,"all");}
        if(frame==136)require(count(mc)==48,"Play All must preserve the selected single sharp view");
        if(frame==140)mc.setScreen(new ShowcaseDebugMenu());
        if(frame==142)press(mc,"stop");
        if(frame==145) {
            mc.options.particles().set(net.minecraft.client.ParticleStatus.MINIMAL);press(mc,"play");
            require(mc.screen instanceof ShowcaseDebugMenu && !ShowcaseDebug.isPlaying(),"Minimal must stay in the menu");
            mc.options.particles().set(net.minecraft.client.ParticleStatus.ALL);
        }
        if(frame==150) {
            require(count(mc)==0,"Final menu cleanup retained particles");
            LogUtils.getLogger().info("PARTICLE COMMAND QA PASS: single menu opener without OP, vanilla menu, default comparison, selected-view Play All, owned Stop, Minimal menu error");
            mc.stop();
        }
    }
    private static void press(Minecraft mc,String key) {
        String label=Component.translatable("particlefxlib.debug."+key).getString();
        var button=mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
        require(button.active,"Inactive menu action");button.onPress();
    }
    private static int count(Minecraft mc) {
        int[] n={0};mc.particleEngine.iterateParticles(p -> {if(p instanceof SoftOrbParticle && p.isAlive())n[0]++;});return n[0];
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("PARTICLE MENU QA FAIL: "+message);}
}
