package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Grizzleheim.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HighlandsTests {
    @GameTest(template = "combat_arena")
    public static void highlandArrival(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        helper.assertTrue(level != null && level.getChunkSource().getGenerator() instanceof HighlandGenerator,
                "Missing custom dimension or generator");
        level.getChunk(0, 0);
        var feet = new BlockPos(0, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0),0);
        helper.assertTrue(level.getBlockState(feet.below()).blocksMotion() && level.isEmptyBlock(feet)
                && level.isEmptyBlock(feet.above()), "Arrival path obstructed");
        helper.assertTrue(level.isEmptyBlock(feet.atY(-60)), "Island should float above the void");
        helper.succeed();
    }

    @GameTest(template = "combat_arena", timeoutTicks = 400)
    public static void nordicSites(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        var gen = (HighlandGenerator)level.getChunkSource().getGenerator();
        var land = new Highlands(719);
        var one = new Landmarks(land);
        var two = new Landmarks(land);
        for (long seed : new long[]{42, 87, -505}) {
            var sites = one.near(seed,0,0);
            helper.assertTrue(!sites.isEmpty(), "No initial landmarks for " + seed);
            helper.assertTrue(sites.equals(two.near(seed,0,0)), "Unstable plan");
            for (var site : sites) {
                for (var other : sites) if (site != other)
                    helper.assertTrue(site.distance(other.x(),other.z())>=52*52, "Site overlap");
                for (int x=-site.w();x<=site.w();x++) for (int z=-site.d();z<=site.d();z++) {
                    var col=land.sample(site.x()+x,site.z()+z);
                    if (site.kind()==Landmarks.Kind.BRIDGE && Math.abs(z)<site.d()) continue;
                    helper.assertTrue(col.water()==Highlands.VOID && Math.abs(col.top()-site.y())<=7,
                            "Unsafe support at "+site);
                }
            }
        }
        helper.assertTrue(!one.near(42,0,0).equals(one.near(87,0,0)), "Seed ignored");
        for (var kind : Landmarks.Kind.values()) {
            var s = gen.landmarks.nearest(level.getSeed(),kind,0,0);
            helper.assertTrue(s!=null,"Missing site "+kind);
            var anchor = new BlockPos(s.x(),s.y(),s.z());
            var expected = switch (kind) {
                case CABIN, HALL -> Blocks.SPRUCE_DOOR;
                case TOWER -> Blocks.LADDER;
                case BRIDGE -> Blocks.SPRUCE_PLANKS;
                case RUIN -> Blocks.LODESTONE;
            };
            var mark = switch (kind) {
                case CABIN, HALL -> anchor.south(s.d()).above();
                case TOWER -> anchor.above();
                case RUIN -> anchor.north().above();
                case BRIDGE -> anchor;
            };
            helper.assertTrue(level.getBlockState(mark).is(expected),"Missing "+expected+" at "+mark);
            if (kind==Landmarks.Kind.CABIN || kind==Landmarks.Kind.HALL) {
                helper.assertTrue(level.getBlockState(mark.above()).is(Blocks.SPRUCE_DOOR)
                        && level.getBlockState(mark.below()).blocksMotion(), "Incomplete doorway at "+mark);
                helper.assertTrue(level.getBlockState(anchor.north(s.d()-2).above(2)).is(Blocks.CAMPFIRE),
                        "Missing hearth across lodge footprint");
            }
            if (kind==Landmarks.Kind.TOWER) {
                for (int y=1;y<=12;y++) helper.assertTrue(level.getBlockState(anchor.above(y)).is(Blocks.LADDER),
                        "Interrupted tower ladder at "+y);
            }
            if (kind==Landmarks.Kind.BRIDGE) for (int i=-s.d()-4;i<=s.d()+4;i++) {
                var deck=anchor.south(i);
                helper.assertTrue(level.getBlockState(deck).blocksMotion() && level.isEmptyBlock(deck.above())
                        && level.isEmptyBlock(deck.above(2)), "Obstructed deck at "+deck);
            }
        }
        helper.succeed();
    }
}
