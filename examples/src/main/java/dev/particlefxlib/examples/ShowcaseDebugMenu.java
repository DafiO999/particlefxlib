package dev.particlefxlib.examples;

import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Vanilla screen, background, buttons, tooltips and keyboard navigation. No world-space labels. */
public final class ShowcaseDebugMenu extends Screen {
    private static Variant selected=Variant.ORBITS;
    private static SimpleParticleCatalog.Variant selectedSimple=SimpleParticleCatalog.Variant.FLOWING;
    private static MagicLinePattern selectedExperimental=MagicLinePattern.REFERENCE_VORTEX;
    private static PixelParticle selectedSprite=PixelParticle.CINDER;
    private static SpriteAttacks.Attack selectedAttack;
    private enum Category {
        ANIMATIONS("animations"), SIMPLE("simple"), EXPERIMENTAL("experimental"), SPRITES("sprites");

        private final String key;
        Category(String key) {this.key=key;}
    }
    private static Category category=Category.ANIMATIONS;
    private final List<Button> themes=new ArrayList<>();
    private Button stop;
    private Component error;
    private int top;
    private int actionsY;

    public ShowcaseDebugMenu() {super(Component.translatable("particlefxlib.debug.title"));}

    @Override protected void init() {
        themes.clear();
        int span=Math.min(310,width-16),left=(width-span)/2,gap=6;
        int half=(span-gap)/2,quarter=(span-gap*3)/4,third=(span-gap*2)/3;
        top=(height-236)/2+44;
        int tabX=left;
        for(var tab:Category.values()) {
            int tabWidth=quarter+switch(tab) {case SIMPLE -> 9;case SPRITES -> -9;default -> 0;};
            addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug."+tab.key),
                b -> {category=tab;rebuildWidgets();}).bounds(tabX,top-26,tabWidth,20).build()).active=category!=tab;
            tabX+=tabWidth+gap;
        }
        if(category==Category.SPRITES) {
            for(var kind:PixelParticle.values()) {
                int index=kind.ordinal();
                String key="particlefxlib.debug.sprite."+kind.name().toLowerCase(Locale.ROOT);
                themes.add(addRenderableWidget(Button.builder(Component.translatable(key),b -> {selectedSprite=kind;selectedAttack=null;refresh();})
                    .bounds(left+(index%2)*(half+gap),top+(index/2)*22,half,20)
                    .tooltip(Tooltip.create(Component.translatable(key+".help"))).build()));
            }
            for(var attack:SpriteAttacks.Attack.values()) {
                int index=attack.ordinal();
                String key="particlefxlib.debug.attack."+attack.name().toLowerCase(Locale.ROOT);
                themes.add(addRenderableWidget(Button.builder(Component.translatable(key),b -> {selectedAttack=attack;refresh();})
                    .bounds(left+(index%2)*(half+gap),top+64+(index/2)*22,half,20)
                    .tooltip(Tooltip.create(Component.translatable(key+".help"))).build()));
            }
        }
        else if(category==Category.EXPERIMENTAL) {
            for(var pattern:MagicLinePattern.values()) {
                int index=pattern.ordinal();
                themes.add(addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug."+pattern.key()),
                        b -> {selectedExperimental=pattern;refresh();})
                    .bounds(left+(index%2)*(half+gap),top+(index/2)*22,half,20)
                    .tooltip(Tooltip.create(Component.translatable("particlefxlib.debug."+pattern.key()+".help"))).build()));
            }
        }
        else if(category==Category.SIMPLE)for(var variant:SimpleParticleCatalog.Variant.values()) {
            int index=variant.ordinal();
            themes.add(addRenderableWidget(Button.builder(Component.literal(variant.title),b -> {selectedSimple=variant;refresh();})
                .bounds(left+(index%3)*(third+gap),top+(index/3)*22,third,20)
                .tooltip(Tooltip.create(Component.literal(variant.description))).build()));
        }
        else for(var variant:Variant.values()) {
            int index=variant.ordinal();
            var button=Button.builder(Component.literal(variant.title),b -> {selected=variant;refresh();})
                .bounds(left+(index%2)*(half+gap),top+(index/2)*22,half,20)
                .tooltip(Tooltip.create(Component.literal(variant.description))).build();
            themes.add(addRenderableWidget(button));
        }
        actionsY=top+switch(category) {
            case ANIMATIONS -> 140;
            case SIMPLE -> 108;
            case EXPERIMENTAL -> 114;
            case SPRITES -> 116;
        };
        addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug.play"),b -> play(false))
            .bounds(left,actionsY,quarter,20).build());
        addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug.all"),b -> play(true))
            .bounds(left+quarter+gap,actionsY,quarter,20).build());
        stop=addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug.stop"),b -> {ShowcaseDebug.stop();refresh();})
            .bounds(left+2*(quarter+gap),actionsY,quarter,20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,b -> onClose())
            .bounds(left+3*(quarter+gap),actionsY,quarter,20).build());
        refresh();
    }

    private void refresh() {
        int selectedIndex=switch(category) {
            case ANIMATIONS -> selected.ordinal();
            case SIMPLE -> selectedSimple.ordinal();
            case EXPERIMENTAL -> selectedExperimental.ordinal();
            case SPRITES -> selectedAttack==null ? selectedSprite.ordinal() : PixelParticle.values().length+selectedAttack.ordinal();
        };
        for(int i=0;i<themes.size();i++)themes.get(i).active=i!=selectedIndex;
        stop.active=ShowcaseDebug.isPlaying();error=null;
    }

    private void play(boolean all) {
        error=switch(category) {
            case SIMPLE -> ShowcaseDebug.playSimple(selectedSimple,all);
            case ANIMATIONS -> ShowcaseDebug.play(selected,all);
            case EXPERIMENTAL -> ShowcaseDebug.playMagicLines(selectedExperimental,all);
            case SPRITES -> selectedAttack==null ? ShowcaseDebug.playSprites(selectedSprite,all)
                : ShowcaseDebug.playAttacks(selectedAttack,all);
        };
        if(error==null)onClose();
    }

    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
        renderBackground(graphics,mouseX,mouseY,partialTick);
        super.render(graphics,mouseX,mouseY,partialTick);
        graphics.drawCenteredString(font,title,width/2,top-42,0xFFFFFF);
        if(category==Category.SIMPLE) {
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.simple.rows"),width/2,top+86,0xCCCCCC);
        }
        if(category==Category.SPRITES) {
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.attacks"),width/2,top+49,0xCCCCCC);
        }
        if(category==Category.EXPERIMENTAL) {
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug."+selectedExperimental.key()+".detail"),width/2,top+76,0x9FEAFF);
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.magic_lines.life"),width/2,top+92,0xCCCCCC);
        }
        if(error!=null)graphics.drawCenteredString(font,error,width/2,actionsY+24,0xFF8888);
    }

    @Override public boolean keyPressed(int keyCode,int scanCode,int modifiers) {
        if(ShowcaseDebug.OPEN_MENU.matches(keyCode,scanCode)) {onClose();return true;}
        return super.keyPressed(keyCode,scanCode,modifiers);
    }

}
