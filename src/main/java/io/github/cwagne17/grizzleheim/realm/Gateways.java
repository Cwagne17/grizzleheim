package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Grizzleheim.MOD_ID)
public final class Gateways {
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.level().dimension()!=RealmPreview.KEY || player.isPassenger()
                || player.isSpectator() || !player.isAlive() || player.isOnPortalCooldown()) return;
        var r=Regions.at(player.getBlockX(),player.getBlockZ());
        Chapter area=Chapter.at(player.getBlockX(),player.getBlockZ());
        if(area!=null && !area.unlocked(player) && !player.isCreative()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Report to Yrsa before crossing."),true);
            send(player,Regions.HOME);
            return;
        }
        if(r==null || Math.abs(player.getBlockX()-r.gateX())>32 || Math.abs(player.getBlockZ()-r.gateZ())>32) return;
        if(player.tickCount%4==0)
            player.serverLevel().sendParticles(player,net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,
                    false,r.gateX()+.5,r.floor()+2,r.gateZ()+.5,10,1,1.4,.12,.04);
        if(r==Regions.HOME && player.tickCount%10==0) for(Chapter c:Chapter.values()) {
            double distance=player.distanceToSqr(c.pad().getCenter());
            boolean open=c.unlocked(player);
            player.serverLevel().sendParticles(player,open?net.minecraft.core.particles.ParticleTypes.END_ROD:
                    net.minecraft.core.particles.ParticleTypes.SMOKE,false,c.pad().getX()+.5,113.2,c.pad().getZ()+.5,
                    6,.28,.6,.28,.02);
            if(distance<10) player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    c.title()+(open?" • Step onto the seal":" • Locked — report to Yrsa")),true);
        }
        travel(player);
    }

    static boolean unlocked(ServerPlayer player,Regions target) {
        return Regions.ACTIVE.contains(target);
    }

    static BlockPos landing(ServerLevel level,Regions target) {
        for(int dx:new int[]{0,2,-2}) {
            var feet=new BlockPos(target.gateX()+dx,target.floor()+1,target.gateZ()+5);
            level.getChunkAt(feet);
            if(level.getBlockState(feet.below()).is(Blocks.STONE_BRICKS)
                    && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())
                    && level.getEntitiesOfClass(ServerPlayer.class,new net.minecraft.world.phys.AABB(feet)).isEmpty())
                return feet;
        }
        return null;
    }

    static boolean travel(ServerPlayer player) {
        var level=player.serverLevel();
        var pos=player.blockPosition();
        var r=Regions.at(pos.getX(),pos.getZ());
        if(r==null || !level.getBlockState(pos.below()).is(Blocks.LODESTONE)) return false;
        if(r==Regions.HOME) for(Chapter c:Chapter.values()) {
            if(pos.below().equals(c.pad())) return c.unlocked(player) && send(player,c.region);
        }
        if(pos.getX()!=r.gateX() || pos.getZ()!=r.gateZ() || pos.getY()!=r.floor()+1) return false;
        for(var target:Regions.ACTIVE) if(target.id().equals(r.route()) && unlocked(player,target))
            return send(player,target);
        return false;
    }

    private static boolean send(ServerPlayer player,Regions target) {
        var level=player.serverLevel();
        var feet=landing(level,target);
        if(feet==null) return false;
        player.setPortalCooldown();
        player.teleportTo(level,feet.getX()+.5,feet.getY(),feet.getZ()+.5,180,0);
        player.fallDistance=0;
        player.setDeltaMovement(0,0,0);
        return true;
    }
}
