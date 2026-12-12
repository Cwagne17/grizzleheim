package io.github.cwagne17.grizzleheim.entity;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Grizzleheim.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Grizzleheim.MOD_ID);

    public static final RegistryObject<EntityType<BearGuard>> BEAR_GUARD = ENTITIES.register("bear_guard",
            () -> EntityType.Builder.of(BearGuard::new, MobCategory.CREATURE)
                    .sized(1.0F, 2.35F).clientTrackingRange(10).build("grizzleheim:bear_guard"));

    public static final RegistryObject<Item> BEAR_GUARD_SPAWN_EGG = ITEMS.register("bear_guard_spawn_egg",
            () -> new ForgeSpawnEggItem(BEAR_GUARD, 0x65442c, 0x35583f, new Item.Properties()));

    private ModEntities() {}

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(ModEntities::attributes);
        bus.addListener(ModEntities::creativeTab);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) event.accept(BEAR_GUARD_SPAWN_EGG.get());
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(BEAR_GUARD.get(), BearGuard.attributes().build());
    }
}
