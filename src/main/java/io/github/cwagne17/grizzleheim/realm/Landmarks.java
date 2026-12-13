package io.github.cwagne17.grizzleheim.realm;

import java.util.*;
import net.minecraft.world.level.block.Blocks;

/** One bounded, immutable site plan for the Northguard hinterland. */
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

    synchronized List<Site> near(long seed,int x,int z) {
        if (Math.abs(x)>368 || Math.abs(z)>368) return List.of();
        Region key=new Region(seed,0,0);
        if (cache.size()>=128) cache.clear();
        return cache.computeIfAbsent(key,this::plan);
    }

    Site nearest(long seed, Kind kind,int x,int z) {
        return near(seed,0,0).stream().filter(s->s.kind==kind)
                .min(Comparator.comparingLong(s->s.distance(x,z))).orElse(null);
    }

    private List<Site> plan(Region region) {
        int offset=new SplittableRandom(region.seed).nextInt(-9,10);
        int east=244+offset, west=-211+offset;
        return List.of(new Site(Kind.BRIDGE,0,112,87,3,16),
                new Site(Kind.TOWER,158,112,(int)Highlands.track(158)-10,4,4),
                new Site(Kind.CABIN,east,112,(int)Highlands.track(east)-13,5,8),
                new Site(Kind.HALL,west,112,(int)Highlands.track(west)-18,9,13),
                new Site(Kind.RUIN,-306,112,(int)Highlands.track(-306)-11,6,6),
                new Site(Kind.CABIN,(int)Highlands.south(265)+11,112,265,4,5));
    }
}
