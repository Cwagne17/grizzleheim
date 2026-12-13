package io.github.cwagne17.grizzleheim.entity;

import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="grizzleheim")
public final class Stories {
    private static Advancement event(ServerPlayer player,String id) {
        return player.server.getAdvancements().getAdvancement(new ResourceLocation("grizzleheim:northguard/"+id));
    }
    public static boolean done(ServerPlayer player,String id) {
        Advancement a=event(player,id);
        return a!=null && player.getAdvancements().getOrStartProgress(a).isDone();
    }
    private static void grant(ServerPlayer player,String id) {
        Advancement a=event(player,id);
        if(a!=null && !done(player,id)) player.getAdvancements().award(a,"witness");
    }
    private static boolean here(ServerPlayer p) {return p.level().dimension()==RealmPreview.KEY && !p.isSpectator();}

    @SubscribeEvent public static void explore(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount%10!=0 || !here(p)) return;
        double x=p.getX(),z=p.getZ();
        if(Math.abs(x)<85 && Math.abs(z)<78 && p.getY()>105 && p.getY()<150) grant(p,"arrival");
        if(done(p,"audience") && Math.hypot(x,z+7)<17) grant(p,"square");
        if(done(p,"arrival") && Math.hypot(x-158,z+20)<22) grant(p,"lookout");
    }

    @SubscribeEvent public static void defeat(LivingDeathEvent e) {
        if(e.getSource().getEntity() instanceof ServerPlayer p && here(p) && done(p,"market")
                && e.getEntity() instanceof Folk f && f.kind==Kind.BOAR_BARBARIAN
                && f.getTags().contains("east_raid"))
            grant(p,done(p,"first")?"raid":"first");
    }

    public static void talk(ServerPlayer p,Folk npc) {
        String key="welcome";
        if(here(p) && npc.getTags().contains("northguard")) {
            var held=p.getMainHandItem();
            switch(npc.kind) {
                case BEAR_CHIEFTAIN -> {
                    if(done(p,"raid")) {
                        key=done(p,"return")?"pass":"thanks";
                        grant(p,"return");
                    } else if(done(p,"arrival")) {
                        grant(p,"audience");
                        key=done(p,"market")?"warning":"audience";
                    }
                }
                case BEAR_MERCHANT -> {
                    if(held.is(Items.EMERALD)) {
                        held.shrink(1);
                        p.getInventory().placeItemBackInInventory(new ItemStack(Items.BREAD,3));
                        key="trade";
                    } else if(held.is(Items.SPRUCE_LOG) && held.getCount()>=4 && done(p,"arrival") && !done(p,"timber")) {
                        held.shrink(4);
                        grant(p,"timber");
                        key="timber";
                    } else if(done(p,"square")) {
                        grant(p,"market");
                        key=done(p,"raid")?"report":"warning";
                    } else key="shop";
                }
                default -> key="town";
            }
        }
        p.sendSystemMessage(Component.literal("§6"+npc.getDisplayName().getString()+" §8◆ §f")
                .append(Component.translatable("dialogue.grizzleheim."+key)));
    }
}
