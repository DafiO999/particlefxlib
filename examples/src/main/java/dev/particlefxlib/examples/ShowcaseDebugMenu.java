package dev.particlefxlib.examples;

import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Vanilla screen, background, buttons, tooltips and keyboard navigation. No world-space labels. */
public final class ShowcaseDebugMenu extends Screen {
    private static Variant selected=Variant.ORBITS;
    private static SimpleParticleCatalog.Variant selectedSimple=SimpleParticleCatalog.Variant.FLOWING;
    private static boolean simple;
    private static ShowcaseAppearance appearance=ShowcaseAppearance.DEFAULT;
    private final List<Button> themes=new ArrayList<>();
    private Button stop;
    private Component error;
    private int top;

    public ShowcaseDebugMenu() {super(Component.translatable("particlefxlib.debug.title"));}

    @Override protected void init() {
        themes.clear();
        int span=Math.min(310,width-16),left=(width-span)/2,gap=6;
        int half=(span-gap)/2,quarter=(span-gap*3)/4;
        top=(height-236)/2+44;
        addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug.animations"),b -> {simple=false;rebuildWidgets();})
            .bounds(left,top-26,half,20).build()).active=simple;
        addRenderableWidget(Button.builder(Component.translatable("particlefxlib.debug.simple"),b -> {simple=true;rebuildWidgets();})
            .bounds(left+half+gap,top-26,half,20).build()).active=!simple;
        if(simple)for(var variant:SimpleParticleCatalog.Variant.values()) {
            int index=variant.ordinal(),third=(span-2*gap)/3;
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
        int slidersY=top+134;
        addRenderableWidget(new AppearanceSlider(left,slidersY,half,"blur",ShowcaseAppearance.MIN_BLUR,
            ShowcaseAppearance.MAX_BLUR,appearance.blur(),v -> appearance=new ShowcaseAppearance((float)v,appearance.pixelization())));
        addRenderableWidget(new AppearanceSlider(left+half+gap,slidersY,half,"pixel",ParticleAppearance.MIN_PIXELIZATION,
            ParticleAppearance.MAX_PIXELIZATION,appearance.pixelization(),v -> appearance=new ShowcaseAppearance(appearance.blur(),(float)v)));
        int actionsY=slidersY+26;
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
        for(int i=0;i<themes.size();i++)themes.get(i).active=i!=(simple ? selectedSimple.ordinal() : selected.ordinal());
        stop.active=ShowcaseDebug.isPlaying();error=null;
    }

    private void play(boolean all) {
        error=simple ? ShowcaseDebug.playSimpleStyled(selectedSimple,appearance,all) : ShowcaseDebug.playStyled(selected,appearance,all);
        if(error==null)onClose();
    }

    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
        renderBackground(graphics,mouseX,mouseY,partialTick);
        super.render(graphics,mouseX,mouseY,partialTick);
        graphics.drawCenteredString(font,title,width/2,top-42,0xFFFFFF);
        if(simple) {
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.simple.rows"),width/2,top+86,0xCCCCCC);
        }
        if(error!=null)graphics.drawCenteredString(font,error,width/2,top+184,0xFF8888);
    }

    @Override public boolean keyPressed(int keyCode,int scanCode,int modifiers) {
        if(ShowcaseDebug.OPEN_MENU.matches(keyCode,scanCode)) {onClose();return true;}
        return super.keyPressed(keyCode,scanCode,modifiers);
    }

    private final class AppearanceSlider extends AbstractSliderButton {
        private final String key;
        private final float min,max;
        private final DoubleConsumer changed;

        AppearanceSlider(int x,int y,int width,String key,float min,float max,float initial,DoubleConsumer changed) {
            super(x,y,width,20,Component.empty(),(initial-min)/(max-min));
            this.key=key;this.min=min;this.max=max;this.changed=changed;
            setTooltip(Tooltip.create(Component.translatable("particlefxlib.debug."+key+".help",min,max)));
            updateMessage();
        }

        private float current() {return Math.clamp(Math.round((min+(max-min)*value)*100)/100f,min,max);}
        @Override protected void updateMessage() {
            setMessage(Component.translatable("particlefxlib.debug."+key,String.format(Locale.ROOT,"%.2f",current())));
        }
        @Override protected void applyValue() {changed.accept(current());error=null;}
    }
}
