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
        if(step.matches("[0-5]_[a-z]+")) {
            var c=io.github.cwagne17.grizzleheim.realm.Chapter.values()[step.charAt(0)-'0'];
            String action=step.substring(2);
            var at=switch(action) {
                case "cross" -> c.pad().above();
                case "sky" -> c.pos(22,48).above(64);
                case "cart" -> c.pos(2,83);
                case "village" -> c.pos(-3,52);
                case "camp" -> c.pos(5,10);
                case "cache" -> c.pos(-62,8);
                case "gate" -> c.pos(0,-70);
                case "shrine" -> c.pos(-21,-85);
                case "hall" -> c.pos(0,-117);
                case "back" -> c.pos(0,112);
                default -> null;
            };
            if(at!=null) {
                p.teleportTo(level,at.getX()+.5,at.getY(),at.getZ()+.5,action.equals("shrine")?90:180,action.equals("sky")?39:action.equals("shrine")?28:-7);
                if(action.equals("sky")) p.getAbilities().flying=true;
                p.onUpdateAbilities();
            } else if(action.equals("altar")) {
                var b=c.pos(-23,-85);
                p.gameMode.useItemOn(p,level,p.getMainHandItem(),InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(b.getCenter(),net.minecraft.core.Direction.EAST,b,false));
            } else if(action.equals("report")) {
                run(p,"chief");
                com.mojang.logging.LogUtils.getLogger().info("Regional review {} reported={}",c,c.done(p,"report"));
            } else {
                for(var f:level.getEntitiesOfClass(Folk.class,p.getBoundingBox().inflate(46),Folk::isAlive)) {
                    if(action.equals("talk") && f.getTags().contains("guide")) {
                        f.interact(p,InteractionHand.MAIN_HAND);
                        if(p.containerMenu instanceof Council menu) menu.clickMenuButton(p,0);
                    }
                    if(action.equals("win") && f.role()>0 || action.equals("fight") &&
                            (f.getTags().contains("guard") || f.getTags().contains("wild")))
                        f.hurt(p.damageSources().playerAttack(p),150);
                }
            }
            return 1;
        }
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
            case "chief","shop","raid","portrait","merchant" -> {
                Kind k=(step.equals("chief") || step.equals("portrait"))?Kind.BEAR_CHIEFTAIN:(step.equals("shop") || step.equals("merchant"))?Kind.BEAR_MERCHANT:Kind.BOAR_BARBARIAN;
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
                    if(step.equals("portrait") || step.equals("merchant")) return 1;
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
            if(RealmPreview.MODE.equals("audit")) {
                for(var c:io.github.cwagne17.grizzleheim.realm.Chapter.values()) {
                    int count=0;
                    for(int j=0;j<9;j++) {
                        long id=0x5100000000000000L+(c.ordinal()*0x0100000000000000L)+j;
                        Object q=file.getClass().getMethod("getQuest",long.class).invoke(file,id);
                        if((boolean)team.getMethod("isCompleted",Class.forName(pkg+"QuestObject")).invoke(data,q)) count++;
                    }
                    com.mojang.logging.LogUtils.getLogger().info("Journal {} {}/9 reported={}",c,count,c.done(p,"report"));
                }
            }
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
