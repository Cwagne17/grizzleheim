package io.github.cwagne17.grizzleheim.qa;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.cwagne17.grizzleheim.entity.BearGuard;
import io.github.cwagne17.grizzleheim.entity.ModEntities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public final class QaWorld {
    public static final String SAVE_ID = "grizzleheim_qa";
    public static final String TITLE = "Grizzleheim QA";
    public static final String ENABLE_PROPERTY = "grizzleheim.qa";
    private static final int FLOOR = -61;
    private static final Station SHOWCASE = new Station("showcase", 0);
    private static final Station ANIMATION = new Station("animation", 28);
    private static final Station ARENA = new Station("arena", 56);
    private static final Station MOVEMENT = new Station("movement", 84);
    private static final BlockPos SETUP_MARKER = new BlockPos(0, FLOOR - 1, 0);
    private static final String[] CLIPS = {"idle", "walk", "attack_overhead", "attack_bash", "hurt", "death"};

    private QaWorld() {}

    private static boolean enabled(ServerLevel level) {
        return Boolean.getBoolean(ENABLE_PROPERTY) && !level.getServer().isDedicatedServer()
                && level.dimension() == Level.OVERWORLD
                && SAVE_ID.equals(level.getServer().getWorldPath(LevelResource.ROOT)
                        .normalize().getFileName().toString());
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled(player.serverLevel())) return;
        if (setup(player.serverLevel())) visit(player, SHOWCASE);
        player.sendSystemMessage(Component.literal("Grizzleheim QA  |  /grizzleheim qa help"));
    }

    public static void register(RegisterCommandsEvent event) {
        var qa = Commands.literal("qa").requires(source -> source.hasPermission(2) && enabled(source.getLevel()))
                .then(Commands.literal("help").executes(ctx -> feedback(ctx.getSource(),
                        "Use /grizzleheim qa go <station>, animate <clip>, combat, reset, or hostile.")))
                .then(Commands.literal("setup").executes(ctx -> {
                    setup(ctx.getSource().getLevel());
                    visit(ctx.getSource().getPlayerOrException(), SHOWCASE);
                    return 1;
                }))
                .then(Commands.literal("combat").executes(ctx -> combat(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    spawnGuard(player.serverLevel(), ARENA, false);
                    visit(player, ARENA);
                    return feedback(ctx.getSource(), "Arena reset. Use /grizzleheim qa combat to fight.");
                }))
                .then(Commands.literal("hostile").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    visit(player, MOVEMENT);
                    spawnGuard(player.serverLevel(), MOVEMENT, false);
                    clearStation(player.serverLevel(), MOVEMENT, "qa_movement_hostile");
                    var husk = EntityType.HUSK.create(player.serverLevel());
                    if (husk == null) throw new IllegalStateException("Could not create test husk");
                    husk.moveTo(MOVEMENT.x + 4.5, FLOOR + 1, 4.5, 0, 0);
                    husk.addTag("qa_movement_hostile");
                    husk.setPersistenceRequired();
                    player.serverLevel().addFreshEntity(husk);
                    return 1;
                }));

        var go = Commands.literal("go");
        for (Station station : new Station[]{SHOWCASE, ANIMATION, ARENA, MOVEMENT}) {
            go.then(Commands.literal(station.name).executes(ctx -> {
                visit(ctx.getSource().getPlayerOrException(), station);
                return 1;
            }));
        }
        var animate = Commands.literal("animate");
        for (String clip : CLIPS) {
            animate.then(Commands.literal(clip).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                visit(player, ANIMATION);
                BearGuard guard = player.serverLevel().getEntitiesOfClass(BearGuard.class, ANIMATION.bounds(),
                        entity -> entity.getTags().contains(ANIMATION.tag())).stream().findFirst()
                        .orElseGet(() -> spawnGuard(player.serverLevel(), ANIMATION, true));
                if ("idle".equals(clip) || "walk".equals(clip)) guard.previewLocomotion(clip);
                else guard.preview(clip);
                return feedback(ctx.getSource(), "Animation: " + clip);
            }));
        }
        LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn");
        spawn.then(Commands.literal("bear_guard").executes(ctx -> {
            spawnGuard(ctx.getSource().getLevel(), SHOWCASE, true);
            visit(ctx.getSource().getPlayerOrException(), SHOWCASE);
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("grizzleheim").then(qa.then(go).then(animate).then(spawn)));
    }

    private static boolean setup(ServerLevel level) {
        if (level.getBlockState(SETUP_MARKER).is(Blocks.GOLD_BLOCK)) return false;
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOINSOMNIA).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.setDayTime(6000);
        for (Station station : new Station[]{SHOWCASE, ANIMATION, ARENA, MOVEMENT}) {
            buildPad(level, station);
            spawnGuard(level, station, station == SHOWCASE || station == ANIMATION);
        }
        // A two-block post marks player scale beside the showcase.
        for (int y = 1; y <= 2; y++) place(level, 4, FLOOR + y, -1, Blocks.OAK_PLANKS);
        for (int step = 0; step < 4; step++) {
            for (int x = MOVEMENT.x - 5; x <= MOVEMENT.x - 2; x++) {
                for (int y = 1; y <= step; y++) place(level, x, FLOOR + y, step, Blocks.STONE_BRICKS);
                level.setBlock(new BlockPos(x, FLOOR + step + 1, step),
                        Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.FACING, net.minecraft.core.Direction.SOUTH), Block.UPDATE_ALL);
            }
        }
        for (int x = MOVEMENT.x + 2; x <= MOVEMENT.x + 5; x++) place(level, x, FLOOR + 1, -2, Blocks.COBBLESTONE);
        level.setDefaultSpawnPos(new BlockPos(0, FLOOR + 1, 7), 180);
        place(level, 0, FLOOR - 1, 0, Blocks.GOLD_BLOCK);
        return true;
    }

    private static void buildPad(ServerLevel level, Station station) {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                boolean border = Math.abs(x) == 10 || Math.abs(z) == 10;
                Block floor = (Math.abs(x) == 8 && Math.abs(z) == 8) ? Blocks.SEA_LANTERN
                        : border ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE;
                place(level, station.x + x, FLOOR, z, floor);
                if (border && station == ARENA) place(level, station.x + x, FLOOR + 1, z, Blocks.STONE_BRICK_WALL);
            }
        }
        int signX = station.x - 4;
        place(level, signX, FLOOR + 1, 5, Blocks.OAK_SIGN);
        if (level.getBlockEntity(new BlockPos(signX, FLOOR + 1, 5)) instanceof SignBlockEntity sign) {
            var text = sign.getFrontText().setMessage(0, Component.literal(station.name.toUpperCase(java.util.Locale.ROOT)))
                    .setMessage(1, Component.literal("/grizzleheim qa"))
                    .setMessage(2, Component.literal(switch (station.name) {
                        case "animation" -> "animate <clip>";
                        case "arena" -> "combat / reset";
                        case "movement" -> "hostile";
                        default -> "go <station>";
                    }));
            sign.setText(text, true);
        }
    }

    private static void place(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static int combat(ServerPlayer player) {
        visit(player, ARENA);
        BearGuard guard = spawnGuard(player.serverLevel(), ARENA, false);
        player.setGameMode(GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        if (!player.getInventory().contains(new ItemStack(Items.IRON_SWORD))) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.IRON_SWORD));
        }
        if (!player.getInventory().contains(new ItemStack(Items.SHIELD))) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.SHIELD));
        }
        if (!player.getInventory().contains(new ItemStack(Items.GOLDEN_APPLE))) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.GOLDEN_APPLE, 4));
        }
        guard.setTarget(player);
        return 1;
    }

    private static BearGuard spawnGuard(ServerLevel level, Station station, boolean passive) {
        clearStation(level, station, station.tag());
        BearGuard guard = ModEntities.BEAR_GUARD.get().create(level);
        if (guard == null) throw new IllegalStateException("Could not create Bear Guard");
        guard.moveTo(station.x + 0.5, FLOOR + 1, 0.5, 0, 0);
        guard.addTag(station.tag());
        guard.setPersistenceRequired();
        guard.restrictTo(new BlockPos(station.x, FLOOR + 1, 0), 7);
        guard.setNoAi(passive);
        guard.setInvulnerable(passive);
        level.addFreshEntity(guard);
        return guard;
    }

    private static void clearStation(ServerLevel level, Station station, String tag) {
        level.getEntities((Entity) null, station.bounds(), entity -> entity.getTags().contains(tag))
                .forEach(Entity::discard);
    }

    private static void visit(ServerPlayer player, Station station) {
        player.setGameMode(GameType.CREATIVE);
        player.teleportTo(player.serverLevel(), station.x + 0.5, FLOOR + 1, 7.5, 180, 0);
    }

    private static int feedback(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private record Station(String name, int x) {
        String tag() { return "qa_guard_" + name; }
        AABB bounds() { return new AABB(x - 11, FLOOR, -11, x + 12, FLOOR + 9, 12); }
    }
}
