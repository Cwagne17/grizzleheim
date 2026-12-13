package io.github.cwagne17.grizzleheim.realm;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Pure world-space samples. The same column can be queried from any chunk. */
record Highlands(long seed) {
    static final int RIVER = 110;
    static final int VOID = -65;
    private static final BlockState FALL = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);

    double random(int x, int z) {
        long h = seed + 341873128712L * x + 132897987541L * z;
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    double noise(double x, double z, int scale) {
        x /= scale;
        z /= scale;
        int i = (int)Math.floor(x), j = (int)Math.floor(z);
        double u = smooth(x - i), v = smooth(z - j);
        return 2 * ((1-v) * ((1-u)*random(i,j) + u*random(i+1,j))
                + v * ((1-u)*random(i,j+1) + u*random(i+1,j+1))) - 1;
    }

    record Column(int bottom, int top, int water, Block cap, boolean trail) {
        int high() { return Math.max(top, water); }

        BlockState state(int y, int x, int z) {
            if (y > top) return y <= water ? (top == VOID ? FALL : Blocks.WATER.defaultBlockState())
                    : Blocks.AIR.defaultBlockState();
            if (y < bottom) return Blocks.AIR.defaultBlockState();
            if (y == top) return cap.defaultBlockState();
            if (y >= top-3 && (cap == Blocks.GRASS_BLOCK || trail)) return Blocks.DIRT.defaultBlockState();
            int band = Math.floorMod(y + (int)(4*Math.sin(x*.09 + z*.066)), 19);
            return (band < 3 ? Blocks.ANDESITE : band == 5 ? Blocks.TUFF : Blocks.STONE).defaultBlockState();
        }
    }

    private static final Column AIR = new Column(VOID, VOID, VOID, Blocks.AIR, false);

    static double river(int x) {
        return 87 + 14*Math.sin(x*.024) + 6*Math.sin(x*.051);
    }

    static double track(int x) {
        return smooth((Math.abs(x)-80)/50.0)*10*Math.sin(x*.032);
    }

    static double south(int z) {
        return smooth((z-115)/55.0)*14*Math.sin(z*.024);
    }

    Column sample(int x, int z) {
        Regions region=Regions.at(x,z);
        if (region==null) return AIR;
        boolean home=region==Regions.HOME;
        int u=x-region.x(), v=z-region.z(), base=region.elevation();
        double bend=noise(x,z,57), crag=noise(x,z,13), detail=noise(x,z,5);
        double shape=38*bend+12*crag+4*detail;
        double distance=Math.hypot(u,v*1.14);
        double stream=home ? Math.abs(z-river(x)) : 999;
        double width=7+2*noise(x,77,46)+12*smooth(1-Math.abs(x+64)/48.0);
        double bank=stream-width;
        double rim=region.radius()-distance+shape*smooth((bank-3)/35);
        if (rim<0) {
            if (bank<0 && rim>-4) return new Column(VOID,VOID,base,Blocks.AIR,false);
            return distance<region.radius()+165 && distance>region.radius()+60 ? satellite(x,z,shape) : AIR;
        }
        int bottom=base-26-(int)(Math.sqrt(rim)*3.2+19*noise(x+63,z,26)+7*crag);
        double road=home ? Northguard.road(x,z) : 999;
        double meadow=smooth((distance-(home?119:20))/(home?91:35));
        double spine=Math.abs(v+228+46*Math.sin(u*.014));
        double ridge=smooth(1-spine/114)*smooth((510-Math.abs(u))/190.0);
        double peaks=ridge*(91+50*noise(x,z,83)+21*crag+7*detail)
                +smooth((distance-345)/161)*Math.max(0,38+66*noise(x,z,102)+17*crag);
        double relief=9+12*bend+4*noise(x,z,23)+peaks;
        double grade=smooth((road-24)/51);
        int top=base+2+(int)(meadow*grade*smooth((bank-4)/42)*relief);
        if (bank<0) {
            int depth=1+(int)(Math.min(5,width*.45)*smooth(-bank/width));
            return new Column(bottom,base-depth,base,crag>.3?Blocks.STONE:Blocks.GRAVEL,false);
        }
        if (bank<5) top=base+(int)Math.min(2,bank*.6);
        if (rim<24) top-=(int)(smooth(1-rim/24)*smooth((bank-5)/10)*(16+7*crag+5*detail));
        boolean path=road<detail*.45 && bank>=3;
        Block cap=path ? (distance<87 ? (detail>.32?Blocks.ANDESITE:Blocks.COBBLESTONE)
                : random(x,z)<.29 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH)
                : top>base+70+crag*6 ? Blocks.SNOW_BLOCK
                : top>base+46+crag*8 || rim<8+crag*4 ? Blocks.STONE
                : bank<2.5 ? (bend>.1?Blocks.SAND:detail>.2?Blocks.DIRT:Blocks.GRAVEL) : Blocks.GRASS_BLOCK;
        return new Column(Math.min(bottom,top-10),top,VOID,cap,path);
    }

    private Column satellite(int x, int z, double shape) {
        int i = Math.floorDiv(x,96), j = Math.floorDiv(z,96);
        double radius = 12 + 22*random(i,j);
        double depth = radius + shape*.24 - Math.hypot(Math.floorMod(x,96)-48,Math.floorMod(z,96)-48);
        if (depth <= 1 || random(j+89,i) < .42) return AIR;
        int top = 67 + (int)(102*random(j,i+62) + shape*.22 + depth*.23);
        return new Column(top - 5 - (int)(depth*1.65),top,VOID,
                depth<2 ? Blocks.ANDESITE : Blocks.GRASS_BLOCK,false);
    }
}
