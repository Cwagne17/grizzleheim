package io.github.cwagne17.grizzleheim.entity;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Grizzleheim.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BearGuardTests {
    private BearGuardTests() {}

    @GameTest(template = "combat_arena")
    public static void registrationAndAttributes(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        SpawnEggItem egg = (SpawnEggItem) ModEntities.BEAR_GUARD_SPAWN_EGG.get();
        helper.assertTrue(egg.getType(null) == guard.getType(), "Spawn egg must point to Bear Guard");
        helper.assertTrue(guard.getMaxHealth() == 40 && guard.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6,
                "Combat attributes differ");
        helper.assertTrue(guard.getBbWidth() == 1 && guard.getBbHeight() == 2.35F, "Hitbox dimensions differ");
        guard.discard();
        helper.succeed();
    }

    @GameTest(template = "combat_arena", timeoutTicks = 70)
    public static void overheadTimingAndRecovery(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.7);
        helper.assertTrue(guard.selectAttack(target, 0) == BearAttack.OVERHEAD, "Extended target should get overhead");
        helper.assertTrue(guard.selectAttack(target, 0.12) == null, "Guard should close on a retreating target");
        helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Unable to start extended overhead");
        helper.assertTrue(!guard.beginAttack(BearAttack.BASH, target), "An attack overlapped the windup");
        helper.runAfterDelay(13, () -> helper.assertTrue(target.getHealth() == 20, "Damage occurred before impact"));
        helper.runAfterDelay(15, () -> helper.assertTrue(target.getHealth() == 14, "Expected six damage at impact, health: " + target.getHealth()));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(target.getHealth() == 14, "Recovery applied duplicate damage");
            helper.assertTrue(!guard.beginAttack(BearAttack.OVERHEAD, target), "Cooldown finished early");
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Cooldown did not expire");
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena", timeoutTicks = 85)
    public static void bashKnocksBack(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setNoAi(false);
        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 1.65);
        double startZ = target.getZ();
        helper.assertTrue(guard.selectAttack(target, 0) == BearAttack.BASH, "Bash should take priority at close range");
        helper.assertTrue(guard.beginAttack(BearAttack.BASH, target), "Unable to start bash");
        helper.runAfterDelay(7, () -> helper.assertTrue(target.getHealth() == 20, "Bash occurred before impact"));
        helper.runAfterDelay(11, () -> {
            helper.assertTrue(Math.abs(target.getHealth() - 16.4F) < 0.01F, "Expected scaled bash damage, health: " + target.getHealth());
            helper.assertTrue(target.getZ() > startZ + 0.25, "Bash did not push its target away, position: " + target.position() + ", velocity: " + target.getDeltaMovement());
        });
        helper.runAfterDelay(25, () -> {
            target.setNoAi(true);
            target.setDeltaMovement(Vec3.ZERO);
            target.setPos(guard.getX(), guard.getY(), guard.getZ() + 1.65);
            helper.assertTrue(!guard.beginAttack(BearAttack.BASH, target), "Bash cooldown expired early");
            helper.assertTrue(guard.selectAttack(target, 0) == BearAttack.OVERHEAD, "Overhead should cover bash cooldown");
        });
        helper.runAfterDelay(61, () -> {
            helper.assertTrue(guard.selectAttack(target, 0) == BearAttack.BASH, "Bash cooldown did not expire");
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena", timeoutTicks = 50)
    public static void overheadCanBeDodgedAndSkipsAllies(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        BearGuard ally = spawnGuard(helper);
        ally.setPos(guard.getX() + 1.5, guard.getY(), guard.getZ());
        Husk target = target(helper, guard);
        helper.assertTrue(!guard.beginAttack(BearAttack.OVERHEAD, ally), "Friendly guard was attackable");
        helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Unable to start overhead");
        helper.runAfterDelay(12, () -> target.setPos(guard.getX(), guard.getY(), guard.getZ() - 1.8));
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(target.getHealth() == 20, "Target behind guard was hit after dodging");
            ally.discard();
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena")
    public static void overheadTracksEarlyMovement(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.2);
        helper.assertTrue(guard.selectAttack(target, 0) == BearAttack.OVERHEAD, "Medium range should get overhead");
        helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Unable to start overhead");
        helper.runAfterDelay(6, () -> target.setPos(guard.getX() + 3.2, guard.getY(), guard.getZ()));
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(target.getHealth() == 14, "Early windup should track a circling target");
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena")
    public static void overheadMissesBeyondReach(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.8);
        helper.assertTrue(guard.selectAttack(target, 0) == null, "Out-of-range target should be pursued");
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.5);
        helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Unable to start overhead");
        helper.runAfterDelay(10, () -> target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.8));
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(target.getHealth() == 20, "Overhead hit beyond its reach");
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena", batch = "bear_guard_wall")
    public static void overheadStopsAtWalls(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.4);
        BlockPos wall = guard.blockPosition().offset(0, 0, 2);
        for (int y = 0; y < 3; y++) helper.getLevel().setBlockAndUpdate(wall.above(y), Blocks.STONE.defaultBlockState());
        helper.assertTrue(guard.selectAttack(target, 0) == null, "Wall did not prevent attack selection");
        for (int y = 0; y < 3; y++) helper.getLevel().setBlockAndUpdate(wall.above(y), Blocks.AIR.defaultBlockState());
        helper.assertTrue(guard.beginAttack(BearAttack.OVERHEAD, target), "Unable to start overhead");
        helper.runAfterDelay(12, () -> {
            for (int y = 0; y < 3; y++) helper.getLevel().setBlockAndUpdate(wall.above(y), Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(target.getHealth() == 20, "Overhead hit through a wall");
            for (int y = 0; y < 3; y++) helper.getLevel().setBlockAndUpdate(wall.above(y), Blocks.AIR.defaultBlockState());
            target.discard();
            guard.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "combat_arena", batch = "bear_guard_targeting", timeoutTicks = 120)
    public static void guardianAcquiresAndStrikesHostileAtExtendedRange(GameTestHelper helper) {
        BearGuard guard = spawnGuard(helper);
        Husk target = target(helper, guard);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 3.7);
        guard.setNoAi(false);
        helper.succeedWhen(() -> {
            helper.assertTrue(guard.getTarget() == target, "Guardian has not acquired its nearby hostile");
            helper.assertTrue(target.getHealth() < target.getMaxHealth(), "Combat AI did not start a long-reach attack");
            helper.assertTrue(guard.distanceToSqr(target) > 3.5 * 3.5,
                    "Guard moved inside 3.5 blocks before the hit");
            guard.discard();
            target.discard();
        });
    }

    private static BearGuard spawnGuard(GameTestHelper helper) {
        BearGuard guard = helper.spawn(ModEntities.BEAR_GUARD.get(), new BlockPos(6, 2, 6));
        guard.setNoAi(true);
        guard.setNoGravity(true);
        return guard;
    }

    private static Husk target(GameTestHelper helper, BearGuard guard) {
        Husk target = helper.spawn(EntityType.HUSK, new BlockPos(6, 2, 6));
        target.setNoAi(true);
        target.getAttribute(Attributes.ARMOR).setBaseValue(0);
        target.setNoGravity(true);
        target.setDeltaMovement(Vec3.ZERO);
        target.setPos(guard.getX(), guard.getY(), guard.getZ() + 1.8);
        return target;
    }
}
