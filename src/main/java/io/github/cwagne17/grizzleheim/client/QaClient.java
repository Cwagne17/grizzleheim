package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import io.github.cwagne17.grizzleheim.qa.QaWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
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

    private static final String[] VIEWS = {"trail", "ridge", "falls", "islands"};
    private static final boolean STRUCTURES = RealmPreview.MODE.equals("structures");
    private static final String[] TOUR = STRUCTURES ? new String[]{
            "visit cabin","air cabin","inside cabin","visit tower","air tower","inside tower",
            "visit bridge","air bridge","visit ruin","air ruin","visit hall","air hall","inside hall"} : VIEWS;
    private static int ticks;
    private static boolean touring;
    private static boolean pauseOnBlur;

    private static void preview(Minecraft client) {
        if (!touring || client.player == null || client.screen != null) return;
        if (++ticks == 20) client.player.connection.sendCommand("highlands " + (STRUCTURES ? TOUR[0] : "trail"));
        if (!STRUCTURES && !RealmPreview.MODE.equals("capture")) {
            if (ticks >= 20) touring = false;
            return;
        }
        if (ticks == 1) {
            pauseOnBlur = client.options.pauseOnLostFocus;
            client.options.pauseOnLostFocus = false;
        }
        int duration=STRUCTURES ? 114 : 240;
        int index = (ticks-1)/duration;
        if (ticks % duration == duration-8) {
            Screenshot.grab(client.gameDirectory, "highlands-" + TOUR[index].replace(' ','-') + ".png",
                    client.getMainRenderTarget(), message -> {});
        }
        if (ticks % duration == 0) {
            touring = index+1 < TOUR.length;
            if (!touring) client.options.pauseOnLostFocus = pauseOnBlur;
            client.player.connection.sendCommand("highlands " + (touring ? TOUR[index+1] : (STRUCTURES ? "visit cabin" : "trail")));
        }
    }

    private QaClient() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        boolean realm = !RealmPreview.MODE.equals("off");
        if (opened) {
            preview(client);
            return;
        }
        if (!realm && !Boolean.getBoolean(QaWorld.ENABLE_PROPERTY)) return;
        String save = realm ? RealmPreview.SAVE : QaWorld.SAVE_ID;
        touring = realm;
        if (!(client.screen instanceof TitleScreen)) return;
        opened = true;
        if (client.getLevelSource().levelExists(save)) {
            client.createWorldOpenFlows().loadLevel(client.screen, save);
        } else {
            var settings = new LevelSettings(realm ? "Grizzleheim Highlands" : QaWorld.TITLE, GameType.CREATIVE, false, Difficulty.NORMAL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel(save, settings,
                    new WorldOptions(realm ? RealmPreview.SEED : 42, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(WorldPresets.FLAT).createWorldDimensions());
        }
    }
}
