package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.Folk;
import io.github.cwagne17.grizzleheim.realm.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="grizzleheim",value=Dist.CLIENT)
public final class Score {
    private static Track current;
    private static int calm;

    private static class Track extends AbstractTickableSoundInstance {
        final String key;
        Track(String key) {
            super(SoundEvent.createVariableRangeEvent(new ResourceLocation("grizzleheim","music."+key)),
                    SoundSource.MUSIC,RandomSource.create());
            this.key=key;
            relative=true;
            attenuation=Attenuation.NONE;
            volume=.01f;
        }
        @Override public void tick() {
            if(this==current) volume=Math.min(.68f,volume+.014f);
            else if((volume-=.017f)<=0) { volume=0; stop(); }
        }
    }

    @SubscribeEvent public static void update(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(p==null || mc.level.dimension()!=RealmPreview.KEY || mc.options.getSoundSourceVolume(SoundSource.MUSIC)==0) {
            current=null; calm=0; return;
        }
        if(mc.isPaused() || p.tickCount%10!=0) return;
        Chapter c=Chapter.at(p.getBlockX(),p.getBlockZ());
        boolean dungeon=c!=null && p.getZ()<c.pos(0,-62).getZ() && Math.abs(p.getX()-c.pos(0,0).getX())<40;
        String key=dungeon?"lair":c==null?"northguard":c.id();
        if(!p.isCreative() && !p.isSpectator()) {
            for(var f:mc.level.getEntitiesOfClass(Folk.class,p.getBoundingBox().inflate(24))) {
                if(f.isAlive() && f.allegiance().hostile() && (f.role()>0 || p.distanceToSqr(f)<100 && p.hasLineOfSight(f))) {
                    key=f.role()>0?"boss":"combat";
                    calm=6;
                    if(f.role()>0) break;
                }
            }
            if(calm>0 && --calm>0 && current!=null && !key.equals("boss") && !key.equals("combat")) key=current.key;
        }
        var sounds=mc.getSoundManager();
        if(current==null || !key.equals(current.key) || !sounds.isActive(current)) {
            current=new Track(key);
            sounds.play(current);
        }
        if(sounds.isActive(current)) mc.getMusicManager().stopPlaying();
    }
}
