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
    public static final long SEED = Long.parseLong(System.getProperty("grizzleheim.previewSeed","42"));
    public static final String SAVE = "highlands_sites_02_" + SEED;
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
        for (String action : new String[]{"find","visit","air","inside"}) {
            var branch = Commands.literal(action);
            for (var kind : Landmarks.Kind.values()) {
                branch.then(Commands.literal(kind.name().toLowerCase(java.util.Locale.ROOT))
                        .executes(ctx -> landmark(ctx.getSource().getPlayerOrException(),action,kind)));
            }
            command.then(branch);
        }
        event.getDispatcher().register(command);
    }

    private static int landmark(ServerPlayer player, String action, Landmarks.Kind kind) {
        var level=player.server.getLevel(KEY);
        if (level==null || !(level.getChunkSource().getGenerator() instanceof HighlandGenerator gen)) return 0;
        var s=gen.landmarks.nearest(level.getSeed(),kind,player.getBlockX(),player.getBlockZ());
        if (s==null || action.equals("find")) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(s==null ? "No site within four regions"
                    : kind+"  "+s.x()+" "+s.y()+" "+s.z()));
            return s==null ? 0 : 1;
        }
        int x=s.x(), z=s.z()+s.d()+4, y=s.y()+1;
        float yaw=180, pitch=kind==Landmarks.Kind.BRIDGE ? 12 : -19;
        boolean air=action.equals("air");
        if (air) {
            x+=s.w()+3;
            z+=2;
            y+=switch(kind) { case TOWER -> 26; case HALL -> 29; default -> 18; };
            yaw=(float)(180-Math.toDegrees(Math.atan2(x-s.x(),z-s.z())));
            pitch=kind==Landmarks.Kind.BRIDGE ? 48 : 46;
            level.getChunk(x>>4,z>>4);
            y=Math.max(y,level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z)+2);
        } else if (action.equals("inside")) {
            z=s.z()+s.d()-1;
            pitch=4;
            if (kind==Landmarks.Kind.TOWER) { y+=12; x++; }
        } else {
            if (kind!=Landmarks.Kind.BRIDGE) z+=5;
            level.getChunk(x>>4,z>>4);
            y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            if (kind==Landmarks.Kind.TOWER || kind==Landmarks.Kind.HALL) pitch=-29;
            if (kind==Landmarks.Kind.RUIN) pitch=-8;
        }
        player.setGameMode(GameType.CREATIVE);
        player.teleportTo(level,x+.5,y,z+.5,yaw,pitch);
        player.getAbilities().flying=air;
        player.onUpdateAbilities();
        return 1;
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
