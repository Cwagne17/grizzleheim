package io.github.cwagne17.grizzleheim.gametest;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Grizzleheim.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ServerSmokeTests {
    private ServerSmokeTests() {}

    @GameTest(template = "smoke")
    public static void statusCommandReportsReady(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        int result = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), "grizzleheim status");

        helper.assertTrue(result == 1, "Grizzleheim's status command must succeed with GeckoLib loaded");
        helper.succeed();
    }
}
