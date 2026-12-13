package io.github.cwagne17.grizzleheim.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Reconstruct each neighboring crown, writing only the portion owned by this chunk. */
final class Pines {
    private static final int GRID = 9;
    private static final BlockState NEEDLES = Blocks.SPRUCE_LEAVES.defaultBlockState()
            .setValue(LeavesBlock.PERSISTENT, true);
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final ChunkAccess chunk;
    private final Highlands hills;
    private final int west, north;

    Pines(ChunkAccess chunk, Highlands hills) {
        this.chunk = chunk;
        this.hills = hills;
        west = chunk.getPos().getMinBlockX();
        north = chunk.getPos().getMinBlockZ();
    }

    void grow(java.util.List<Landmarks.Site> sites) {
        for (int i = Math.floorDiv(west-7,GRID); i <= Math.floorDiv(west+22,GRID); i++) {
            for (int j = Math.floorDiv(north-7,GRID); j <= Math.floorDiv(north+22,GRID); j++) {
                int x = i*GRID + 2 + (int)(5*hills.random(i,j));
                int z = j*GRID + 2 + (int)(5*hills.random(j,i+71));
                if (sites.stream().anyMatch(site -> site.clears(x,z))) continue;
                var ground = hills.sample(x,z);
                Chapter area=Chapter.at(x,z);
                if(area!=null && Highlands.clear(x-area.region.x(),z-area.region.z())) continue;
                if (ground.cap()!=Blocks.GRASS_BLOCK && !(area==Chapter.WINTERTUSK && ground.cap()==Blocks.SNOW_BLOCK) || Northguard.reserved(x,z) || Math.abs(ground.top()-ground.bottom())<14) continue;
                double density = Regions.at(x,z).forest() + .72*hills.noise(x+70,z,36);
                if (Math.hypot((x-153)*.53,z-42)<30) density*=.035;
                if (hills.random(x,z) > density) continue;
                int height = 9 + (int)(27*hills.random(z,x+7));
                if(ground.top()+height>=318) continue;
                pine(x,ground.top(),z,height);
            }
        }
    }

    private void pine(int x, int y, int z, int height) {
        boolean giant = height >= 25;
        for (int dx=0; dx <= (giant ? 1 : 0); dx++) {
            for (int dz=0; dz <= (giant ? 1 : 0); dz++) {
                for (int k=-4; k<height-(dx+dz==0 ? 3 : 9); k++) put(x+dx,y+k,z+dz,Blocks.SPRUCE_LOG.defaultBlockState());
            }
        }
        for (int k=0; k<height*.78; k++) {
            double radius = .5 + k*(.17+.055*hills.random(x,z+3)) - (k%4==0 ? 1.1 : 0);
            int extent = (int)Math.ceil(radius);
            for (int a=-extent; a<=extent; a++) for (int b=-extent; b<=extent; b++) {
                double edge = Math.hypot(a,b) + .25*Math.min(Math.abs(a),Math.abs(b));
                if (edge==0 || (giant && a>=0 && a<=1 && b>=0 && b<=1 && k>=5) || edge <= radius + hills.random(x+a+k,z+b)-.4)
                    put(x+a,y+height-k,z+b,NEEDLES);
            }
        }
    }

    private void put(int x, int y, int z, BlockState state) {
        if (x<west || x>west+15 || z<north || z>north+15) return;
        var old = chunk.getBlockState(pos.set(x,y,z));
        if (old.isAir() || old.is(Blocks.SPRUCE_LEAVES) || (state!=NEEDLES && old.is(Blocks.GRASS_BLOCK)))
            chunk.setBlockState(pos,state,false);
    }

    void understory(int x, int y, int z) {
        double roll = hills.random(z+13,x);
        Block plant = roll < .12 ? Blocks.FERN : roll < .23 ? Blocks.GRASS
                : roll < .24 ? Blocks.LILY_OF_THE_VALLEY : roll < .25 ? Blocks.SWEET_BERRY_BUSH : null;
        if (plant!=null && !Northguard.paved(x,z)) put(x,y,z,plant.defaultBlockState());
    }
}
