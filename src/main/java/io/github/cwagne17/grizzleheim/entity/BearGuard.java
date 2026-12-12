package io.github.cwagne17.grizzleheim.entity;

import java.util.EnumMap;
import java.util.EnumSet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BearGuard extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.bear_guard.idle");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("animation.bear_guard.death");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.bear_guard.walk");

    private static final String CONTROLLER = "bear_guard";
    private static final double PURSUIT_SPEED = 1.1;
    private static final int PATH_REFRESH_TICKS = 5;
    private final EnumMap<BearAttack, Long> attackCooldowns = new EnumMap<>(BearAttack.class);
    private BearAttack attack;
    private LivingEntity attackTarget;
    private long attackStart;
    private long nextAttack;
    private boolean impactResolved;
    private float attackYaw;

    public BearGuard(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new GuardCombatGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this, BearGuard.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, candidate -> candidate instanceof Enemy));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return other instanceof BearGuard || super.isAlliedTo(other);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || attack == null || !isAlive()) return;
        getNavigation().stop();
        long elapsed = level().getGameTime() - attackStart;
        if (elapsed <= attack.commit && validVictim(attackTarget, attack)) aimAt(attackTarget);
        setYRot(attackYaw);
        setYBodyRot(attackYaw);
        setYHeadRot(attackYaw);
        if (!impactResolved && elapsed >= attack.impact) {
            impactResolved = true;
            applyImpact();
        }
        if (elapsed >= attack.duration) {
            attack = null;
            attackTarget = null;
        }
    }

    BearAttack selectAttack(LivingEntity target, double retreatPerTick) {
        for (BearAttack candidate : BearAttack.values()) {
            if (ready(candidate) && validVictim(target, candidate)
                    && candidate.catchesRetreat(distanceToSqr(target), retreatPerTick)) return candidate;
        }
        return null;
    }

    boolean beginAttack(BearAttack selected, LivingEntity target) {
        long now = level().getGameTime();
        if (level().isClientSide || !isAlive() || !ready(selected) || !validVictim(target, selected)) return false;
        aimAt(target);
        setYRot(attackYaw);
        setYBodyRot(attackYaw);
        setYHeadRot(attackYaw);
        attack = selected;
        attackTarget = target;
        attackStart = now;
        nextAttack = now + selected.duration + BearAttack.RECOVERY_TICKS;
        attackCooldowns.put(selected, now + selected.cooldown);
        impactResolved = false;
        getNavigation().stop();
        setSpeed(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        triggerAnim(CONTROLLER, selected.clip);
        return true;
    }

    private boolean ready(BearAttack candidate) {
        long now = level().getGameTime();
        return attack == null && now >= nextAttack && now >= attackCooldowns.getOrDefault(candidate, 0L);
    }

    private boolean validVictim(LivingEntity target, BearAttack candidate) {
        return target != null && target.level() == level() && canAttack(target)
                && !isAlliedTo(target) && distanceToSqr(target) <= candidate.reachSquared
                && hasLineOfSight(target);
    }

    private void aimAt(LivingEntity target) {
        Vec3 direction = target.position().subtract(position());
        if (direction.horizontalDistanceSqr() > 1.0E-7) {
            attackYaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        }
    }

    private void applyImpact() {
        if (!validVictim(attackTarget, attack)) return;
        Vec3 offset = attackTarget.position().subtract(position());
        Vec3 forward = Vec3.directionFromRotation(0, attackYaw);
        if (offset.horizontalDistanceSqr() > 1.0E-7
                && forward.dot(new Vec3(offset.x, 0, offset.z).normalize()) < attack.minimumFacingDot) return;
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * attack.damage;
        if (attackTarget.hurt(damageSources().mobAttack(this), damage) && attack.knockback > 0) {
            attackTarget.knockback(attack.knockback, -offset.x, -offset.z);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean landed = super.hurt(source, amount);
        if (landed && !level().isClientSide && isAlive() && attack == null) preview("hurt");
        return landed;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead) {
            attack = null;
            attackTarget = null;
            preview("death");
        }
        super.die(source);
    }

    public void preview(String clip) {
        if (!level().isClientSide) triggerAnim(CONTROLLER, clip);
    }

    private RawAnimation clip(String name) {
        return RawAnimation.begin().thenPlay("animation.bear_guard." + name);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<BearGuard> controller = new AnimationController<>(this, CONTROLLER, 0,
                state -> state.setAndContinue(isDeadOrDying() ? DEATH : state.isMoving() ? WALK : IDLE));
        controller.triggerableAnim("walk", WALK)
                .triggerableAnim("hurt", clip("hurt"))
                .triggerableAnim("death", clip("death"));
        for (BearAttack value : BearAttack.values()) controller.triggerableAnim(value.clip, clip(value.clip));
        controllers.add(controller);
    }

    public void previewLocomotion(String clip) {
        if (level().isClientSide) return;
        stopTriggeredAnimation(CONTROLLER, null);
        if ("walk".equals(clip)) preview("walk");
    }

    private final class GuardCombatGoal extends Goal {
        private LivingEntity sampledTarget;
        private Vec3 previousPosition;

        GuardCombatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return attack != null || getTarget() != null && canAttack(getTarget());
        }

        @Override
        public void stop() {
            getNavigation().stop();
            sampledTarget = null;
            previousPosition = null;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            Vec3 targetPosition = target.position();
            double retreatPerTick = target == sampledTarget
                    ? targetPosition.subtract(previousPosition).dot(targetPosition.subtract(position()).normalize())
                    : 0;
            sampledTarget = target;
            previousPosition = targetPosition;
            if (attack != null) return;
            getLookControl().setLookAt(target);
            BearAttack selected = selectAttack(target, retreatPerTick);
            if (selected != null) {
                beginAttack(selected, target);
            } else if (tickCount % PATH_REFRESH_TICKS == 0) {
                getNavigation().moveTo(target, PURSUIT_SPEED);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
