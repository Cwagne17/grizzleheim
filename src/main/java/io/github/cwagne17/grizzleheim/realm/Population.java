package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="grizzleheim")
public final class Population extends SavedData {
    // A durable reservation survives entity unload. Only a recorded death releases a post.
    private final CompoundTag slots;
    private Population(CompoundTag slots) { this.slots=slots; }
    @Override public CompoundTag save(CompoundTag output) { return output.merge(slots); }
    static Population of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Population::new,()->new Population(new CompoundTag()),"grizzleheim_posts");
    }
    private static final int[][] ROAD={{196,1},{210,5},{223,8},{233,9}};

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension()!=RealmPreview.KEY || level.getGameTime()%20!=0 || level.players().isEmpty()) return;
        Population population=of(level);
        for(int[] point:ROAD) population.post(level,new BlockPos(point[0],113,point[1]),
                Kind.BOAR_BARBARIAN,"East road raider","east_raid",-1,1200);
    }

    static String key(BlockPos pos) { return Long.toString(pos.asLong()); }
    boolean ready(BlockPos pos,long now) { return slots.getLong(key(pos))<=now; }
    void defer(BlockPos pos,long until) {
        slots.putLong(key(pos),until);
        setDirty();
    }
    Folk post(ServerLevel level,BlockPos pos,Kind k,String name,String tag,int role,int delay) {
        if(!ready(pos,level.getGameTime()) || !level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos)) return null;
        var closest=level.getNearestPlayer(pos.getX()+.5,pos.getY(),pos.getZ()+.5,70,false);
        if(closest==null || role!=-2 && (level.getDifficulty()==Difficulty.PEACEFUL
                || closest.distanceToSqr(pos.getX()+.5,pos.getY(),pos.getZ()+.5)<64)) return null;
        if(!level.getBlockState(pos.below()).blocksMotion() || !level.getFluidState(pos).isEmpty()) return null;
        Folk f=ModEntities.FOLK.get(k).get().create(level);
        if(f==null) return null;
        f.role(role);
        f.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        if(!level.noCollision(f)) return null;
        f.setCustomName(Component.literal(name));
        f.addTag(tag);
        f.setPersistenceRequired();
        f.restrictTo(pos,role==-2?2:12);
        f.getPersistentData().putLong("Post",pos.asLong());
        f.getPersistentData().putInt("Cooldown",delay);
        if(!level.addFreshEntity(f)) return null;
        defer(pos,Long.MAX_VALUE);
        return f;
    }

    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if(!(event.getEntity() instanceof Folk f) || !(f.level() instanceof ServerLevel level)) return;
        var data=f.getPersistentData();
        if(data.contains("Post")) of(level).defer(BlockPos.of(data.getLong("Post")),level.getGameTime()+data.getInt("Cooldown"));
    }
}
