package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.entity.*;
import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** One server-side encounter per active champion. Disconnects and reloads clear transient participation. */
public final class Champion {
    private final Chapter c;
    private final ServerBossEvent bar;
    private final Set<UUID> attackers=new HashSet<>();
    private int empty;
    private Vec3 warning;

    public Champion(int role) {
        c=Chapter.values()[role-1];
        bar=new ServerBossEvent(Component.literal(c.boss),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.NOTCHED_10);
    }
    private boolean eligible(ServerPlayer p) {
        return Campaign.area(p)==c && p.isAlive() && !p.isSpectator() && c.unlocked(p) && c.done(p,"lair")
                && p.distanceToSqr(c.pos(0,-129).getCenter())<28*28;
    }
    public boolean hit(ServerPlayer p) {
        if(!eligible(p)) return false;
        attackers.add(p.getUUID());
        return true;
    }
    public void clear() { bar.removeAllPlayers(); attackers.clear(); warning=null; }
    public void finish(Folk f,ServerLevel world) {
        for(ServerPlayer p:world.players()) if(attackers.contains(p.getUUID()) && eligible(p)) {
            Rewards.ALL.get(c).victory(p);
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,net.minecraft.sounds.SoundSource.MUSIC,.8f,1);
        }
        clear();
    }
    public void tick(Folk f,ServerLevel world) {
        if(!f.isAlive()) { clear(); return; }
        Vec3 center=Vec3.atBottomCenterOf(c.pos(0,-129));
        if(f.tickCount%5==0) {
            for(var p:List.copyOf(bar.getPlayers())) if(!eligible(p)) bar.removePlayer(p);
            for(var p:world.players()) if(eligible(p)) bar.addPlayer(p);
            bar.setProgress(f.getHealth()/f.getMaxHealth());
        }
        if(bar.getPlayers().isEmpty()) empty++; else empty=0;
        if(empty>120 || f.distanceToSqr(center)>20*20) {
            clear();
            f.setTarget(null); f.getNavigation().stop(); f.setHealth(f.getMaxHealth());
            f.teleportTo(center.x,center.y,center.z);
            empty=0;
            return;
        }
        boolean enraged=f.getHealth()<f.getMaxHealth()*.5;
        bar.setColor(enraged?BossEvent.BossBarColor.RED:BossEvent.BossBarColor.YELLOW);
        int phase=f.tickCount%(enraged?78:112);
        if(phase==0 && f.getTarget() instanceof ServerPlayer p && eligible(p)) {
            warning=switch(c) {
                case VIGRID_ROUGHLAND,WINTERTUSK -> f.position();
                default -> p.position();
            };
            f.playSound(SoundEvents.BELL_BLOCK,1,.6f);
        }
        if(warning==null) return;
        double radius=c==Chapter.VIGRID_ROUGHLAND?5:c==Chapter.WINTERTUSK?6:3;
        if(phase<26) {
            if(phase%3==0) for(int i=0;i<24;i++) {
                double a=i*Math.PI/12;
                world.sendParticles(ParticleTypes.FLAME,warning.x+radius*Math.cos(a),warning.y+.25,
                        warning.z+radius*Math.sin(a),1,0,0,0,0);
            }
            return;
        }
        if(c==Chapter.SAVARSTAAD_PASS || c==Chapter.MIRKHOLM_KEEP) {
            Vec3 dash=warning.subtract(f.position()).normalize().scale(c==Chapter.MIRKHOLM_KEEP?1.7:1.2);
            f.setDeltaMovement(dash.x,.15,dash.z);
            f.hasImpulse=true;
        }
        world.sendParticles(c==Chapter.WINTERTUSK?ParticleTypes.SNOWFLAKE:ParticleTypes.EXPLOSION,
                warning.x,warning.y+.8,warning.z,15,radius*.45,.3,radius*.45,0);
        f.playSound(SoundEvents.GENERIC_EXPLODE,.65f,1.2f);
        for(var p:bar.getPlayers()) {
            if(!eligible(p) || !f.hasLineOfSight(p) || p.distanceToSqr(warning)>radius*radius) continue;
            if(c==Chapter.NIDAVELLIR || c==Chapter.WINTERTUSK)
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,50,2));
            if(c==Chapter.VIGRID_ROUGHLAND) p.knockback(1.3,f.getX()-p.getX(),f.getZ()-p.getZ());
            p.hurt(c==Chapter.RAVENSCAR?f.damageSources().indirectMagic(f,f):f.damageSources().mobAttack(f),enraged?6:4);
        }
        warning=null;
    }
}
