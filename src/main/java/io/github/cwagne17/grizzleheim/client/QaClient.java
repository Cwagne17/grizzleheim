package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import io.github.cwagne17.grizzleheim.qa.QaWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Grizzleheim.MOD_ID, value = Dist.CLIENT)
public final class QaClient {
    private static boolean opened;

    private QaClient() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || opened || !Boolean.getBoolean(QaWorld.ENABLE_PROPERTY)) return;
        Minecraft client = Minecraft.getInstance();
        if (!(client.screen instanceof TitleScreen)) return;
        opened = true;
        if (client.getLevelSource().levelExists(QaWorld.SAVE_ID)) {
            client.createWorldOpenFlows().loadLevel(client.screen, QaWorld.SAVE_ID);
        } else {
            var settings = new LevelSettings(QaWorld.TITLE, GameType.CREATIVE, false, Difficulty.NORMAL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel(QaWorld.SAVE_ID, settings,
                    new WorldOptions(42, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(WorldPresets.FLAT).createWorldDimensions());
        }
    }
}
