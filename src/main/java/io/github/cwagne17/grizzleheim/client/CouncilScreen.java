package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.Council;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="grizzleheim",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class CouncilScreen extends AbstractContainerScreen<Council> {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(()->MenuScreens.register(Council.TYPE.get(),CouncilScreen::new));
    }
    private CouncilScreen(Council menu,Inventory inv,Component title) {
        super(menu,inv,title);
        imageWidth=310; imageHeight=208;
    }
    @Override protected void init() {
        super.init();
        for(int i=0;i<menu.choices.size();i++) {
            int index=i;
            addRenderableWidget(Button.builder(Component.literal(menu.choices.get(i)),
                    b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,index))
                    .bounds(leftPos+100,topPos+94+i*21,198,19).build());
        }
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial) {
        renderBackground(g);
        super.render(g,x,y,partial);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my) {
        int x=leftPos,y=topPos;
        g.fill(x-2,y-2,x+312,y+210,0xffba9957);
        g.fillGradient(x,y,x+310,y+208,0xff213c3c,0xff101b24);
        g.fill(x+9,y+10,x+90,y+196,0xff102024);
        if(minecraft.level.getEntity(menu.actor) instanceof LivingEntity npc)
            InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+50,y+164,39,x+50-mx,y+80-my,npc);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {
        g.drawString(font,title,101,12,0xffffcf72);
        g.hLine(100,297,26,0xff997947);
        g.drawWordWrap(font,menu.speech,101,34,194,0xfff6ecd6);
        g.drawString(font,"ESC  ·  Leave",18,182,0xffadbec1);
    }
}
