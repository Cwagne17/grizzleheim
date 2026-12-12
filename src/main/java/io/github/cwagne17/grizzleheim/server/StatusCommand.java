package io.github.cwagne17.grizzleheim.server;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import io.github.cwagne17.grizzleheim.entity.ModEntities;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.ModList;

public final class StatusCommand {
    private StatusCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(Grizzleheim.MOD_ID)
                .then(Commands.literal("status").executes(context -> {
                    if (!ModList.get().isLoaded("geckolib")) {
                        context.getSource().sendFailure(Component.literal("GeckoLib is missing"));
                        return 0;
                    }
                    context.getSource().sendSuccess(
                            () -> Component.literal("Grizzleheim ready (GeckoLib loaded)"), false);
                    return 1;
                }))
                .then(Commands.literal("check_bear_guard").requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            var source = context.getSource();
                            var level = source.getLevel();
                            var guard = ModEntities.BEAR_GUARD.get().create(level);
                            if (guard == null) return 0;
                            var spawn = level.getSharedSpawnPos().above(2);
                            guard.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
                            guard.setNoAi(true);
                            try {
                                if (!level.addFreshEntity(guard) || guard.getMaxHealth() != 40
                                        || guard.getAttributeValue(Attributes.ATTACK_DAMAGE) != 6
                                        || guard.getBbWidth() != 1 || guard.getBbHeight() != 2.35F) {
                                    source.sendFailure(Component.literal("Bear Guard spawn or attributes failed"));
                                    return 0;
                                }
                                source.sendSuccess(() -> Component.literal("Bear Guard dedicated spawn verified"), false);
                                return 1;
                            } finally {
                                guard.discard();
                            }
                        })));
    }
}
