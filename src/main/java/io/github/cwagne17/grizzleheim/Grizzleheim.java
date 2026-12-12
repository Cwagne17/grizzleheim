package io.github.cwagne17.grizzleheim;

import io.github.cwagne17.grizzleheim.server.StatusCommand;
import io.github.cwagne17.grizzleheim.entity.ModEntities;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;
import io.github.cwagne17.grizzleheim.qa.QaWorld;
import net.minecraftforge.fml.common.Mod;

@Mod(Grizzleheim.MOD_ID)
public final class Grizzleheim {
    public static final String MOD_ID = "grizzleheim";

    public Grizzleheim() {
        io.github.cwagne17.grizzleheim.realm.HighlandGenerator.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModEntities.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(StatusCommand::register);
        MinecraftForge.EVENT_BUS.addListener(QaWorld::register);
        MinecraftForge.EVENT_BUS.addListener(QaWorld::onLogin);
    }
}
