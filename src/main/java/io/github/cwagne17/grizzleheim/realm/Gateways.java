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
        if(r==null || Math.abs(player.getBlockX()-r.gateX())>32 || Math.abs(player.getBlockZ()-r.gateZ())>32) return;
        if(player.tickCount%4==0)
            player.serverLevel().sendParticles(player,net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,
                    false,r.gateX()+.5,r.floor()+2,r.gateZ()+.5,10,1,1.4,.12,.04);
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
        if(r==null || pos.getX()!=r.gateX() || pos.getZ()!=r.gateZ() || pos.getY()!=r.floor()+1
                || !level.getBlockState(pos.below()).is(Blocks.LODESTONE)) return false;
        for(var target:Regions.ACTIVE) if(target.id().equals(r.route()) && unlocked(player,target)) {
            var feet=landing(level,target);
            if(feet==null) return false;
            player.setPortalCooldown();
            player.teleportTo(level,feet.getX()+.5,feet.getY(),feet.getZ()+.5,180,0);
            player.fallDistance=0;
            player.setDeltaMovement(0,0,0);
            return true;
        }
        return false;
    }
}
