package io.github.cwagne17.grizzleheim.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART;

/** Local coordinates: floor at zero, gables facing south. Never write into another chunk. */
final class NordicWorks {
    private final WorldGenLevel level;
    private final ChunkPos chunk;
    private final Landmarks.Site s;
    private final Highlands land;
    private final int w,d;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    NordicWorks(WorldGenLevel level, ChunkPos chunk, Landmarks.Site site, Highlands land) {
        this.level=level;
        this.chunk=chunk;
        this.s=site;
        this.land=land;
        w=s.w(); d=s.d();
    }

    private void put(int x, int y, int z, Block block) { put(x,y,z,block.defaultBlockState()); }

    private void put(int x, int y, int z, BlockState state) {
        pos.set(s.x()+x,s.y()+y,s.z()+z);
        if (chunk.getMinBlockX()<=pos.getX() && pos.getX()<=chunk.getMaxBlockX()
                && chunk.getMinBlockZ()<=pos.getZ() && pos.getZ()<=chunk.getMaxBlockZ())
            level.setBlock(pos,state,2 | 16);
    }

    private void face(int x, int y, int z, Block block, Direction dir) {
        put(x,y,z,block.defaultBlockState().setValue(HORIZONTAL_FACING,dir));
    }

    private void post(int x, int z, int from, int to, Block block) {
        for (int y=from;y<=to;y++) put(x,y,z,block);
    }

    private void beam(int x, int y, int z, boolean across) {
        put(x,y,z,DARK_OAK_LOG.defaultBlockState().setValue(AXIS,across ? Direction.Axis.X : Direction.Axis.Z));
    }

    private Block masonry(int x, int y, int z) {
        double roll=land.random(s.x()+x+y*17,s.z()+z);
        return roll<.18 ? MOSSY_STONE_BRICKS : roll<.33 ? CRACKED_STONE_BRICKS : STONE_BRICKS;
    }

    private void base(int x, int z, int floor, Block surface) {
        int ground=land.sample(s.x()+x,s.z()+z).top()-s.y();
        for (int y=ground;y<floor;y++) put(x,y,z,masonry(x,y,z));
        put(x,floor,z,surface);
        post(x,z,floor+1,Math.max(floor+2,ground+1),AIR);
    }

    void build() {
        if (s.kind()==Landmarks.Kind.BRIDGE) { bridge(); return; }
        boolean ruin=s.kind()==Landmarks.Kind.RUIN;
        for (int x=-w;x<=w;x++) for (int z=-d;z<=d;z++) {
            boolean edge=Math.abs(x)==w || Math.abs(z)==d;
            base(x,z,0,edge || ruin ? masonry(x,0,z) : SPRUCE_PLANKS);
        }
        int drop=s.y()-land.sample(s.x(),s.z()+d+4).top();
        for (int i=1;i<=4;i++) for (int x=-2;x<=2;x++) {
            int y=-Math.min(i,drop);
            base(x,d+i,y,i<=drop ? STONE_BRICKS : COARSE_DIRT);
            if (i<=drop) face(x,y+1,d+i,STONE_BRICK_STAIRS,NORTH);
        }
        switch (s.kind()) {
            case CABIN, HALL -> lodge(s.kind()==Landmarks.Kind.HALL);
            case TOWER -> tower();
            case RUIN -> shrine();
            default -> throw new IllegalStateException();
        }
    }

    private void lodge(boolean hall) {
        int h=hall ? 7 : 4;
        for (int side : new int[]{-1,1}) {
            for (int z=-d;z<=d;z++) {
                int bay=Math.floorMod(z+d,4);
                int x=side*w;
                post(x,z,1,h-1,bay==0 ? SPRUCE_LOG : STRIPPED_SPRUCE_LOG);
                beam(x,h,z,false);
                if (bay==2 && Math.abs(z)<d-1) {
                    post(x,z,2,h-1,GLASS);
                    put(x,z%3==0 ? 2 : 1,z,CHISELED_STONE_BRICKS);
                }
                if (bay==0) {
                    put(x+side,1,z,STONE_BRICKS);
                    post(x+side,z,2,h-1,DARK_OAK_LOG);
                    put(x+side,h-1,z,CHISELED_STONE_BRICKS);
                    if (hall) {
                        post(x-3*side,z,1,h+2,SPRUCE_LOG);
                        put(x-3*side,1,z,POLISHED_ANDESITE);
                        put(x-3*side,h,z,CHISELED_STONE_BRICKS);
                    }
                }
            }
            for (int x=-w;x<=w;x++) {
                int z=side*d;
                post(x,z,1,h+w-Math.abs(x),Math.abs(x)==w || Math.abs(x)==2 || x==0
                        ? DARK_OAK_LOG : SPRUCE_PLANKS);
                beam(x,h,z,true);
                if (Math.abs(x)==1) post(x,z,h+1,h+w-2,ORANGE_STAINED_GLASS);
                if (Math.abs(x)>2 && Math.abs(x)<w-1) post(x,z,2,h-1,GLASS);
            }
            post(side*2,d+1,1,3,SPRUCE_LOG);
            put(side*2,1,d+1,CHISELED_STONE_BRICKS);
            put(side*2,4,d+1,LANTERN);
            face(side*2,h+1,d+1,GREEN_WALL_BANNER,SOUTH);
            for (int z=-d+2;z<d-2;z+=4) {
                put(side*(w-1),1,z,BARREL);
                put(side*(w-1),2,z,LANTERN);
            }
        }
        for (int x=-1;x<=1;x++) {
            beam(x,3,d+1,true);
            face(x,3,d+2,DARK_OAK_STAIRS,NORTH);
        }
        for (int y=1;y<=2;y++) put(0,y,d,SPRUCE_DOOR.defaultBlockState()
                .setValue(HORIZONTAL_FACING,NORTH).setValue(DOUBLE_BLOCK_HALF,y==1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        roof(h);
        if (hall) feastingHall(h);
        int table=hall ? 3 : 1;
        for (int z=-table;z<=table;z++) {
            put(0,1,z,DARK_OAK_PLANKS);
            face(2,1,z,SPRUCE_STAIRS,EAST);
            face(-2,1,z,SPRUCE_STAIRS,WEST);
        }
        put(0,2,0,LANTERN);
        for (int x=-2;x<=2;x++) {
            post(x,-d+1,1,4,Math.abs(x)==2 ? BOOKSHELF : STONE_BRICKS);
            put(x,1,-d+2,STONE_BRICKS);
        }
        put(0,2,-d+2,CAMPFIRE);
        post(0,-d+1,5,h+w+3,STONE_BRICKS);
        put(0,h+w+4,-d+1,STONE_BRICK_SLAB);
        put(0,3,-d+2,IRON_BARS);
        put(0,4,-d+2,STONE_BRICKS);
        for (int side : new int[]{-1,1}) {
            int x=side*(w-1);
            for (int i=0;i<2;i++) put(x,1,d-2-i,GREEN_BED.defaultBlockState()
                    .setValue(HORIZONTAL_FACING,NORTH).setValue(BED_PART,i==0 ? BedPart.FOOT : BedPart.HEAD));
            put(x,1,d-1,CHEST);
        }
    }

    private void feastingHall(int h) {
        for (int z : new int[]{-5,3}) {
            // Tie the paired aisle posts together. Suspend a ring of lights from each tie.
            for (int x=-6;x<=6;x++) beam(x,h+1,z,true);
            post(0,z,h-1,h,CHAIN);
            for (int offset=-2;offset<=2;offset++) {
                beam(offset,h-2,z,true);
                beam(0,h-2,z+offset,false);
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                put(dir.getStepX()*2,h-3,z+dir.getStepZ()*2,
                        LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
            }
        }
        for (int side : new int[]{-1,1}) {
            for (int z=-9;z<d;z+=4) {
                face(side*5,h-2,z,GREEN_WALL_BANNER,side>0 ? WEST : EAST);
            }
            for (int z=-d+3;z<d-1;z++) {
                put(side*4,1,z,z%4==0 ? YELLOW_CARPET : GREEN_CARPET);
            }
            for (int x=3;x<=7;x++) {
                beam(side*x,5,d+1,true);
                face(side*x,6,d+1,DARK_OAK_STAIRS,NORTH);
            }
            post(side*7,d+1,1,4,STRIPPED_SPRUCE_LOG);
            put(side*7,1,d+1,CHISELED_STONE_BRICKS);
            put(side*6,4,d+1,LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        }
    }

    private void roof(int h) {
        for (int z=-d-2;z<=d+2;z++) {
            boolean trim=Math.abs(z)>=d+1 || z%5==0;
            for (int side : new int[]{-1,1}) for (int i=1;i<=w+1;i++) {
                int y=h+w-i+1;
                put(i*side,y-1,z,trim ? DARK_OAK_PLANKS : SPRUCE_PLANKS);
                face(i*side,y,z,trim ? DARK_OAK_STAIRS : SPRUCE_STAIRS,side>0 ? WEST : EAST);
            }
            beam(0,h+w,z,false);
            beam(0,h+w+1,z,false);
            if (Math.abs(z)>=d) {
                int rise=Math.abs(z)-d;
                post(0,z,h+w+2,h+w+2+rise,DARK_OAK_LOG);
                put(0,h+w+2+rise,z,CHISELED_STONE_BRICKS);
            }
        }
        put(0,h+2,d+1,GOLD_BLOCK);
        put(0,h+1,d+1,CHISELED_STONE_BRICKS);
    }

    private void tower() {
        for (int a : new int[]{-1,1}) for (int b : new int[]{-1,1}) {
            post(3*a,3*b,1,12,SPRUCE_LOG);
            post(3*a,3*b,1,3,STONE_BRICKS);
            put(3*a,4,3*b,CHISELED_STONE_BRICKS);
            post(3*a,3*b,13,17,DARK_OAK_LOG);
            put(4*a,14,4*b,LANTERN);
        }
        for (int i=-4;i<=4;i++) {
            for (int j=-4;j<=4;j++) {
                put(i,12,j,SPRUCE_PLANKS);
                if (Math.abs(i)==4 || Math.abs(j)==4) put(i,13,j,DARK_OAK_FENCE.defaultBlockState()
                        .setValue(FenceBlock.NORTH,Math.abs(i)==4 && j>-4)
                        .setValue(FenceBlock.SOUTH,Math.abs(i)==4 && j<4)
                        .setValue(FenceBlock.WEST,Math.abs(j)==4 && i>-4)
                        .setValue(FenceBlock.EAST,Math.abs(j)==4 && i<4));
            }
            for (int side : new int[]{-1,1}) {
                beam(i,11,side*3,true);
                beam(side*3,11,i,false);
                if (Math.abs(i)<=3) {
                    beam(i,6,side*3,true);
                    beam(side*3,6,i,false);
                    put(i,7+Math.abs(i),side*3,STRIPPED_SPRUCE_LOG);
                    put(side*3,7+Math.abs(i),i,STRIPPED_SPRUCE_LOG);
                    post(side*3,i,1,2,masonry(i,1,side));
                }
            }
        }
        post(0,-1,1,12,SPRUCE_LOG);
        for (int y=1;y<=12;y++) face(0,y,0,LADDER,SOUTH);
        for (int side : new int[]{-1,1}) {
            face(side*3,10,4,GREEN_WALL_BANNER,SOUTH);
            put(side*3,3,2,LANTERN);
        }
        put(2,13,-2,BARREL);
        put(-2,13,-2,CARTOGRAPHY_TABLE);
        for (int side : new int[]{-1,1}) {
            for (int i=-4;i<=4;i++) {
                beam(i,17,side*4,true);
                post(i,side*4,18,21-Math.abs(i),i==0 ? DARK_OAK_LOG : SPRUCE_PLANKS);
            }
            beam(side*3,17,4,false);
            put(side*3,16,4,LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        }
        roof(17);
    }

    private void bridge() {
        for (int z=-d-4;z<=d+4;z++) {
            for (int x=-2;x<=2;x++) {
                if (Math.abs(z)>=d) base(x,z,0,Math.abs(z)==d ? STONE_BRICKS : COARSE_DIRT);
                else {
                    post(x,z,1,3,AIR);
                    if (Math.abs(x)==2) beam(x,0,z,false);
                    else put(x,0,z,SPRUCE_PLANKS);
                }
            }
            if (Math.abs(z)>d) continue;
            for (int x : new int[]{-2,2}) {
                if (Math.abs(z)==d || z%5==0) {
                    post(x,z,1,2,STRIPPED_DARK_OAK_LOG);
                    put(x,3,z,LANTERN);
                } else put(x,1,z,SPRUCE_FENCE.defaultBlockState()
                        .setValue(FenceBlock.NORTH,true).setValue(FenceBlock.SOUTH,true));
                if (Math.abs(z)>=d-3) post(x,z,-4+ d-Math.abs(z),-1,DARK_OAK_LOG);
                if (Math.abs(z)==d-1) post(x,z,land.sample(s.x()+x,s.z()+z).top()-s.y(),0,STONE_BRICKS);
            }
        }
    }

    private void shrine() {
        for (int x=-6;x<=6;x++) for (int z=-6;z<=6;z++) {
            int radius=x*x+z*z;
            if (radius>23 && radius<34) put(x,0,z,CHISELED_STONE_BRICKS);
            if (radius>34 && land.random(s.x()+x,z)<.6) put(x,0,z,MOSS_BLOCK);
            if (Math.abs(x)==5 && z%4==0) {
                int height=2+(int)(5*land.random(s.x()+x,s.z()+z));
                post(x,z,1,height,MOSSY_STONE_BRICKS);
                put(x,height,z,CHISELED_STONE_BRICKS);
                put(x,height+1,z,STONE_BRICK_SLAB);
                put(x,height-1,z+1,VINE.defaultBlockState().setValue(VineBlock.NORTH,true));
            }
        }
        for (int i=-3;i<=3;i++) {
            post(i,-3,1,8-Math.abs(i),POLISHED_DEEPSLATE);
            put(i,8-Math.abs(i),-3,CHISELED_DEEPSLATE);
            put(i,6-Math.abs(i),-3,SEA_LANTERN);
        }
        post(0,-3,2,6,SEA_LANTERN);
        for (int side : new int[]{-1,1}) {
            put(side*2,1,2,CHISELED_STONE_BRICKS);
            put(side*2,2,2,SOUL_LANTERN);
            post(side*3,5,1,4,MOSSY_STONE_BRICKS);
            put(side*3,5,5,STONE_BRICK_SLAB);
        }
        put(0,1,-1,LODESTONE);
    }
}
