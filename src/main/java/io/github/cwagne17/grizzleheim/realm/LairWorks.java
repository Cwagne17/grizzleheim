package io.github.cwagne17.grizzleheim.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import static net.minecraft.world.level.block.Blocks.*;
import static io.github.cwagne17.grizzleheim.realm.Chapter.*;
import static io.github.cwagne17.grizzleheim.realm.Landmarks.Kind.*;

/** Local coordinates relative to the road. Write only the owning chunk, including across doorways. */
final class LairWorks {
    private final WorldGenLevel level;
    private final ChunkPos chunk;
    private final Chapter c;
    private final Regions r;
    private final Highlands hills;
    private final Block wall,accent,light;
    private final int x0,z0;
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();

    LairWorks(WorldGenLevel level,ChunkPos chunk,Chapter c,Highlands hills) {
        this.level=level;this.chunk=chunk;this.c=c;this.hills=hills;r=c.region;
        x0=chunk.getMinBlockX()-r.x();z0=chunk.getMinBlockZ()-r.z();
        wall=c.wall;accent=c.trim;
        light=c==SAVARSTAAD_PASS || c==MIRKHOLM_KEEP?SHROOMLIGHT:SEA_LANTERN;
    }

    private void box(int x,int y,int z,int x2,int y2,int z2,Block b) {
        int endX=Math.min(x2,x0+15),endZ=Math.min(z2,z0+15);
        for(int i=Math.max(x,x0);i<=endX;i++) for(int j=Math.max(z,z0);j<=endZ;j++)
            for(int k=y;k<=y2;k++)
                level.setBlock(pos.set(r.x()+i,r.floor()+k,r.z()+j),b.defaultBlockState(),18);
    }
    private void post(int x,int z,int base,int top,Block b) { box(x,base,z,x,top,z,b); }
    private void put(int x,int y,int z,Block b) { post(x,z,y,y,b); }

    private void lodge(int x,int z,Landmarks.Kind kind,int w,int d) {
        if(Math.abs(x0+8-x)>w+15 || Math.abs(z0+8-z)>d+15) return;
        var site=new Landmarks.Site(kind,r.x()+x,r.floor(),r.z()+z,w,d);
        new NordicWorks(level,chunk,site,hills).build();
    }
    private void arch(int x,int z,int width,int height) {
        for(int s:new int[]{-1,1}) {
            int a=x+s*width;
            box(a-1,0,z-1,a+1,height,z+1,wall);
            box(a-1,2,z-1,a+1,3,z+1,CHISELED_STONE_BRICKS);
            post(a,z+2,1,height-3,accent);
            put(a,height-2,z+2,light);
            for(int i=0;i<=width;i++) {
                int h=height-i/2;
                box(x+i*s,h,z-1,x+i*s,h+2,z+1,wall);
                put(x+i*s,h+2,z+2,accent);
            }
        }
        put(x,height,z+2,light);
        post(x,z, height+3,height+5,CHISELED_DEEPSLATE);
    }
    private void tower(int x,int z,int h) {
        for(int a=-4;a<=4;a++) for(int b=-4;b<=4;b++) {
            int d=Math.max(Math.abs(a),Math.abs(b));
            if(d==4 && Math.abs(a)+Math.abs(b)>6) continue;
            if(d>=3) {
                post(x+a,z+b,0,h,wall);
                if(Math.min(Math.abs(a),Math.abs(b))==0)
                    post(x+a,z+b,h-6,h-2,light);
                put(x+a,h+1,z+b,accent);
            }
            if(c==RAVENSCAR || c==WINTERTUSK) {
                post(x+a,z+b,h+2,h+3+(4-d)*3,c==RAVENSCAR?OBSIDIAN:BLUE_ICE);
                if(d==0) post(x,z,h+15,h+18,light);
            } else if(d==4 && (a+b)%2==0) post(x+a,z+b,h+2,h+3,wall);
        }
        if(c!=RAVENSCAR && c!=WINTERTUSK) {
            box(x-2,h,z-2,x+2,h,z+2,SPRUCE_PLANKS);
            box(x-1,1,z+3,x+1,4,z+4,AIR);
        }
    }
    private void bridge() {
        Block deck=c==WINTERTUSK?BLUE_ICE:c==SAVARSTAAD_PASS?SPRUCE_PLANKS:POLISHED_DEEPSLATE;
        for(int z=-57;z<=-27;z++) {
            box(-4,0,z,4,0,z,deck);
            for(int s:new int[]{-1,1}) {
                put(s*4,1,z,wall);
                if(z%6==0) {
                    post(s*4,z,-2,2,CHISELED_STONE_BRICKS);
                    put(s*4,3,z,light);
                }
                if(c==RAVENSCAR) put(s*3,0,z,AMETHYST_BLOCK);
            }
            if(z%6==0 && c!=RAVENSCAR) {
                int floor=hills.sample(r.x(),r.z()+z).top()-r.floor();
                box(-3,Math.min(-1,floor),z,3,-1,z,wall);
            }
        }
    }

    private void tent(int x,int z,Block cloth) {
        for(int i=-4;i<=4;i++) {
            int h=6-Math.abs(i);
            box(x+i,h,z-4,x+i,h,z+4,cloth);
            post(x+i,z-4,1,h,SPRUCE_PLANKS);
            if(Math.abs(i)==4) box(x+i,1,z-4,x+i,2,z+4,SPRUCE_PLANKS);
        }
        put(x-2,1,z,BARREL);put(x-2,2,z,LANTERN);
        put(x+2,1,z,CRAFTING_TABLE);
        box(x-1,1,z-3,x+1,1,z-1,HAY_BLOCK);
    }

    void build(int u,int v) {
        if(v>=11) {
            lodge(-26,38,CABIN,6,8);
            lodge(26,36,c==MIRKHOLM_KEEP || c==WINTERTUSK?HALL:CABIN,
                    c==MIRKHOLM_KEEP || c==WINTERTUSK?9:5,10);
            lodge(41,58,TOWER,4,4);
            if(c==MIRKHOLM_KEEP || c==WINTERTUSK) lodge(-42,59,CABIN,5,6);
            if(c==RAVENSCAR) tower(-41,32,25);
            tent(-10,79,BROWN_WOOL);
            box(2,0,75,5,0,79,COARSE_DIRT);
            put(4,1,78,BARREL);put(4,2,78,LANTERN);put(3,1,76,HAY_BLOCK);
            put(3,1,77,CARTOGRAPHY_TABLE);
            arch(0,58,6,9);
            for(int x:new int[]{-15,-9,9,15}) {
                post(x,55,1,3,SPRUCE_LOG);put(x,4,55,LANTERN);
            }
        }
        if(v>=-27 && v<=22) {
            tent(-18,-6,accent);
            tent(19,-9,c==WINTERTUSK?LIGHT_BLUE_WOOL:GRAY_WOOL);
            put(0,1,-12,CAMPFIRE);
            lodge(-66,4,RUIN,6,6);
            put(-63,1,7,GOLD_BLOCK);
        }
        if(v>=-66 && v<=-19 && c!=NIDAVELLIR) bridge();
        if(v>-24 || Math.abs(u)>65) return;
        // Inlaid light keeps a readable boundary around the fighting space.
        switch(c) {
            case SAVARSTAAD_PASS -> stockade();
            case MIRKHOLM_KEEP -> citadel();
            case VIGRID_ROUGHLAND -> stronghold();
            case NIDAVELLIR -> sanctuary();
            case RAVENSCAR -> spire();
            case WINTERTUSK -> palace();
        }
        for(int side:new int[]{-1,1}) for(int z=-137;z<=-113;z+=6) {
            put(side*5,0,z,light);
            put(side*5,0,z-1,accent);
        }
    }

    private void court(int w,int depth,int h) {
        for(int s:new int[]{-1,1}) {
            box(s*w,0,-depth,s*w,h,-71,wall);
            box(-w,0,-71,w,h,-71,wall);
            box(-w,0,-depth,w,h,-depth,wall);
            for(int a=-w;a<=w;a+=4) {
                post(a,-71,h+1,h+2,wall);
                if(c==SAVARSTAAD_PASS) post(a,-70,1,h+1,STRIPPED_DARK_OAK_LOG);
            }
            for(int z=-depth;z<-71;z+=6) {
                post(s*w,z,h+1,h+2,wall);
                put(s*(w-1),1,z,BARREL);put(s*(w-1),2,z,LANTERN);
            }
        }
        box(-5,1,-73,5,h+3,-68,AIR);
        arch(0,-70,6,h+4);
    }
    private void stockade() {
        court(39,154,6);
        for(int s:new int[]{-1,1}) {
            lodge(12*s,-71,TOWER,4,4);
            lodge(27*s,-120,CABIN,6,11);
            tent(23*s,-87,RED_WOOL);
            box(8*s,1,-87,8*s,1,-82,SPRUCE_LOG);
            post(s*6,-67,1,8,DARK_OAK_LOG);
            box(Math.min(6*s,9*s),6,-67,Math.max(6*s,9*s),9,-67,RED_WOOL);
        }
        fireRing(-91);
        lodge(0,-129,HALL,12,17);
        box(-3,1,-112,3,5,-110,AIR);
        box(-2,1,-135,2,2,-123,AIR);
    }
    private void fireRing(int z) {
        for(int x=-4;x<=4;x++) for(int i=-4;i<=4;i++) {
            int d=x*x+i*i;
            if(d<=16) put(x,0,z+i,d<8?POLISHED_BLACKSTONE:STONE_BRICKS);
            if(d<6) put(x,1,z+i,CAMPFIRE);
        }
    }
    private void citadel() {
        court(40,158,8);
        for(int s:new int[]{-1,1}) {
            lodge(s*15,-71,TOWER,4,4);
            lodge(s*26,-125,HALL,8,12);
            lodge(s*33,-89,CABIN,5,7);
            box(s*8,1,-99,s*8,6,-99,BLUE_WOOL);
            for(int a=12;a<=23;a+=5) {
                post(s*a,-86,1,2,SPRUCE_LOG);put(s*a,3,-86,TARGET);
                box(s*a,1,-110,s*a,4,-106,IRON_BARS);
                put(s*a,1,-104,ANVIL);
            }
        }
        lodge(0,-132,HALL,13,18);
        box(-3,1,-114,3,6,-110,AIR);
        box(-3,1,-137,3,2,-120,AIR);
        box(-2,0,-145,2,0,-74,BLUE_WOOL);
        for(int i=-3;i<=3;i++) put(i,14-Math.abs(i),-68,QUARTZ_BLOCK);
    }
    private void stronghold() {
        court(36,155,13);
        for(int s:new int[]{-1,1}) {
            tower(s*13,-70,20);tower(s*32,-105,25);
            box(Math.min(s*8,s*26),0,-102,Math.max(s*8,s*26),10,-80,STONE_BRICKS);
            box(Math.min(s*8,s*24),1,-100,Math.max(s*8,s*24),7,-82,AIR);
            box(Math.min(s*7,s*10),1,-94,Math.max(s*7,s*10),5,-88,AIR);
            for(int z=-98;z<=-84;z+=4) {
                put(s*21,1,z,BARREL);put(s*21,2,z,LANTERN);put(s*17,1,z,BLAST_FURNACE);
            }
            box(s*6,0,-104,s*6,12,-76,DEEPSLATE_BRICKS);
            box(s*6,1,-94,s*6,6,-88,AIR);
        }
        box(-6,12,-104,6,13,-75,STONE_BRICKS);
        box(-24,0,-154,24,21,-105,STONE_BRICKS);
        box(-22,1,-152,22,19,-107,AIR);
        box(-4,1,-108,4,9,-104,AIR);
        arch(0,-105,6,12);
        for(int z=-99;z<-76;z+=6) for(int side:new int[]{-1,1})
            put(5*side,4,z,light);
        colonnade(15,19);
        throne(-147);
    }
    private void colonnade(int w,int h) {
        for(int s:new int[]{-1,1}) for(int z=-144;z<=-108;z+=9) {
            int x=s*w;
            box(x-1,0,z-1,x+1,h,z+1,wall);
            box(x-2,1,z-2,x+2,2,z+2,CHISELED_STONE_BRICKS);
            box(x-2,h-2,z-2,x+2,h,z+2,accent);
            post(x-s*2,z,3,h-3,light);
        }
    }
    private void throne(int z) {
        for(int a=0;a<4;a++)
            box(a-8,a,z-3,8-a,a,z+7-a,accent);
        box(-3,4,z,3,12,z+1,wall);
        box(-3,4,z+2,3,5,z+4,accent);
        for(int s:new int[]{-1,1}) post(s*3,z+2,4,10,light);
        post(0,z+2,7,13,GOLD_BLOCK);
    }

    private void sanctuary() {
        // Carved under the mountain. The approach tunnel starts before the rock face.
        box(-6,1,-101,6,12,-31,AIR);
        box(-6,0,-102,6,0,-31,POLISHED_DEEPSLATE);
        arch(0,-41,8,15);
        for(int z=-90;z<-47;z+=10) arch(0,z,5,9);
        for(int s:new int[]{-1,1}) {
            int x=s*23;
            box(x-10,1,-94,x+10,16,-65,AIR);
            box(Math.min(0,x),1,-83,Math.max(0,x),8,-77,AIR);
            box(x-8,0,-90,x+8,0,-69,MOSS_BLOCK);
            for(int i=-6;i<=6;i+=4) {
                post(x+i,-88,1,10,DEEPSLATE_BRICKS);
                post(x+i,-88,11,14,light);
                post(x+i,-87,1,4,AMETHYST_BLOCK);
            }
            box(x-1,0,-86,x+1,0,-84,OXIDIZED_COPPER);
            for(int a:new int[]{-1,1}) post(x+3*a,-86,1,4,light);
            put(x,1,-85,s<0?COPPER_BLOCK:EMERALD_BLOCK);
            for(int z=-80;z>=-100;z--) put(4*s,0,z,SEA_LANTERN);
        }
        box(-27,1,-155,27,27,-100,AIR);
        for(int i=-25;i<=25;i++) for(int z=-153;z<=-101;z++) {
            double d=Math.hypot(i,z+132);
            put(i,0,z,d>17 && d<20 && Math.abs(i)>3?WATER:MOSS_BLOCK);
            if(Math.abs(i)>4 && d>21 && (i+z)%9==0) {
                post(i,z,1,3,AMETHYST_BLOCK);put(i,4,z,light);
            }
        }
        box(-3,0,-146,3,24,-140,DARK_OAK_LOG);
        for(int i=-16;i<=16;i++) {
            int y=12+Math.abs(i)/2;
            box(i,y,-145,i,y+2,-140,SPRUCE_LOG);
            box(i,y+3,-151,i,24,-134,MOSS_BLOCK);
            if(i%4==0) post(i,-135,9+Math.abs(i)/2,y+4,GLOWSTONE);
            if(i%6==0) box(i,1,-143,i,3,-135,DARK_OAK_LOG);
        }
        for(int i=-15;i<=15;i+=5) {
            post(i,-139,5+Math.abs(i)/2,12+Math.abs(i)/2,SPRUCE_LOG);
            put(i,4+Math.abs(i)/2,-139,SHROOMLIGHT);
        }
        colonnade(21,26);
    }
    private void spire() {
        arch(0,-68,7,15);
        for(int s:new int[]{-1,1}) {
            tower(15*s,-79,31);tower(23*s,-136,52);
            for(int z=-108;z<=-89;z+=5) {
                box(Math.min(8*s,14*s),0,z,Math.max(8*s,14*s),6,z+1,BOOKSHELF);
                put(7*s,1,z,BREWING_STAND);put(7*s,0,z,OBSIDIAN);
            }
        }
        for(int i=-26;i<=26;i++) for(int j=-26;j<=26;j++) {
            double d=Math.hypot(i,j);
            if(d>26) continue;
            put(i,0,j-131,d%6<1?AMETHYST_BLOCK:POLISHED_BLACKSTONE);
            if(d>24 && (j<0 || Math.abs(i)>4)) {
                post(i,j-131,1,4,wall);post(i,j-131,5,10,PURPLE_STAINED_GLASS);
            }
        }
        for(int n=0;n<12;n++) {
            int x=(int)Math.round(21*Math.cos(n*Math.PI/6)),z=-131+(int)Math.round(21*Math.sin(n*Math.PI/6));
            if(n!=3) tower(x,z,17+(n%3)*6);
        }
        for(int h=0;h<=10;h++) {
            int w=Math.min(h,10-h);
            box(-w,15+h,-131-w,w,15+h,-131+w,AMETHYST_BLOCK);
            put(0,15+h,-131-w,light);
        }
    }
    private void palace() {
        court(43,161,14);
        for(int s:new int[]{-1,1}) {
            tower(s*14,-71,24);tower(s*37,-89,30);tower(s*38,-148,39);
            for(int x=21;x<=33;x+=4) post(s*x,-72,0,16+(x%5),BLUE_ICE);
            box(s*17,1,-99,s*17,15,-79,BLUE_ICE);
            box(s*18,1,-99,s*18,15,-79,PACKED_ICE);
            for(int z=-98;z<-80;z+=5) post(s*16,z,1,10,light);
        }
        box(-30,0,-158,30,30,-103,PACKED_ICE);
        box(-28,1,-156,28,27,-105,AIR);
        box(-6,1,-106,6,14,-101,AIR);
        arch(0,-102,8,20);
        for(int x=-28;x<=28;x++) for(int z=-155;z<=-105;z++)
            put(x,0,z,Math.abs(x)<4 || Math.hypot(x,z+129)%8<2?QUARTZ_BRICKS:BLUE_ICE);
        colonnade(20,27);
        for(int x=-28;x<=28;x+=7) box(x,26,-156,x,27,-106,SEA_LANTERN);
        throne(-149);
    }
}
