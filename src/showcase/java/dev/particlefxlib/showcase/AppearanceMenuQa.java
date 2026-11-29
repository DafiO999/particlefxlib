package dev.particlefxlib.showcase;

import com.mojang.logging.LogUtils;
import dev.particlefxlib.examples.ShowcaseDebugMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The preview menu offers the authored choices and transport controls. */
final class AppearanceMenuQa {
    static void tick(int frame, Minecraft mc, Vec3 center) {
        if (frame != 0) return;
        check(mc);
        LogUtils.getLogger().info("APPEARANCE MENU QA PASS: all categories use fixed artwork");
        mc.stop();
    }

    static void check(Minecraft mc) {
        mc.setScreen(new ShowcaseDebugMenu());
        for (String tab : new String[]{"simple", "experimental", "sprites", "animations"}) {
            String label = Component.translatable("particlefxlib.debug." + tab).getString();
            var button = mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(candidate -> candidate.getMessage().getString().equals(label)).findFirst().orElseThrow();
            if (button.active) button.onPress();
            if (mc.screen.children().stream().anyMatch(AbstractSliderButton.class::isInstance)) {
                throw new IllegalStateException("Particle menu exposed appearance controls in " + tab);
            }
        }
        mc.screen.onClose();
    }
}
