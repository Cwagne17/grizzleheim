package io.github.cwagne17.grizzleheim;

import io.github.cwagne17.grizzleheim.server.StatusCommand;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(Grizzleheim.MOD_ID)
public final class Grizzleheim {
    public static final String MOD_ID = "grizzleheim";

    public Grizzleheim() {
        MinecraftForge.EVENT_BUS.addListener(StatusCommand::register);
    }
}
