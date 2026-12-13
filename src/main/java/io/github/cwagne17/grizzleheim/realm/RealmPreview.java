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
    public static boolean studio() { return MODE.equals("showcase") || MODE.equals("review") || MODE.equals("audit"); }
    public static final String SAVE = (MODE.equals("trail")?"input_saga_06_":(MODE.equals("review") || MODE.equals("audit"))?"review_saga_06_":studio()?"showcase_saga_06_":"northguard_saga_06_") + SEED;
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(Grizzleheim.MOD_ID, "highlands"));

    private RealmPreview() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        if (MODE.equals("off")) return;
        var command = Commands.literal("highlands").requires(source -> source.hasPermission(2)
                && !source.getServer().isDedicatedServer()
                && SAVE.equals(source.getServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString()));
        for (String view : VIEWS) {
            command.then(Commands.literal(view).executes(ctx -> visit(ctx.getSource().getPlayerOrException(),view)));
        }
        if (MODE.equals("crossing")) command.then(Commands.literal("step").executes(ctx -> {
            var player=ctx.getSource().getPlayerOrException();
            var r=Regions.at(player.getBlockX(),player.getBlockZ());
            if (player.level().dimension()!=KEY || r==null) return 0;
            // Only move to the local trigger. The ordinary server tick must perform the crossing.
            player.teleportTo(player.serverLevel(),r.gateX()+.5,r.floor()+1,r.gateZ()+.5,180,0);
            return 1;
        }));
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

    public static final String[] VIEWS={"northguard","aerial","great_hall","interior","plaza","market",
            "homes","guards","waterfront","gateway","regions","meadow","river","falls","pines","trails",
            "ridge","islands","trail"};

    private static int visit(ServerPlayer player, String view) {
        var level=player.server.getLevel(KEY);
        if(level==null) return 0;
        // x, feet, z, yaw, pitch
        int[] c=switch(view) {
            case "aerial" -> new int[]{44,192,78,151,42};
            case "great_hall" -> new int[]{-9,113,-2,-160,-22};
            case "interior" -> new int[]{-4,113,-30,-167,0};
            case "plaza" -> new int[]{14,113,5,130,-9};
            case "market" -> new int[]{-19,113,2,119,-5};
            case "homes" -> new int[]{-38,113,32,145,-10};
            case "guards" -> new int[]{21,113,0,-148,-14};
            case "waterfront" -> new int[]{-30,119,90,-144,17};
            case "gateway" -> new int[]{56,113,-17,180,-15};
            case "regions" -> new int[]{4108,168,29,158,37};
            case "meadow" -> new int[]{134,116,45,-93,4};
            case "river" -> new int[]{-91,118,83,-112,12};
            case "falls" -> new int[]{647,126,103,108,22};
            case "pines" -> new int[]{137,159,-39,134,31};
            case "trails" -> new int[]{123,113,-7,-89,-6};
            case "ridge" -> new int[]{14,192,-109,180,9};
            case "islands" -> new int[]{734,146,-47,67,14};
            case "trail" -> new int[]{0,113,26,180,-9};
            default -> new int[]{0,113,72,180,-12};
        };
        level.getChunk(c[0]>>4,c[2]>>4);
        player.setGameMode(GameType.CREATIVE);
        player.teleportTo(level,c[0]+.5,c[1],c[2]+.5,c[3],c[4]);
        player.getAbilities().flying=c[1]!=113;
        player.onUpdateAbilities();
        return 1;
    }
}
