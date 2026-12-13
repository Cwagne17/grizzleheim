package io.github.cwagne17.grizzleheim.qa;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.cwagne17.grizzleheim.entity.*;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static net.minecraft.world.level.block.Blocks.*;

@Mod.EventBusSubscriber(modid="grizzleheim")
public final class Showcase {
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        if(!RealmPreview.studio()) return;
        var root=Commands.literal("cast").requires(src->src.hasPermission(2) && !src.getServer().isDedicatedServer()
                && RealmPreview.SAVE.equals(src.getServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString()));
        for(String action:new String[]{"view","fight","pose"}) {
            var branch=Commands.literal(action);
            for(Kind kind:Kind.values()) branch.then(Commands.literal(kind.id()).executes(ctx->
                    visit(ctx.getSource().getPlayerOrException(),kind,action)));
            root.then(branch);
        }
        root.then(Commands.literal("guard").executes(ctx->visit(ctx.getSource().getPlayerOrException(),null,"view")));
        root.then(Commands.literal("town").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(p.server.getLevel(RealmPreview.KEY),.5,113,23.5,180,0);
            return 1;
        }));
        if(RealmPreview.MODE.equals("review") || RealmPreview.MODE.equals("audit")) root.then(Commands.literal("check")
                .then(Commands.argument("step",StringArgumentType.word()).executes(ctx->
                        CampaignCheck.run(ctx.getSource().getPlayerOrException(),StringArgumentType.getString(ctx,"step")))));
        event.getDispatcher().register(root);
    }

    private static int visit(ServerPlayer player,Kind kind,String action) {
        ServerLevel level=player.server.overworld();
        player.setGameMode(GameType.CREATIVE);
        boolean fight=action.equals("fight");
        boolean setup=action.equals("setup");
        if(kind==null && !level.getBlockState(new BlockPos(170,64,0)).is(POLISHED_ANDESITE)) {
            for(Kind exhibit:Kind.values()) visit(player,exhibit,"setup");
        }
        int center=fight?256:kind==null?0:10*(1+kind.ordinal());
        int radius=fight?12:5;
        var base=new BlockPos(center,64,0);
        level.getChunkAt(base);
        if(!level.getBlockState(base).is(POLISHED_ANDESITE)) {
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
                var pos=base.offset(x,0,z);
                boolean edge=Math.abs(x)==radius || Math.abs(z)==radius;
                var block=edge?DARK_OAK_PLANKS:Math.abs(x)==3 && Math.abs(z)==3?SEA_LANTERN:
                        x==0 && z==0?POLISHED_ANDESITE:SPRUCE_PLANKS;
                level.setBlockAndUpdate(pos,block.defaultBlockState());
                if(edge && (fight || z==-radius)) for(int h=1;h<=6;h++)
                    level.setBlockAndUpdate(pos.above(h),(h==5?SHROOMLIGHT:x%4==0?SPRUCE_LOG:
                            h==1?STONE_BRICKS:CYAN_TERRACOTTA).defaultBlockState());
                else if(edge && z==radius) level.setBlockAndUpdate(pos.above(),SPRUCE_FENCE.defaultBlockState());
            }
        }
        String tag="stage_"+center;
        var previous=level.getEntitiesOfClass(Mob.class,new AABB(base).inflate(radius+2),m->m.getTags().contains(tag));
        if(fight) previous.forEach(Entity::discard);
        Mob mob=!fight && !previous.isEmpty()?previous.get(0):
                (kind==null?ModEntities.BEAR_GUARD.get().create(level):ModEntities.FOLK.get(kind).get().create(level));
        if(mob==null) return 0;
        mob.moveTo(center+.5,65,.5,0,0);
        mob.setNoAi(!fight);
        if(!fight) mob.setSilent(true);
        mob.setInvulnerable(!fight);
        mob.setPersistenceRequired();
        mob.setCustomName(mob.getType().getDescription());
        mob.setCustomNameVisible(true);
        mob.addTag(tag);
        if(fight || previous.isEmpty()) level.addFreshEntity(mob);
        if(setup) return 1;
        double distance=fight?9:kind==Kind.ANCIENT_TREANT?4.9:3.65;
        player.teleportTo(level,center+.5,65,.5+distance,180,
                kind!=null && kind.style==Kind.Style.BITE?19:kind==Kind.ANCIENT_TREANT?-7:5);
        if(fight) {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            if(!player.getInventory().contains(new ItemStack(Items.IRON_SWORD))) player.addItem(new ItemStack(Items.IRON_SWORD));
            player.setGameMode(GameType.SURVIVAL);
        } else if(action.equals("pose") && mob instanceof Folk f && f.kind.style!=Kind.Style.PEACE)
            f.triggerAnim("life","attack");
        return 1;
    }
}
