package io.github.cwagne17.grizzleheim.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import static io.github.cwagne17.grizzleheim.entity.Kind.Style.*;

public final class Folk extends PathfinderMob implements GeoEntity {
    public final Kind kind;
    public io.github.cwagne17.grizzleheim.realm.Champion encounter;

    @Override public void tick() {
        super.tick();
        if(role()>0 && level() instanceof ServerLevel world && isAlive()) {
            if(encounter==null) encounter=new io.github.cwagne17.grizzleheim.realm.Champion(role());
            encounter.tick(this,world);
        }
    }
    @Override public void onRemovedFromWorld() {
        if(encounter!=null) encounter.clear();
        super.onRemovedFromWorld();
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> ROLE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Folk.class,
                    net.minecraft.network.syncher.EntityDataSerializers.INT);
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE,0);
    }
    public int role() { return entityData.get(ROLE); }
    public void role(int value) { entityData.set(ROLE,Math.max(-2,Math.min(6,value))); refreshDimensions(); }
    public Kind.Faction allegiance() {
        return role()==-2 ? Kind.Faction.TOWN : role()!=0 ? Kind.Faction.RAIDER : kind.faction;
    }
    @Override public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(role()>0?1.18f:1);
    }
    @Override public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if(ROLE.equals(key)) refreshDimensions();
    }

    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private LivingEntity victim;
    private int start,next;
    private static final RawAnimation IDLE=loop("idle"), WALK=loop("walk"), RUN=loop("run");

    public Folk(EntityType<? extends Folk> type,Level level,Kind kind) {
        super(type,level);
        this.kind=kind;
        if(kind.style==BITE) navigation=new WallClimberNavigation(this,level);
        goalSelector.addGoal(0,new FloatGoal(this));
        if(kind.style!=PEACE) {
            targetSelector.addGoal(1,new HurtByTargetGoal(this));
            targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,8,true,false,
                    e->allegiance().hostile()));
            targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(
                    this,LivingEntity.class,10,true,false,e->allegiance().friendly() && (e instanceof Enemy || e instanceof Folk f && f.allegiance().hostile())));
            goalSelector.addGoal(1,new Fight());
        } else goalSelector.addGoal(1,new PanicGoal(this,1.3));
        goalSelector.addGoal(3,new MoveTowardsRestrictionGoal(this,1));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75) {
            @Override public boolean canUse() {
                if(hasRestriction() && getRestrictRadius()<=2) return false;
                return super.canUse();
            }
        });
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,7));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return createMobAttributes().add(Attributes.MAX_HEALTH,k.health).add(Attributes.ATTACK_DAMAGE,k.damage)
                .add(Attributes.MOVEMENT_SPEED,k.speed).add(Attributes.FOLLOW_RANGE,24)
                .add(Attributes.KNOCKBACK_RESISTANCE,k.health>=44?.48:.1);
    }

    private SoundEvent voice(int state) {
        String family=kind.id().split("_")[0];
        String sound=switch(family) {
            case "wolf" -> "wolf";
            case "raven" -> "parrot";
            case "grendel" -> "ravager";
            case "cave","forest" -> kind.style==BITE?"spider":"iron_golem";
            case "ancient" -> "iron_golem";
            case "boar" -> "hoglin";
            default -> "polar_bear";
        };
        if(state==0 && sound.equals("iron_golem")) return SoundEvents.WOOD_FALL;
        String clip=state==0?"ambient":state==1?"hurt":"death";
        return net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(
                new net.minecraft.resources.ResourceLocation("minecraft","entity."+sound+"."+clip));
    }
    @Override protected SoundEvent getAmbientSound() { return getRandom().nextInt(4)==0?voice(0):null; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) { return voice(1); }
    @Override protected SoundEvent getDeathSound() { return voice(2); }
    @Override public boolean canAttack(LivingEntity target) {
        if(role()>0 && target instanceof ServerPlayer p && (encounter==null || !encounter.eligible(p))) return false;
        return kind!=null && kind.style!=PEACE && !isAlliedTo(target) && super.canAttack(target);
    }

    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SagaRole",role());
        if(hasRestriction()) {
            tag.putLong("HomePost",getRestrictCenter().asLong());
            tag.putInt("PostRadius",(int)getRestrictRadius());
        }
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        role(tag.getInt("SagaRole"));
        if(tag.contains("HomePost")) restrictTo(net.minecraft.core.BlockPos.of(tag.getLong("HomePost")),tag.getInt("PostRadius"));
    }

    @Override public boolean isAlliedTo(Entity e) {
        return super.isAlliedTo(e) || kind!=null && (e instanceof Folk f && allegiance().allied(f.allegiance())
                || allegiance().friendly() && (e instanceof BearGuard || e instanceof Player));
    }
    @Override public boolean onClimbable() {
        return kind!=null && kind.style==BITE && horizontalCollision || super.onClimbable();
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(!allegiance().friendly()) return super.mobInteract(player,hand);
        if(player instanceof ServerPlayer p && hand==InteractionHand.MAIN_HAND) {
            playSound(SoundEvents.VILLAGER_AMBIENT,.45f,.72f);
            Council.open(p,this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private static RawAnimation loop(String action) { return RawAnimation.begin().thenLoop("animation.folk."+action); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var controller=new AnimationController<Folk>(this,"life",0,
                state->state.setAndContinue(state.isMoving() ? isAggressive()?RUN:WALK : IDLE));
        controller.triggerableAnim("attack",RawAnimation.begin().thenPlay("animation.folk.attack"));
        controllers.add(controller);
    }

    private boolean within(LivingEntity e) {
        return e.isAlive() && canAttack(e) && hasLineOfSight(e) && distanceTo(e)<=(kind==Kind.WOLF_WARRIOR?3.4:kind.style.reach);
    }
    private final class Fight extends Goal {
        Fight() { setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK)); }
        @Override public boolean canUse() { return victim!=null || getTarget()!=null && canAttack(getTarget()); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { victim=null; setAggressive(false); navigation.stop(); }
        @Override public void tick() {
            LivingEntity target=victim!=null?victim:getTarget();
            if(target==null) return;
            setAggressive(true);
            if(victim==null || tickCount-start<kind.style.impact-3) {
                getLookControl().setLookAt(target,45,45);
                lookAt(target,45,45);
            }
            if(victim!=null) {
                int elapsed=tickCount-start;
                if(elapsed==kind.style.impact && within(target)) impact(target);
                if(elapsed>=kind.style.impact+9) victim=null;
            } else if(!within(target)) {
                if(tickCount%5==0) navigation.moveTo(target,kind.style==RUSH?1.32:1.1);
            } else {
                navigation.stop();
                if(tickCount<next) return;
                victim=target;
                start=tickCount;
                next=start+kind.style.cooldown;
                triggerAnim("life","attack");
                playSound(kind.style==SPELL?SoundEvents.EVOKER_PREPARE_ATTACK:SoundEvents.PLAYER_ATTACK_SWEEP,.7f,.7f);
            }
        }
    }
    private void impact(LivingEntity target) {
        Vec3 aim=target.getBoundingBox().getCenter().subtract(getEyePosition());
        if(kind.style==SPELL || kind.style==BOW) {
            if(kind.style==SPELL) {
                var orb=new Wisp(ModEntities.WISP.get(),level());
                orb.setOwner(this);
                orb.setPos(getEyePosition());
                orb.shoot(aim.x,aim.y,aim.z,.85f,0);
                level().addFreshEntity(orb);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME,1,1);
            } else {
                var arrow=new Arrow(level(),this);
                arrow.setBaseDamage(kind.damage/1.6);
                arrow.shoot(aim.x,aim.y+aim.horizontalDistance()*.12,aim.z,1.6f,1);
                level().addFreshEntity(arrow);
                playSound(SoundEvents.ARROW_SHOOT,1,.9f);
            }
            return;
        }
        if(aim.horizontalDistance()>1 && getLookAngle().multiply(1,0,1).normalize()
                .dot(aim.multiply(1,0,1).normalize())<.35) return;
        if(!doHurtTarget(target)) return;
        if(kind.style==BITE) target.addEffect(new MobEffectInstance(MobEffects.POISON,60));
        if(kind.style==SLAM) target.knockback(.9,-aim.x,-aim.z);
        if(kind.style==ROOT) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,kind==Kind.ANCIENT_TREANT?100:50,3));
            ((ServerLevel)level()).sendParticles(ParticleTypes.COMPOSTER,target.getX(),target.getY()+.3,
                    target.getZ(),35,.6,.35,.6,.02);
        }
        playSound(SoundEvents.PLAYER_ATTACK_STRONG,1,.7f);
    }
}
