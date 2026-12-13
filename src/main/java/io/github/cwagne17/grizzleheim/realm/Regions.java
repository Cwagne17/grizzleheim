package io.github.cwagne17.grizzleheim.realm;

import java.util.List;

/** Bounded terrain envelopes. Reservations have no generation or active route. */
record Regions(String id, int x, int z, int radius, int elevation, double forest, String route) {
    static final Regions HOME = new Regions("northguard",0,0,610,110,.68,"waystone");
    static final Regions TEST = new Regions("waystone",4096,0,92,138,.48,"northguard");
    static final List<Regions> ACTIVE = List.of(HOME,TEST);
    static Regions at(int x,int z) {
        for (var r : ACTIVE)
            if (Math.abs(x-r.x)<r.radius+200 && Math.abs(z-r.z)<r.radius+200) return r;
        Chapter chapter=Chapter.at(x,z);
        return chapter==null?null:chapter.region;
    }

    int gateX() { return this==HOME ? 56 : x; }
    int gateZ() { return this==HOME ? -30 : this==TEST ? z : z+112; }
    int floor() { return elevation+2; }
}
