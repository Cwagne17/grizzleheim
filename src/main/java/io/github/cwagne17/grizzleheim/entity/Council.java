package io.github.cwagne17.grizzleheim.entity;

import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.*;

public final class Council extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> TYPES=DeferredRegister.create(ForgeRegistries.MENU_TYPES,"grizzleheim");
    public static final RegistryObject<MenuType<Council>> TYPE=TYPES.register("council",
            ()->IForgeMenuType.create(Council::new));
    public static void register(IEventBus bus) { TYPES.register(bus); }

    public final int actor;
    public final Component speech;
    public final List<String> choices;

    private Council(int id,Inventory inv,FriendlyByteBuf data) {
        this(id,data.readVarInt(),data.readComponent(),data.readList(b->b.readUtf()));
    }

    private Council(int id,int actor,Component speech,List<String> choices) {
        super(TYPE.get(),id);
        this.actor=actor;
        this.speech=speech;
        this.choices=List.copyOf(choices);
    }

    public static void open(ServerPlayer p,Folk f) {
        var options=new ArrayList<String>();
        boolean merchant=f.kind==Kind.BEAR_MERCHANT;
        String key="town";
        if(f.kind==Kind.BEAR_CHIEFTAIN) {
            key=Stories.done(p,"return")?"pass":Stories.done(p,"raid")?"report":Stories.done(p,"market")?"warning":"audience";
            options.add(Stories.done(p,"raid")?"Report to Yrsa":"Ask about the east watch");
        } else if(merchant) {
            key=Stories.done(p,"square")?"warning":"shop";
            options.add("Ask about the missing cart");
            options.add("Buy three loaves · 1 emerald");
            if(!Stories.done(p,"timber")) options.add("Deliver four spruce logs");
        } else options.add("Ask for directions");
        Component text=Component.translatable("dialogue.grizzleheim."+key);
        NetworkHooks.openScreen(p,new SimpleMenuProvider((id,inv,player)->new Council(id,f.getId(),text,options),
                f.getDisplayName()),buf->{
            buf.writeVarInt(f.getId());
            buf.writeComponent(text);
            buf.writeCollection(options,(b,s)->b.writeUtf(s));
        });
    }

    @Override public boolean stillValid(Player p) {
        return p.level().getEntity(actor) instanceof Folk f && f.isAlive() && f.allegiance().friendly()
                && p.distanceToSqr(f)<36 && p.hasLineOfSight(f) && !p.isSpectator();
    }

    public static boolean pay(Player p,Item item,int count) {
        if(p.getInventory().countItem(item)<count) return false;
        return p.getInventory().clearOrCountMatchingItems(s->s.is(item),count,p.inventoryMenu.getCraftSlots())==count;
    }

    @Override public boolean clickMenuButton(Player player,int index) {
        if(!(player instanceof ServerPlayer p) || p.containerMenu!=this || !stillValid(p)
                || index<0 || index>=choices.size()) return false;
        Folk f=(Folk)p.level().getEntity(actor);
        p.closeContainer();
        if(index==0) Stories.talk(p,f);
        else if(index==1 && pay(p,Items.EMERALD,1)) {
            p.getInventory().placeItemBackInInventory(new ItemStack(Items.BREAD,3));
            p.sendSystemMessage(Component.translatable("dialogue.grizzleheim.trade"));
        } else if(index==2 && Stories.done(p,"arrival") && !Stories.done(p,"timber") && pay(p,Items.SPRUCE_LOG,4)) {
            Stories.grant(p,"timber");
            p.sendSystemMessage(Component.translatable("dialogue.grizzleheim.timber"));
        } else p.displayClientMessage(Component.literal("Check your supplies and journal."),true);
        return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int slot) { return ItemStack.EMPTY; }
}
