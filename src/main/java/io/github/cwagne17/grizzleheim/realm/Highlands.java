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
        if(region!=Regions.HOME && region!=Regions.TEST)
            return province(Chapter.at(x,z),x,z);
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

    static double bend(int z) {
        return 11*Math.sin(z*.084)*smooth((z+34)/28.0)*smooth((100-z)/28.0);
    }

    static boolean clear(int u,int v) {
        return Math.abs(u-bend(v))<10 && v>=-80 && v<132 ||
                Math.abs(u)<49 && v>=-176 && v<=-57 ||
                Math.abs(u)<53 && v>=20 && v<=71 ||
                Math.abs(u)<32 && v>=-28 && v<=12 ||
                Math.abs(u)<20 && v>=65 && v<=133 ||
                Math.hypot(u+66,v-4)<14;
    }

    private Column province(Chapter c,int x,int z) {
        Regions r=c.region;
        int u=x-r.x(),v=z-r.z(),base=r.floor();
        double wide=noise(x,z,58),rock=noise(x,z,15),fine=noise(x,z,6);
        double radius=switch(c) {
            case SAVARSTAAD_PASS -> Math.hypot(u*1.16,v*.88);
            case VIGRID_ROUGHLAND -> Math.hypot(u*.86,v*1.15)+48*Math.sin(u*.026);
            case MIRKHOLM_KEEP -> Math.hypot(u+62*Math.sin(v*.018),v);
            case NIDAVELLIR -> Math.pow(Math.pow(u,4)+Math.pow(v,4),.25);
            case RAVENSCAR -> Math.hypot(u*1.23,v*.89)+42*Math.cos(Math.atan2(v,u)*6);
            case WINTERTUSK -> Math.hypot(u*.84,v*1.11)+28*Math.sin(v*.04);
        };
        double river=Math.abs(v+42+Math.sin(u*.041)*8);
        double rim=r.radius()-radius+(wide*46+rock*15+fine*3)*smooth((river-10)/30);
        boolean water=c==Chapter.SAVARSTAAD_PASS || c==Chapter.WINTERTUSK || c==Chapter.MIRKHOLM_KEEP;
        boolean ice=c==Chapter.WINTERTUSK;
        double width=6+Math.abs(3*noise(x,0,24))+(ice?25*smooth((Math.abs(u)-45)/42.0):0);
        if(rim<0) {
            if(water && river<width && rim>-4) return ice ? new Column(base-80,base-3,VOID,Blocks.BLUE_ICE,false)
                    :new Column(VOID,VOID,base-3,Blocks.AIR,false);
            return rim<-55 && rim>-163 ? satellite(x,z,rock*30) : AIR;
        }
        int bottom=base-34-(int)(Math.sqrt(rim)*3.9+14*rock+10*wide);
        double trail=Math.abs(u-bend(v));
        boolean path=trail<2.2+fine*.6 && v>=-77 && v<=121 ||
                Math.abs(u)<41 && Math.abs(v-52)<=2 || Math.abs(u)<25 && Math.abs(v-4)<=1;
        double outside=Math.max(Math.abs(u)-49,Math.max(v+57,-176-v));
        double relief=switch(c) {
            case SAVARSTAAD_PASS -> 17+22*wide+6*rock;
            case VIGRID_ROUGHLAND -> 52+36*wide+18*rock+10*fine;
            case MIRKHOLM_KEEP -> 25+42*wide+9*rock;
            case NIDAVELLIR -> 22+28*wide+6*rock;
            case RAVENSCAR -> 54+60*wide+24*rock;
            case WINTERTUSK -> 49+54*wide+14*rock;
        };
        double grade=smooth((Math.abs(u)-52)/57.0)+smooth((Math.abs(v+20)-165)/64.0);
        int top=base+(int)(Math.min(1,grade)*relief);
        if(water && river<width+8) {
            double d=river-width;
            if(d<0) {
                int bed=base-4-(int)(4*smooth(-d/width));
                return ice?new Column(bottom,base-3,VOID,Blocks.ICE,false):new Column(bottom,bed,base-3,Blocks.GRAVEL,false);
            }
            top=base-3+(int)(3*smooth(d/4)+smooth(d/8)*(top-base));
        }
        if(!water && river<9 && c!=Chapter.NIDAVELLIR)
            top-=(int)(smooth((9-river)/5)*(c==Chapter.RAVENSCAR?66:31));
        if(c==Chapter.NIDAVELLIR && outside<25)
            top=base+(int)((39+9*wide+5*rock)*smooth((25-outside)/25));
        if(c==Chapter.VIGRID_ROUGHLAND && v<-157)
            top+=(int)(66*smooth((-v-157)/45.0));
        if(c==Chapter.RAVENSCAR && v<-60)
            top-=(int)(44*smooth((Math.abs(u)-40)/24.0));
        if(Math.hypot(u+66,v-4)<14) top=base;
        top=Math.min(282,top);
        Block cap=path ? (ice?Blocks.CALCITE:Blocks.COARSE_DIRT)
                :ice || top>base+80 ? Blocks.SNOW_BLOCK
                :top>base+37 || rim<10 || top<base-12 ? Blocks.STONE : Blocks.GRASS_BLOCK;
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
