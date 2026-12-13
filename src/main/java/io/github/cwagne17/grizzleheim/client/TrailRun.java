package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.*;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import java.util.*;

/** Isolated input rehearsal. No server-side quest or damage calls. */
final class TrailRun {
    private record Point(double x,double z,Kind speaker) {}
    private static final List<Point> path=new ArrayList<>();
    private static void walk(int... coords) {
        for(int i=0;i<coords.length;i+=2) path.add(new Point(coords[i]+.5,coords[i+1]+.5,null));
    }
    private static void hall() {
        walk(0,-24,0,-34,4,-38,4,-53);
        path.add(new Point(.5,-53.5,Kind.BEAR_CHIEFTAIN));
        walk(4,-53,4,-38,0,-34,0,-24);
    }
    static {
        walk(0,3,9,0,9,-19);
        hall();
        walk(-10,-17,-10,0,-23,0);
        path.add(new Point(-22.5,-3.5,Kind.BEAR_MERCHANT));
        walk(-23,0,-15,0,75,0,100,0,130,-8,147,-10,173,-7,194,0,213,5,232,9,
                213,5,194,0,173,-7,147,-10,130,-8,100,0,75,0,10,0,10,-18);
        hall();
        walk(11,-19,11,0,44,0,44,-32,47,-35,-4094,116,-4094,83,-4096,64);
        path.add(new Point(-4098.5,51.5,Kind.BEAR_CIVILIAN));
        walk(-4092,8,-4092,-19,-4096,-30,-4096,-67,-4096,-80,-4091,-91,-4096,-105,
                -4096,-120,-4096,-129,-4096,-105,-4091,-91,-4096,-80,-4096,-30,-4092,-19,-4092,8,
                -4096,69,-4096,112,43,-25,43,0,10,0,10,-18);
        hall();
    }
    private static int ticks,step,elapsed;
    private static boolean pause;
    static void tick(Minecraft mc) {
        var p=mc.player;
        if(p==null || step>=path.size()) return;
        if(++ticks==1) { pause=mc.options.pauseOnLostFocus; mc.options.pauseOnLostFocus=false; }
        if(ticks==25) p.connection.sendCommand("highlands trail");
        if(ticks==55) p.connection.sendCommand("give @s iron_sword");
        if(ticks==60) p.connection.sendCommand("item replace entity @s armor.chest with iron_chestplate");
        if(ticks==65) p.connection.sendCommand("item replace entity @s armor.legs with iron_leggings");
        if(ticks==70) p.connection.sendCommand("gamemode survival");
        if(ticks<100 || p.level().dimension()!=RealmPreview.KEY) return;
        mc.options.keyUp.setDown(false);
        mc.options.keyJump.setDown(false);
        if(++elapsed>650 || p.isDeadOrDying()) {
            com.mojang.logging.LogUtils.getLogger().warn("Trail stopped at {} {}",step,p.position());
            step=path.size(); mc.options.pauseOnLostFocus=pause; return;
        }
        Point point=path.get(step);
        if(elapsed==1 || elapsed%100==0)
            com.mojang.logging.LogUtils.getLogger().info("Trail {} {} from {} hp={}",step,point,p.position(),p.getHealth());
        if(p.containerMenu instanceof Council menu) {
            mc.gameMode.handleInventoryButtonClick(menu.containerId,0);
            step++; elapsed=0; return;
        }
        if(mc.screen!=null) return;
        double dx=point.x-p.getX(),dz=point.z-p.getZ();
        double distance=Math.hypot(dx,dz);
        var nearby=mc.level.getEntitiesOfClass(Folk.class,p.getBoundingBox().inflate(7),f->f.isAlive() && p.hasLineOfSight(f));
        nearby.sort(Comparator.comparingDouble(p::distanceToSqr));
        for(var f:nearby) {
            boolean enemy=f.allegiance().hostile();
            if(!enemy && (point.speaker!=f.kind || distance>4)) continue;
            dx=f.getX()-p.getX(); dz=f.getZ()-p.getZ();
            p.setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
            if(p.distanceTo(f)<2.8) {
                if(!enemy && ticks%6==0) mc.gameMode.interact(p,f,InteractionHand.MAIN_HAND);
                if(enemy && p.getAttackStrengthScale(0)>.98) {
                    mc.gameMode.attack(p,f);
                    p.swing(InteractionHand.MAIN_HAND);
                }
                return;
            }
            distance=5;
            break;
        }
        if(distance<(Math.abs(point.z+35)<1 || point.z==112.5?.35:.85) && point.speaker==null) {
            if(++step==path.size()) mc.options.pauseOnLostFocus=pause;
            elapsed=0; return;
        }
        if(distance>100) return;
        p.setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
        p.setXRot(0);
        mc.options.keyUp.setDown(true);
        mc.options.keyJump.setDown(p.horizontalCollision);
    }
}
