package io.github.cwagne17.grizzleheim.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class Wisp extends ThrowableItemProjectile {
    public Wisp(EntityType<? extends Wisp> type,Level level) { super(type,level); }
    @Override protected Item getDefaultItem() { return Items.AMETHYST_SHARD; }
    @Override protected float getGravity() { return 0; }
    @Override public void tick() {
        super.tick();
        if(level().isClientSide) level().addParticle(ParticleTypes.END_ROD,getX(),getY(),getZ(),0,0,0);
        else if(tickCount>80) discard();
    }
    @Override protected void onHit(HitResult hit) {
        if(level() instanceof ServerLevel world) {
            if(hit instanceof EntityHitResult h && getOwner() instanceof Folk caster
                    && !caster.isAlliedTo(h.getEntity()))
                h.getEntity().hurt(damageSources().indirectMagic(this,caster),(float)caster.kind.damage);
            world.sendParticles(ParticleTypes.WITCH,getX(),getY(),getZ(),24,.35,.35,.35,.04);
            discard();
        }
    }
}
