package dev.particlefxlib.examples;

import dev.particlefxlib.ParticleFXLib;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** Optional menu opener. Animation selection and playback live in the debug menu. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class ExampleCommands {
    @SubscribeEvent public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("particlefx").executes(context -> {
            ShowcaseDebug.requestOpen();
            return 1;
        }));
    }
    private ExampleCommands() {}
}
