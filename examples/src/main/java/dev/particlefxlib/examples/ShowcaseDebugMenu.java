package dev.particlefxlib.examples;

import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import java.util.ArrayList;
import java.util.List;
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
    private static boolean simple;
    private static int view; // Compare first; then the three standard modes in their left-to-right order.
    private final List<Button> themes=new ArrayList<>(),views=new ArrayList<>();
    private Button stop;
    private Component error;
    private int top;

    public ShowcaseDebugMenu() {super(Component.translatable("particlefxlib.debug.title"));}

    @Override protected void init() {
        themes.clear();views.clear();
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
        int modesY=top+134;
        for(int index=0;index<4;index++) {
            final int choice=index;
            var button=Button.builder(viewLabel(index),b -> {view=choice;refresh();})
                .bounds(left+index*(quarter+gap),modesY,quarter,20).build();
            if(index==0)button.setTooltip(Tooltip.create(Component.translatable("particlefxlib.debug.compare.help")));
            views.add(addRenderableWidget(button));
        }
        int actionsY=modesY+26;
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
        for(int i=0;i<views.size();i++)views.get(i).active=i!=view;
        stop.active=ShowcaseDebug.isPlaying();error=null;
    }

    private void play(boolean all) {
        Mode mode=view==0 ? null : Mode.values()[view-1];
        error=simple ? ShowcaseDebug.playSimple(selectedSimple,mode,all) : ShowcaseDebug.play(selected,mode,all);
        if(error==null)onClose();
    }

    private static Component viewLabel(int index) {
        return Component.translatable("particlefxlib.debug."+(index==0 ? "compare" : Mode.values()[index-1].id));
    }

    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
        renderBackground(graphics,mouseX,mouseY,partialTick);
        super.render(graphics,mouseX,mouseY,partialTick);
        graphics.drawCenteredString(font,title,width/2,top-42,0xFFFFFF);
        if(simple) {
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.order"),width/2,top+78,0xCCCCCC);
            graphics.drawCenteredString(font,Component.translatable("particlefxlib.debug.simple.rows"),width/2,top+94,0xCCCCCC);
        }
        if(error!=null)graphics.drawCenteredString(font,error,width/2,top+184,0xFF8888);
    }

    @Override public boolean keyPressed(int keyCode,int scanCode,int modifiers) {
        if(ShowcaseDebug.OPEN_MENU.matches(keyCode,scanCode)) {onClose();return true;}
        return super.keyPressed(keyCode,scanCode,modifiers);
    }
}
