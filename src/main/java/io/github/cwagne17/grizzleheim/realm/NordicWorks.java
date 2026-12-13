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
        int h=hall ? (w==13?10:7) : (w>5?5:4);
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
        if (w==13) royal(h);
        if (s.x()==-32 && s.z()==-31) {
            for (int x=-4;x<=-2;x++) {
                face(x,1,3,BLAST_FURNACE,SOUTH);
                post(x,3,2,4,POLISHED_BLACKSTONE_BRICKS);
            }
            post(-3,3,5,14,BRICKS);
            put(-3,15,3,CAMPFIRE);
            put(-3,1,5,ANVIL);
            put(3,1,5,SMITHING_TABLE);
        } else if (!hall) {
            put(2,1,2,CRAFTING_TABLE);
            for (int a=3;a<w;a++) {
                put(a,0,d+1,MOSS_BLOCK);
                put(a,1,d+1,a%2==0?POPPY:AZURE_BLUET);
            }
        }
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
            for (int x=3-w;x<=w-3;x++) beam(x,h+1,z,true);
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
                face(side*(w-4),h-2,z,GREEN_WALL_BANNER,side>0 ? WEST : EAST);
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
                face(i*side,y,z,trim ? DARK_OAK_STAIRS : w==13 ? WAXED_WEATHERED_CUT_COPPER_STAIRS : w==6 ? DEEPSLATE_TILE_STAIRS : SPRUCE_STAIRS,side>0 ? WEST : EAST);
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
    private void royal(int h) {
        for (int i=-3;i<=3;i++) {
            post(i,d,1,6-Math.abs(i),AIR);
            beam(i,7-Math.abs(i),d+1,true);
            for (int z=-16;z<=-13;z++) put(i,1,z,POLISHED_ANDESITE);
        }
        for (int side:new int[]{-1,1}) {
            for (int z=-d;z<=d;z++) {
                for (int a=11;a<=16;a++)
                    face(side*a,21-a,z,DEEPSLATE_TILE_STAIRS,side>0?WEST:EAST);
                if ((z+d)%4==0) {
                    post(side*15,z,1,5,SPRUCE_LOG);
                    put(side*15,1,z,CHISELED_STONE_BRICKS);
                }
            }
            for (int z=-12;z<15;z++) {
                put(side*7,1,z,DARK_OAK_PLANKS);
                if (z%4==0) put(side*7,2,z,LANTERN);
                else face(side*8,1,z,SPRUCE_STAIRS,side>0?EAST:WEST);
            }
            post(side*4,d+2,1,11,DARK_OAK_LOG);
            put(side*4,2,d+2,CHISELED_STONE_BRICKS);
            face(side*4,9,d+3,RED_WALL_BANNER,SOUTH);
            for (int a=0;a<=6;a++) {
                int y=15-a;
                for(int z=d+1;z<=d+4;z++) {
                    beam(side*a,y,z,false);
                    face(side*a,y+1,z,WAXED_WEATHERED_CUT_COPPER_STAIRS,side>0?WEST:EAST);
                }
                if (a<=4) post(side*a,d+2,9,y-1,STRIPPED_SPRUCE_LOG);
            }
            post(side*2,-15,2,5,DARK_OAK_LOG);
            put(side*2,6,-15,LANTERN);
            face(side,2,-15,DARK_OAK_STAIRS,NORTH);
        }
        // Inlaid lozenge over the entry and paired amber lights between frame timbers.
        for(int x=-2;x<=2;x++) {
            put(x,12-Math.abs(x),d+3,GOLD_BLOCK);
            put(x,12+Math.abs(x),d+3,GOLD_BLOCK);
        }
        put(0,12,d+3,SHROOMLIGHT);
        for(int side:new int[]{-1,1}) {
            for(int a=5;a<=12;a++) {
                int x=side*a;
                post(x,d,1,2,STONE_BRICKS);
                if(a%3==0) {
                    post(x,d,1,22-a,STRIPPED_SPRUCE_LOG);
                    post(x,d+1,1,10,DARK_OAK_LOG);
                    put(x,1,d+1,CHISELED_STONE_BRICKS);
                    put(x,3,d+2,LANTERN);
                    put(x,2,d+2,STONE_BRICKS);
                    post(x,d+2,1,1,STONE_BRICKS);
                    face(x,8,d+2,RED_WALL_BANNER,SOUTH);
                } else {
                    beam(x,6,d,true);
                    post(x,d,7,9,ORANGE_STAINED_GLASS);
                }
            }
            for(int z=-15;z<=15;z+=5) {
                put(side*9,1,z,CHISELED_STONE_BRICKS);
                post(side*9,z,2,3,SPRUCE_FENCE);
                put(side*9,4,z,LANTERN);
            }
        }
        post(0,-16,2,6,RED_WOOL);
    }

    private void lamp(int x,int z) {
        put(x,1,z,CHISELED_STONE_BRICKS);
        post(x,z,2,4,SPRUCE_FENCE);
        put(x,5,z,LANTERN);
    }

    private void stall(int x,int z,Block cloth,Block goods) {
        for(int a=-3;a<=3;a++) for(int b=-2;b<=2;b++) {
            base(x+a,z+b,0,SPRUCE_PLANKS);
            if(Math.abs(a)==3 && Math.abs(b)==2) post(x+a,z+b,1,4,STRIPPED_DARK_OAK_LOG);
            put(x+a,5-Math.abs(b)/2,z+b,a%2==0?cloth:WHITE_WOOL);
            if(b==1 && Math.abs(a)<3) put(x+a,1,z+b,a==0?goods:BARREL);
        }
        put(x-2,2,z+1,LANTERN);
        put(x+2,2,z+1,goods);
    }

    void town() {
        stall(-23,-6,RED_WOOL,CAKE);
        stall(-39,-6,CYAN_WOOL,MELON);
        stall(-49,-6,YELLOW_WOOL,PUMPKIN);
        stall(-60,-6,GREEN_WOOL,HAY_BLOCK);
        for(int side:new int[]{-1,1}) {
            int x=side*6;
            post(x,54,1,11,DARK_OAK_LOG);
            post(x,54,1,3,STONE_BRICKS);
            face(x,9,55,RED_WALL_BANNER,SOUTH);
            for(int a=0;a<=9;a++) {
                for(int z=53;z<=55;z++) {
                    beam(side*a,10,z,true);
                    beam(side*a,11,z,true);
                    face(side*a,12+(a>7?a-7:0),z,DARK_OAK_STAIRS,z==53?SOUTH:NORTH);
                }
                if(a>=3) post(side*a,54,12-a,9,SPRUCE_LOG);
            }
            for(int a=7;a<=9;a++) post(side*a,54,1,6,SPRUCE_LOG);
            for(int a=18;a<=35;a++) if(a<23 || a>30) post(side*a,57,1,a%4==0?6:4,SPRUCE_LOG);
            for(int z:new int[]{-18,7,22,37,49,66}) lamp(side*7,z);
            for(int z=-13;z<=-5;z++) face(side*12,1,z,SPRUCE_STAIRS,side>0?EAST:WEST);
            for(int a=2;a<=4;a++) {
                post(side*a,-7,1,2,CHISELED_STONE_BRICKS);
                put(side*a,3,-7,CAMPFIRE);
            }
        }
        for(int x=-16;x<=16;x++) for(int z=-16;z<=16;z++) {
            int r=x*x+z*z;
            if(r<=256) put(x,0,z-7,r<25 || r>=196 || Math.abs(x)==Math.abs(z)
                    ? POLISHED_DEEPSLATE : r%7==0?STONE_BRICKS:POLISHED_ANDESITE);
        }
        post(0,-7,1,6,CHISELED_STONE_BRICKS);
        put(0,7,-7,GOLD_BLOCK);
        put(0,8,-7,SOUL_CAMPFIRE);
        for(int x=23;x<=41;x+=6) {
            post(x,-9,1,2,SPRUCE_LOG);
            put(x,3,-9,TARGET);
            put(x,1,-10,HAY_BLOCK);
        }
        for(int x:new int[]{-66,-45,-22,23,48,70}) lamp(x,35);
        for(int x:new int[]{-26,-43,-57}) {
            put(x,1,-2,BARREL);
            put(x,2,-2,LANTERN);
            put(x-1,1,-2,HAY_BLOCK);
        }
        for(int x:new int[]{-19,20}) for(int z:new int[]{10,26}) {
            for(int a=-2;a<=2;a++) {
                put(x+a,0,z,MOSS_BLOCK);
                put(x+a,1,z,a%2==0?ALLIUM:WHITE_TULIP);
            }
            lamp(x,z+1);
        }
        for(int x:new int[]{-12,-26}) {
            for(int z=60;z<=84;z++) for(int a=-2;a<=2;a++) {
                put(x+a,0,z,SPRUCE_PLANKS);
                post(x+a,z,1,2,AIR);
                if(Math.abs(a)==2 && z%6==0) {
                    post(x+a,z,-8,1,DARK_OAK_LOG);
                    put(x+a,2,z,LANTERN);
                }
            }
            put(x,1,81,BARREL);
            put(x+1,1,81,BARREL);
        }
    }

    void gateway() {
        for(int x=-12;x<=12;x++) for(int z=-12;z<=12;z++) {
            int r=x*x+z*z;
            if(r<=144) base(x,z,0,r>=121 || r<16?POLISHED_BLACKSTONE_BRICKS:
                    r>=81 && r<100?WAXED_OXIDIZED_CUT_COPPER:STONE_BRICKS);
        }
        for(int side:new int[]{-1,1}) {
            for(int z=-1;z<=1;z++) {
                post(side*4,z,1,8,POLISHED_DEEPSLATE);
                for(int i=0;i<=4;i++) post(side*i,z,10-i,12-i,DEEPSLATE_BRICKS);
            }
            for(int y=1;y<=8;y++) put(side*4,y,1,y%3==0?SEA_LANTERN:CHISELED_DEEPSLATE);
            for(int a=0;a<4;a++) put(side*a,10-a,1,PRISMARINE_BRICKS);
            for(int z:new int[]{-6,6}) {
                post(side*7,z,1,4,CHISELED_STONE_BRICKS);
                put(side*7,5,z,SOUL_CAMPFIRE);
            }
            put(side*3,1,0,SOUL_LANTERN);
        }
        put(0,10,1,SEA_LANTERN);
        put(0,0,0,LODESTONE);
        if(s.x()==Regions.HOME.gateX() && s.z()==Regions.HOME.gateZ()) {
            for(Chapter c:Chapter.values()) {
                int x=c.pad().getX()-s.x(),z=c.pad().getZ()-s.z();
                for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++)
                    put(x+dx,0,z+dz,c.trim);
                put(x,0,z,LODESTONE);
                for(int sign:new int[]{-1,1}) {
                    post(x+sign*2,z,1,3,c.wall);
                    put(x+sign*2,4,z,SOUL_LANTERN);
                }
            }
        }
    }
}
