package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.entity.*;
import static net.minecraft.commands.Commands.literal;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="grizzleheim")
public final class Campaign {
    private static final Chapter[] WORLD=Chapter.values();
    @SubscribeEvent public static void commands(net.minecraftforge.event.RegisterCommandsEvent event) {
        var root=literal("saga").requires(src->src.hasPermission(2));
        root.then(literal("status").executes(ctx->{
            var player=ctx.getSource().getPlayerOrException();
            for(var c:WORLD) player.sendSystemMessage(Component.literal(c.title()+" • "+direction(c)+" • "+
                    (c.done(player,"report")?"reported":c.done(player,"victory")?"return to Yrsa":
                            c.done(player,"lair")?"arena open":c.unlocked(player)?"open":"locked")));
            return 1;
        }));
        root.then(literal("reset").then(literal("confirm").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            for(var c:WORLD) for(String step:java.util.List.of("arrive","clue","guide","guard","lair","victory","report","cache","wild")) {
                var id=new net.minecraft.resources.ResourceLocation("grizzleheim","northguard/"+c.id()+"/"+step);
                var eventNode=p.server.getAdvancements().getAdvancement(id);
                if(eventNode!=null) p.getAdvancements().revoke(eventNode,"witness");
            }
            p.sendSystemMessage(Component.literal("Personal regional progress reset. East Watch, first seals and team journal retained."));
            return 1;
        })));
        event.getDispatcher().register(root);
    }

    public static Chapter area(ServerPlayer player) {
        return player.level().dimension()==RealmPreview.KEY ? Chapter.at(player.getBlockX(),player.getBlockZ()):null;
    }
    public static Chapter pending(ServerPlayer p) {
        for(Chapter c:WORLD) if(c.unlocked(p) && !c.done(p,"report")) return c;
        return null;
    }
    public static boolean talk(ServerPlayer p,Folk f) {
        Chapter c=area(p);
        if(c!=null && f.getTags().contains("guide")) {
            if(c.done(p,"clue")) c.grant(p,"guide");
            p.sendSystemMessage(Component.literal(c.done(p,"guide")?c.clue:"Look over the cart by the tent south of the village first."));
            return true;
        }
        if(f.kind!=Kind.BEAR_CHIEFTAIN || !f.getTags().contains("northguard") || !Stories.done(p,"return")) return false;
        c=pending(p);
        if(c!=null && c.done(p,"victory")) {
            c.grant(p,"report");
            p.sendSystemMessage(Component.literal("§6The hall remembers your victory at "+c.lair+"."));
            c=pending(p);
        }
        p.sendSystemMessage(Component.literal(c==null?"The river runs again. All six roads remain open.":
                "Travel to "+c.title()+". Use the "+direction(c)+" seal around the plaza arch."));
        return true;
    }
    public static String direction(Chapter c) {
        return new String[]{"northwest","north","northeast","southwest","south","southeast"}[c.ordinal()];
    }

    @SubscribeEvent public static void touch(PlayerInteractEvent.RightClickBlock e) {
        if(!(e.getEntity() instanceof ServerPlayer p) || area(p)!=Chapter.NIDAVELLIR) return;
        var c=Chapter.NIDAVELLIR;
        if(e.getPos().equals(c.pos(-23,-85)) && p.level().getBlockState(e.getPos()).is(Blocks.COPPER_BLOCK)
                && c.done(p,"guard") && c.unlocked(p)) {
            c.grant(p,"lair");
            p.sendSystemMessage(Component.literal("The copper hums. Return to the central aisle and follow the water north."));
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent public static void explore(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount%10!=0 || p.isSpectator()) return;
        Chapter c=area(p);
        if(c==null || !c.unlocked(p) || Math.abs(p.getY()-c.region.floor()-1)>5) return;
        int u=p.getBlockX()-c.region.x(),v=p.getBlockZ()-c.region.z();
        if(Math.hypot(u,v-112)<14) c.grant(p,"arrive");
        if(!c.done(p,"arrive")) return;
        if(Math.hypot(u-3,v-77)<10) c.grant(p,"clue");
        if(c.done(p,"guide") && Math.hypot(u+63,v-7)<5) c.grant(p,"cache");
        if(c!=Chapter.NIDAVELLIR && c.done(p,"guard") && Math.abs(u)<12 && v<=-69 && v>=-108)
            c.grant(p,"lair");
    }

    @SubscribeEvent public static void populate(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension()!=RealmPreview.KEY || level.getGameTime()%20!=0 || level.players().isEmpty()) return;
        var pop=Population.of(level);
        for(Chapter c:WORLD) {
            if(level.players().stream().noneMatch(p->area(p)==c)) continue;
            pop.post(level,c.pos(-3,49),c.friend,c.guide,"guide",-2,400);
            pop.post(level,c.pos(22,52),c.friend,c.title()+" • Resident","local",-2,600);
            pop.post(level,c.pos(-26,51),c==Chapter.MIRKHOLM_KEEP?Kind.WOLF_WARRIOR:c.friend,
                    "Road keeper","local",-2,600);
            pop.post(level,c.pos(5,0),c.sentry,"Road sentry","guard",-1,600);
            pop.post(level,c.pos(-8,-17),c.sentry,"Camp sentry","guard",-1,800);
            pop.post(level,c.pos(-30,4),c.flank,"West patrol","wild",-1,800);
            pop.post(level,c.pos(3,-64),c.sentry,"Gate keeper","guard",-1,1200);
            pop.post(level,c.pos(-3,-83),c.sentry,"Inner watch","guard",-1,1200);
            if(c==Chapter.SAVARSTAAD_PASS)
                pop.post(level,c.pos(-46,4),Kind.FOREST_TREANT,"Alderheart","grove",0,1800);
            boolean ready=level.players().stream().anyMatch(p->area(p)==c && !p.isSpectator() &&
                    c.unlocked(p) && c.done(p,"lair") && p.distanceToSqr(c.pos(0,-129).getCenter())<3600);
            if(!ready) continue;
            var boss=pop.post(level,c.pos(0,-129),c.champion,c.boss,"champion",c.ordinal()+1,1200);
            if(boss!=null) {
                double hp=48+c.ordinal()*10;
                boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
                boss.setHealth((float)hp);
                boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4+c.ordinal()*.8);
                boss.setCustomNameVisible(true);
                if(c==Chapter.SAVARSTAAD_PASS || c==Chapter.MIRKHOLM_KEEP) {
                    boss.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(c==Chapter.SAVARSTAAD_PASS?Items.IRON_AXE:Items.IRON_SWORD));
                    boss.setDropChance(EquipmentSlot.MAINHAND,0);
                    boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1);
                }
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if(!(event.getEntity() instanceof Folk f) || !(f.level() instanceof ServerLevel world)
                || world.dimension()!=RealmPreview.KEY) return;
        if(f.role()>0 && f.encounter!=null) f.encounter.finish(f,world);
        if(!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        Chapter c=area(p);
        if(c==null || !c.unlocked(p) || !c.done(p,"guide") || Chapter.at(f.getBlockX(),f.getBlockZ())!=c) return;
        if(f.getTags().contains("guard")) c.grant(p,"guard");
        if(f.getTags().contains("wild")) c.grant(p,"wild");
    }

    @SubscribeEvent public static void damage(LivingHurtEvent e) {
        if(!(e.getEntity() instanceof Folk f) || f.role()<=0 || !(f.level() instanceof ServerLevel)) return;
        if(!(e.getSource().getEntity() instanceof ServerPlayer p) || f.encounter==null || !f.encounter.hit(p))
            e.setCanceled(true);
    }
}
