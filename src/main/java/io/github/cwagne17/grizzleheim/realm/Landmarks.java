package io.github.cwagne17.grizzleheim.realm;

import java.util.*;
import net.minecraft.world.level.block.Blocks;

/** One bounded, immutable site plan per 640-block Highlands region. */
final class Landmarks {
    enum Kind { CABIN, TOWER, BRIDGE, RUIN, HALL }

    record Site(Kind kind, int x, int y, int z, int w, int d) {
        boolean clears(int px, int pz) {
            return Math.abs(px-x) <= w+6 && pz-z <= d+12 && pz-z >= -d-7;
        }

        long distance(int px, int pz) {
            long dx = x-px, dz = z-pz;
            return dx*dx + dz*dz;
        }
    }

    private record Region(long seed, int x, int z) {}
    private final Map<Region,List<Site>> cache = new LinkedHashMap<>();
    private final Highlands land;

    Landmarks(Highlands land) { this.land = land; }

    static int center(int coordinate) {
        return Math.floorDiv(coordinate + Highlands.SPACING/2, Highlands.SPACING)*Highlands.SPACING;
    }

    List<Site> near(long seed, int x, int z) {
        Region key = new Region(seed, center(x), center(z));
        synchronized (cache) {
            var found = cache.get(key);
            if (found != null) return found;
        }
        var sites = plan(key);
        synchronized (cache) {
            if (cache.size() >= 128) cache.remove(cache.keySet().iterator().next());
            cache.put(key, sites);
        }
        return sites;
    }

    // Visit concentric regions, stopping when the nearest possible unseen site is farther.
    Site nearest(long seed, Kind kind, int x, int z) {
        Site best = null;
        for (int ring=0; ring<=4; ring++) {
            for (int i=-ring; i<=ring; i++) for (int j=-ring; j<=ring; j++) {
                if (Math.max(Math.abs(i),Math.abs(j)) != ring) continue;
                for (Site s : near(seed,center(x)+640*i,center(z)+640*j)) {
                    if (s.kind == kind && (best == null || s.distance(x,z)<best.distance(x,z))) best=s;
                }
            }
            long bound = ring*640L+100;
            if (best != null && best.distance(x,z)<bound*bound) break;
        }
        return best;
    }

    private List<Site> plan(Region region) {
        int x=region.x, z=region.z;
        var rng = new SplittableRandom(region.seed ^ (341873128712L*x) ^ (132897987541L*z));
        List<Site> sites = new ArrayList<>();
        for (int n=0; n<60; n++) {
            Site bridge = crossing(x+rng.nextInt(45,157),z);
            if (bridge!=null) { sites.add(bridge); break; }
        }
        if ((x==0 && z==0) || rng.nextInt(4)==0) find(sites,rng,region,Kind.HALL,9,13,180);
        find(sites,rng,region,Kind.TOWER,4,4,120);
        find(sites,rng,region,Kind.CABIN,5,8,60);
        find(sites,rng,region,Kind.CABIN,4,5,55);
        find(sites,rng,region,Kind.RUIN,6,6,75);
        return List.copyOf(sites);
    }

    private Site crossing(int x, int center) {
        int first=80,last=-1;
        for (int i=4;i<=54;i++) {
            if (land.sample(x,center+i).water()!=Highlands.VOID) {
                first=Math.min(first,i);
                last=i;
            }
        }
        if (last-first<3) return null;
        int z=center+(first+last)/2, d=(last-first+1)/2+4;
        int y=land.sample(x,z).water()+2;
        for (int a=-3;a<=3;a++) for (int b=-d-5;b<=d+5;b++) {
            var c=land.sample(x+a,z+b);
            if (c.top()==Highlands.VOID || c.top()>y+1) return null;
            if (Math.abs(b)>=d-1 && (c.water()!=Highlands.VOID || Math.abs(c.top()-y)>1)) return null;
        }
        return new Site(Kind.BRIDGE,x,y,z,3,d);
    }

    private void find(List<Site> sites, SplittableRandom rng, Region region, Kind kind, int w, int d, int attempts) {
        Site best=null;
        double score=Double.NEGATIVE_INFINITY;
        for (int n=0;n<attempts;n++) {
            int u=rng.nextInt(-172,173), v=rng.nextInt(-140,141);
            if (kind==Kind.TOWER && n%2==0) v=rng.nextBoolean()? 14 : -15;
            if (kind==Kind.HALL && n%2==0) v=rng.nextInt(56,119);
            int x=region.x+u,z=region.z+v;
            if (Math.hypot(u,v*1.18)>184 || Math.hypot(u,v)<36 || Math.abs(v)<d+5) continue;
            if (sites.stream().anyMatch(s -> s.distance(x,z)<52*52)) continue;
            var center=land.sample(x,z);
            if (kind==Kind.CABIN && center.cap()!=Blocks.GRASS_BLOCK) continue;
            int limit=kind==Kind.TOWER ? 7 : 5;
            int lo=center.top(), hi=lo;
            // Reject steep footprints cheaply before checking every column and the approach.
            for (int a : new int[]{-w,w}) for (int b : new int[]{-d,d}) {
                int h=land.sample(x+a,z+b).top();
                lo=Math.min(lo,h); hi=Math.max(hi,h);
            }
            if (hi-lo>limit) continue;
            boolean ok=true;
            footprint:
            for (int a=-w-1;a<=w+1;a++) for (int b=-d-1;b<=d+4;b++) {
                var c=land.sample(x+a,z+b);
                lo=Math.min(lo,c.top()); hi=Math.max(hi,c.top());
                if (hi-lo>limit || c.water()!=Highlands.VOID || c.trail() || c.top()-c.bottom()<10) {
                    ok=false; break footprint;
                }
            }
            if (!ok || hi-land.sample(x,z+d+4).top()>3) continue;
            double rank=lo-hi + rng.nextDouble();
            if (kind==Kind.TOWER) rank+=Math.hypot(u,v)/34 + hi*.06 - Math.abs(v)*.025;
            if (kind==Kind.RUIN) rank+=Math.abs(v)*.04 + hi*.06;
            if (kind==Kind.CABIN) rank-=land.noise(x+70,z,36)*2;
            if (rank>score) {
                best=new Site(kind,x,hi,z,w,d);
                score=rank;
            }
        }
        if (best!=null) sites.add(best);
    }
}
