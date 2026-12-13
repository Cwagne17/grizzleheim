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

    private static final String[] VIEWS = RealmPreview.VIEWS;
    private static final boolean STRUCTURES = RealmPreview.MODE.equals("structures");
    private static final boolean CROSSING = RealmPreview.MODE.equals("crossing");
    private static final String[] TOUR = CROSSING ? new String[]{
            "northguard","waterfront","aerial","gateway","step","step","regions","northguard"} : STRUCTURES ? new String[]{
            "visit cabin","air cabin","inside cabin","visit tower","air tower","inside tower",
            "visit bridge","air bridge","visit ruin","air ruin","visit hall","air hall","inside hall"} : VIEWS;
    private static int ticks;
    private static boolean touring;
    private static boolean pauseOnBlur;
    private static boolean hudHidden;
    private static net.minecraft.client.CloudStatus clouds;

    private static void preview(Minecraft client) {
        if(RealmPreview.MODE.equals("trail")) { TrailRun.tick(client); return; }
        if(RealmPreview.studio()) { ReviewTour.advance(client); return; }
        if (!touring || client.player == null || client.screen != null) return;
        if (++ticks == 20) client.player.connection.sendCommand("highlands " + (STRUCTURES ? TOUR[0] : "northguard"));
        if (!STRUCTURES && !CROSSING && !RealmPreview.MODE.equals("capture")) {
            if (ticks >= 20) touring = false;
            return;
        }
        if (ticks == 1) {
            hudHidden=client.options.hideGui;
            clouds=client.options.cloudStatus().get();
            client.options.hideGui=true;
            client.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
            pauseOnBlur = client.options.pauseOnLostFocus;
            client.options.pauseOnLostFocus = false;
        }
        int duration=CROSSING ? 160 : STRUCTURES ? 114 : 116;
        int index = (ticks-1)/duration;
        if (ticks % duration == duration-8) {
            String name=TOUR[index].replace(' ','-');
            if (name.equals("step")) {
                name=index==4?"outbound":"return";
                com.mojang.logging.LogUtils.getLogger().info("Gateway {} arrival {}",name,client.player.blockPosition());
            }
            Screenshot.grab(client.gameDirectory, "highlands-" + name + ".png",
                    client.getMainRenderTarget(), message -> {});
        }
        if (ticks % duration == 0) {
            touring = index+1 < TOUR.length;
            if (!touring) {
                client.options.pauseOnLostFocus = pauseOnBlur;
                client.options.hideGui=hudHidden;
                client.options.cloudStatus().set(clouds);
            }
            client.player.connection.sendCommand("highlands " + (touring ? TOUR[index+1] : (STRUCTURES ? "visit cabin" : "northguard")));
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
