package io.github.cwagne17.grizzleheim.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.gametest.*;

@GameTestHolder("grizzleheim")
@PrefixGameTestTemplate(false)
public final class FolkTests {
    @GameTest(template="combat_arena")
    public static void families(GameTestHelper h) {
        for(Kind k:Kind.values()) {
            Folk f=h.spawn(ModEntities.FOLK.get(k).get(),new BlockPos(6,2,6));
            f.setPersistenceRequired();
            f.restrictTo(f.blockPosition(),5);
            f.addTag("northguard");
            CompoundTag tag=new CompoundTag();
            f.save(tag);
            Folk copy=(Folk)EntityType.loadEntityRecursive(tag,h.getLevel(),e->e);
            h.assertTrue(copy.kind==k && copy.isPersistenceRequired() && copy.getRestrictCenter().equals(f.blockPosition()) && copy.getTags().contains("northguard")
                    && copy.getMaxHealth()==k.health && copy.getAttributeValue(Attributes.ATTACK_DAMAGE)==k.damage,k.id());
            f.discard();
        }
        h.succeed();
    }

    @GameTest(template="combat_arena")
    public static void allies(GameTestHelper h) {
        var guard=h.spawn(ModEntities.FOLK.get(Kind.BEAR_CHIEFTAIN).get(),new BlockPos(4,2,4));
        var friend=h.spawn(ModEntities.FOLK.get(Kind.WOLF_CIVILIAN).get(),new BlockPos(5,2,5));
        var rival=h.spawn(ModEntities.FOLK.get(Kind.BOAR_BARBARIAN).get(),new BlockPos(6,2,5));
        h.assertTrue(guard.isAlliedTo(friend) && !guard.canAttack(friend) && guard.canAttack(rival),"Faction filter");
        h.succeedWhen(()->{
            h.assertTrue(guard.getTarget()==rival,"Wrong rival");
            guard.discard();friend.discard();rival.discard();
        });
    }

    private static void attack(GameTestHelper h,Kind kind,int distance) {
        var f=h.spawn(ModEntities.FOLK.get(kind).get(),new BlockPos(6,2,3));
        var victim=h.spawn(EntityType.COW,new BlockPos(6,2,3+distance));
        victim.setNoAi(true);
        victim.setNoGravity(true);
        f.setNoGravity(true);
        f.setTarget(victim);
        float hp=victim.getHealth();
        h.runAfterDelay(kind.style.impact-1,()->h.assertTrue(victim.getHealth()==hp,"Early impact"));
        h.runAfterDelay(kind.style.impact+9,()->{
            h.assertTrue(victim.getHealth()<hp,"Missed "+kind);
            if(kind.style==Kind.Style.ROOT) h.assertTrue(victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"No roots");
            if(kind.style==Kind.Style.BITE) h.assertTrue(victim.hasEffect(MobEffects.POISON),"No venom");
            f.discard();victim.discard();h.succeed();
        });
    }
    @GameTest(template="combat_arena") public static void rush(GameTestHelper h) { attack(h,Kind.BOAR_BERSERKER,2); }
    @GameTest(template="combat_arena") public static void roots(GameTestHelper h) { attack(h,Kind.FOREST_TREANT,2); }
    @GameTest(template="combat_arena") public static void venom(GameTestHelper h) { attack(h,Kind.CAVE_SPIDER,1); }
    @GameTest(template="combat_arena") public static void cast(GameTestHelper h) { attack(h,Kind.RAVEN_SORCERER,5); }
    @GameTest(template="combat_arena") public static void archery(GameTestHelper h) { attack(h,Kind.WOLF_HUNTER,5); }
    @GameTest(template="combat_arena") public static void slam(GameTestHelper h) { attack(h,Kind.GRENDEL_BRUTE,2); }
}
