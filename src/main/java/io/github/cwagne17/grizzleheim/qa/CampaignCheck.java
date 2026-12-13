package io.github.cwagne17.grizzleheim.qa;

import io.github.cwagne17.grizzleheim.entity.*;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import java.util.Collection;

/** Isolated review save only. Read the installed pack's progress without linking standalone classes. */
final class CampaignCheck {
    static int run(ServerPlayer p,String step) {
        var level=p.server.getLevel(RealmPreview.KEY);
        switch(step) {
            case "hall" -> p.teleportTo(level,.5,113,-52,180,0);
            case "square" -> p.teleportTo(level,9.5,113,-4,120,0);
            case "stalls" -> p.teleportTo(level,-22.5,113,-2,180,0);
            case "timber" -> {
                p.setItemInHand(InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(Items.SPRUCE_LOG,4));
                run(p,"shop");
            }
            case "lookout" -> p.teleportTo(level,158.5,113,-9,180,-12);
            case "road" -> p.teleportTo(level,209.5,113,10,-180,0);
            case "chief","shop","raid" -> {
                Kind k=step.equals("chief")?Kind.BEAR_CHIEFTAIN:step.equals("shop")?Kind.BEAR_MERCHANT:Kind.BOAR_BARBARIAN;
                var targets=level.getEntitiesOfClass(Folk.class,p.getBoundingBox().inflate(35),
                        f->f.kind==k && f.isAlive());
                targets.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
                if(targets.isEmpty()) return 0;
                if(k==Kind.BOAR_BARBARIAN)
                    targets.stream().limit(2).forEach(f->f.hurt(p.damageSources().playerAttack(p),100));
                else {
                    var npc=targets.get(0);
                    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,npc.getEyePosition());
                    npc.interact(p,InteractionHand.MAIN_HAND);
                    if(p.containerMenu instanceof Council menu)
                        menu.clickMenuButton(p,p.getMainHandItem().is(Items.SPRUCE_LOG)?2:0);
                }
            }
            case "before","after" -> inspect(p,step.equals("after"));
        }
        return 1;
    }

    private static void inspect(ServerPlayer p,boolean claim) {
        try {
            String pkg="dev.ftb.mods.ftbquests.quest.";
            var team=Class.forName(pkg+"TeamData");
            Object data=team.getMethod("get",Player.class).invoke(null,p);
            Object file=team.getMethod("getFile").invoke(data);
            Class<?> quest=Class.forName(pkg+"Quest");
            for(int i=1;i<=8;i++) {
                Object q=file.getClass().getMethod("getQuest",long.class).invoke(file,0x4200000000000000L+i);
                boolean complete=(boolean)team.getMethod("isCompleted",Class.forName(pkg+"QuestObject")).invoke(data,q);
                Object ready=team.getMethod("canStartTasks",quest).invoke(data,q);
                com.mojang.logging.LogUtils.getLogger().info("Campaign {} complete={} available={}",i,complete,ready);
                if(claim && i==6 && complete) {
                    Object reward=((Collection<?>)quest.getMethod("getRewards").invoke(q)).iterator().next();
                    for(int n=0;n<2;n++) {
                        int before=p.getInventory().countItem(Items.IRON_INGOT);
                        team.getMethod("claimReward",ServerPlayer.class,Class.forName(pkg+"reward.Reward"),boolean.class)
                                .invoke(data,p,reward,true);
                        com.mojang.logging.LogUtils.getLogger().info("Campaign claim delta {}",p.getInventory().countItem(Items.IRON_INGOT)-before);
                    }
                }
            }
        } catch(Exception ex) { com.mojang.logging.LogUtils.getLogger().error("Campaign verification failed",ex); }
    }
}
