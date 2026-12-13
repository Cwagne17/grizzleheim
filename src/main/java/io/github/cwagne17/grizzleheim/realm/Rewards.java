package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.entity.Council;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.*;

public final class Rewards {
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"grizzleheim");
    public static final Map<Chapter,Rewards> ALL=new EnumMap<>(Chapter.class);
    public static void register(IEventBus bus) {
        for(Chapter c:Chapter.values()) ALL.put(c,new Rewards(c));
        ITEMS.register(bus);
    }

    final Chapter chapter;
    final RegistryObject<Item> mark,seal,trophy;
    private Rewards(Chapter c) {
        chapter=c;
        mark=ITEMS.register(c.id()+"_mark",()->new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
        seal=ITEMS.register(c.id()+"_seal",()->new Item(new Item.Properties().rarity(Rarity.RARE)));
        trophy=ITEMS.register(c.id()+"_trophy",()->new Item(new Item.Properties().rarity(Rarity.EPIC)));
    }

    private ItemStack relic(boolean armor) {
        int tier=chapter.ordinal();
        Item item=armor?(tier>=4?Items.DIAMOND_CHESTPLATE:Items.IRON_CHESTPLATE):switch(chapter) {
            case SAVARSTAAD_PASS -> Items.IRON_AXE;
            case VIGRID_ROUGHLAND -> Items.IRON_PICKAXE;
            case MIRKHOLM_KEEP -> Items.IRON_SWORD;
            case NIDAVELLIR -> Items.DIAMOND_HOE;
            case RAVENSCAR -> Items.BOW;
            case WINTERTUSK -> Items.DIAMOND_SWORD;
        };
        var gear=new ItemStack(item);
        String[] names={"Wagonbreaker","Stonecaller","Oathkeeper","Rootweaver","Nightstring","Thawbringer"};
        gear.setHoverName(Component.literal(armor?chapter.title()+" Hauberk":names[tier]));
        gear.enchant(armor?Enchantments.ALL_DAMAGE_PROTECTION:item==Items.BOW?Enchantments.POWER_ARROWS:
                item instanceof DiggerItem && !(item instanceof AxeItem)?Enchantments.BLOCK_EFFICIENCY:Enchantments.SHARPNESS,1+tier/2);
        return gear;
    }

    void victory(ServerPlayer p) {
        var data=p.getPersistentData();
        String persisted=net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG;
        if(!data.contains(persisted)) data.put(persisted,new net.minecraft.nbt.CompoundTag());
        var flags=data.getCompound(persisted);
        String paid="grizzleheim.seal."+chapter.id();
        boolean first=!chapter.done(p,"victory") && !flags.getBoolean(paid);
        chapter.grant(p,"victory");
        if(!chapter.done(p,"victory")) return;
        flags.putBoolean(paid,true);
        var inventory=p.getInventory();
        if(first) inventory.placeItemBackInInventory(new ItemStack(seal.get()));
        inventory.placeItemBackInInventory(new ItemStack(mark.get(),2));
        inventory.placeItemBackInInventory(new ItemStack(Items.EMERALD,1+chapter.ordinal()));
        if(p.getRandom().nextFloat()<.2f) inventory.placeItemBackInInventory(relic(p.getRandom().nextBoolean()));
        var params=new LootParams.Builder(p.serverLevel()).withParameter(LootContextParams.ORIGIN,p.position())
                .withParameter(LootContextParams.THIS_ENTITY,p).create(LootContextParamSets.GIFT);
        var table=p.server.getLootData().getLootTable(new ResourceLocation("grizzleheim","champions/"+chapter.id()));
        for(var gift:table.getRandomItems(params)) inventory.placeItemBackInInventory(gift);
        p.sendSystemMessage(Component.literal("§6"+chapter.lair+" cleared • "+(first?"Seal earned. Return to Yrsa.":"Two marks earned.")));
    }
    public static Rewards offer(ServerPlayer p) {
        for(var c:Chapter.values()) {
            Rewards rewards=ALL.get(c);
            if(c.done(p,"victory") && p.getInventory().countItem(rewards.mark.get())>=4) return rewards;
        }
        return null;
    }
    public String label() { return chapter.title(); }
    public void trade(ServerPlayer p,boolean armor) {
        if(chapter.done(p,"victory") && Council.pay(p,mark.get(),4))
            p.getInventory().placeItemBackInInventory(relic(armor));
    }
}
