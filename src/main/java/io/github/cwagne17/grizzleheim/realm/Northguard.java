package io.github.cwagne17.grizzleheim.realm;

import java.util.List;
import static io.github.cwagne17.grizzleheim.realm.Landmarks.Kind.*;
import io.github.cwagne17.grizzleheim.realm.Landmarks.Site;

final class Northguard {
    static Site origin(int x,int z,int y) { return new Site(CABIN,x,y,z,0,0); }

    // SPAWN runs once on the owning protochunk. The guards are saved with ordinary entities.
    static final int[][] POSTS={{-4,54},{4,54},{-6,-22},{6,-22},{31,-11},{35,-4},
            {-13,56,12},{13,56,12},{-39,24},{0,40},{56,-14}};

    static void populate(net.minecraft.server.level.WorldGenRegion region) {
        var chunk=region.getCenter();
        for(var p:POSTS) {
            if ((p[0]>>4)!=chunk.x || (p[1]>>4)!=chunk.z) continue;
            var guard=io.github.cwagne17.grizzleheim.entity.ModEntities.BEAR_GUARD.get().create(region.getLevel());
            if (guard==null) continue;
            guard.moveTo(p[0]+.5,113+(p.length==3?p[2]:0),p[1]+.5,0,0);
            guard.setPersistenceRequired();
            guard.restrictTo(guard.blockPosition(),9);
            region.addFreshEntity(guard);
        }
    }

    static final List<Site> BUILDINGS=List.of(
        new Site(HALL,0,112,-46,13,19),
        new Site(TOWER,-13,112,54,4,4), new Site(TOWER,13,112,54,4,4),
        new Site(TOWER,-71,112,-39,4,4), new Site(TOWER,77,112,31,4,4),
        new Site(HALL,31,112,-26,8,12),
        new Site(CABIN,-32,112,-31,6,9), new Site(CABIN,-53,112,-33,5,10),
        new Site(CABIN,-68,112,-14,4,6),
        new Site(CABIN,-30,112,19,5,7), new Site(CABIN,-49,112,16,6,9),
        new Site(CABIN,-69,112,19,4,6), new Site(CABIN,-48,112,43,5,7),
        new Site(CABIN,-25,112,44,6,8), new Site(CABIN,28,112,18,6,9),
        new Site(CABIN,53,112,18,5,7), new Site(CABIN,42,112,46,7,8),
        new Site(CABIN,66,112,48,4,6));

    // Signed distance to graded corridors. End caps blend into undisturbed relief.
    static double road(int x,int z) {
        double eastWest=Math.max(Math.abs(z-Highlands.track(x))-(Math.abs(x)<80?3:1.8),Math.max(-313-x,x-255));
        double south=Math.max(Math.abs(x-Highlands.south(z))-(z<74?5:1.8),Math.max(-29-z,z-274));
        double road=Math.min(eastWest,south);
        if (Math.abs(x)<90 && Math.abs(z)<90) {
            road=Math.min(road,Math.hypot(x,z+7)-17);
            road=Math.min(road,Math.hypot(x-56,z+30)-14);
            road=Math.min(road,Math.max(Math.abs(x-56)-2,Math.max(-30-z,z)));
            road=Math.min(road,Math.max(Math.abs(x)-76,Math.min(Math.abs(z-32)-2,Math.max(-49-x,Math.abs(z-60)-2))));
            road=Math.min(road,Math.max(Math.abs(Math.abs(x)-39)-2,Math.max(-1-z,z-60)));
            for (Site s:BUILDINGS) {
                int start=s.z()+s.d();
                int end=start<0?0:start<32?32:60;
                road=Math.min(road,Math.max(Math.abs(x-s.x())-1.6,Math.max(start-z,z-end)));
            }
        }
        return road;
    }

    static boolean paved(int x,int z) {
        return Math.abs(x-Regions.TEST.x())<14 && Math.abs(z)<15 || road(x,z)<1;
    }

    static boolean reserved(int x,int z) {
        return (x>=-40 && x<=10 && z>=72 && z<=100) || (Math.abs(x)<86 && z>=-73 && z<78) || road(x,z)<5 ||
                Math.hypot(x-Regions.TEST.x(),z)<34;
    }
}
