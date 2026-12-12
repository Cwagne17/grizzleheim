package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.Heightmap;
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
}
