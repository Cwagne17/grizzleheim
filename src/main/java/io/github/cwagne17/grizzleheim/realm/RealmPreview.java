package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Grizzleheim.MOD_ID)
public final class RealmPreview {
    public static final String MODE = System.getProperty("grizzleheim.realm", "off");
    public static final String SAVE = "highlands_preview_04";
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(Grizzleheim.MOD_ID, "highlands"));

    private RealmPreview() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        if (MODE.equals("off")) return;
        var command = Commands.literal("highlands").requires(source -> source.hasPermission(2)
                && !source.getServer().isDedicatedServer()
                && SAVE.equals(source.getServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString()));
        for (String view : new String[]{"trail", "ridge", "falls", "islands"}) {
            command.then(Commands.literal(view).executes(ctx -> visit(ctx.getSource().getPlayerOrException(),view)));
        }
        event.getDispatcher().register(command);
    }

    private static int visit(ServerPlayer player, String view) {
        var level = player.server.getLevel(KEY);
        if (level == null) return 0;
        level.getChunk(0, 0);
        int x=0, z=0, y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0);
        float yaw=-85, pitch=0;
        switch (view) {
            case "ridge" -> { x=12; z=85; y=179; yaw=175; pitch=20; }
            case "falls" -> { x=281; z=51; y=124; yaw=108; pitch=20; }
            case "islands" -> { x=277; z=-125; y=179; yaw=46; pitch=25; }
        }
        player.setGameMode(GameType.CREATIVE);
        player.teleportTo(level,x+.5,y,z+.5,yaw,pitch);
        player.getAbilities().flying = !view.equals("trail");
        player.onUpdateAbilities();
        return 1;
    }
}
