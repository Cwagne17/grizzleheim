package io.github.cwagne17.grizzleheim.server;

import io.github.cwagne17.grizzleheim.Grizzleheim;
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
                })));
    }
}
