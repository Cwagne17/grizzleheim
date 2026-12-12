package io.github.cwagne17.grizzleheim.realm;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Pure world-space samples. The same column can be queried from any chunk. */
record Highlands(long seed) {
    static final int SPACING = 640;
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

    Column sample(int x, int z) {
        int u = Math.floorMod(x + SPACING/2, SPACING) - SPACING/2;
        int v = Math.floorMod(z + SPACING/2, SPACING) - SPACING/2;
        int base = RIVER + (int)(50*(random(x-u,z-v) - random(0,0)));
        double bend = noise(x,z,57), crag = noise(x,z,13), detail = noise(x,z,5);
        double shape = 32*bend + 12*crag + 4*detail;
        double rim = 225 - Math.hypot(u, v*1.18) + shape;
        double stream = Math.abs(v - 27 - 12*Math.sin(u*.034) - 5*noise(x,0,32));
        double width = 4 + 2*noise(x,77,24) + 10*smooth(1-Math.abs(u+30)/35.0);
        boolean river = u > -55 && stream < width;
        if (rim < 0) {
            // Spill into the void only immediately beyond the eastern lip.
            if (river && u > 150 && rim > -4.5) return new Column(VOID, VOID, base, Blocks.AIR, false);
            return satellite(x,z,shape);
        }
        double valley = smooth((stream-width)/32) + smooth((-u-55)/40.0);
        double trail = Math.abs(v + 7*Math.sin(u*.043) + 3*noise(x,31,19));
        double meadow = smooth(Math.hypot(u,v)/37) * smooth((trail-3)/15);
        double ridge = Math.max(0, 1 - Math.hypot((u-30)/173.0, (v+98)/68.0));
        double mountain = Math.max(0, ridge*98 + 29*noise(x,z,40) + 11*crag + 4*detail);
        double relief = 8 + 13*bend + mountain + 4*noise(x,z,21);
        int top = base + 2 + (int)(meadow * Math.min(1,valley) * Math.max(-5,relief));
        int bottom = base - 24 - (int)(Math.sqrt(rim)*4 + 18*noise(x+63,z,26) + 6*crag);
        // Broken rock benches around the rim, keeping the outlet and trail level.
        if (rim < 24 && stream > width+4 && trail > 5) {
            double shelf = smooth(1-rim/24) * smooth((trail-5)/6) * smooth((stream-width-4)/8);
            top -= (int)(shelf * (16 + 7*crag + 5*detail));
            bottom = Math.min(bottom, top-9);
        }
        if (river) return new Column(bottom,base-3,base,Blocks.GRAVEL,false);
        boolean path = trail < 1.65 + detail*.8;
        Block cap = path ? (random(x,z)<.25 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH)
                : top > base+65+crag*6 ? Blocks.SNOW_BLOCK
                : top > base+41+crag*8 || rim < 9+crag*5 ? Blocks.STONE
                : stream < width+1.5 && u > -55 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK;
        return new Column(bottom,top,VOID,cap,path);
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
