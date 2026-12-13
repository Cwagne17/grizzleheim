package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.entity.*;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;
import static io.github.cwagne17.grizzleheim.entity.Kind.*;

public enum Chapter {
    SAVARSTAAD_PASS(-4096,0,328,105,.86,"Bloodtusk Encampment","Skarn the Warlord",BOAR_BERSERKER,
            BOAR_BARBARIAN,FOREST_SPIDER,BEAR_CIVILIAN,"Runa • Pathfinder",SPRUCE_LOG,RED_WOOL,
            "The torn canvas bears our mark. Follow the cart ruts north. A sentry carries the missing manifest."),
    VIGRID_ROUGHLAND(0,-4096,370,117,.24,"Stonefang Stronghold","Korr Stonejaw",GRENDEL_BRUTE,
            GRENDEL_RUFFIAN,BOAR_BERSERKER,BEAR_MERCHANT,"Hedin • Mason",STONE_BRICKS,TUFF,
            "Stonefang sealed the mountain road. Find the foreman beyond our houses and take the bridge plans."),
    MIRKHOLM_KEEP(0,4096,350,112,.6,"Fanghold Citadel","Captain Veyr",WOLF_WARRIOR,
            WOLF_HUNTER,WOLF_WARRIOR,WOLF_CIVILIAN,"Siv • Quartermaster",STONE_BRICKS,BLUE_WOOL,
            "The blue standard is ours. The orders beneath it are forged. Recover the captain’s cipher from a deserter."),
    NIDAVELLIR(-4096,4096,302,93,.35,"Forgotten Sanctuary","Orun the Rootbound",ANCIENT_TREANT,
            CAVE_SPIDER,FOREST_TREANT,RAVEN_ELDER,"Torv • Keeper",DEEPSLATE_BRICKS,MOSS_BLOCK,
            "Orun guards the spring, bound by a broken oath. Clear the web and touch the copper shrine in the west gallery before freeing him."),
    RAVENSCAR(-4096,-4096,318,154,.27,"Obsidian Spire","Vaela of the Eclipse",RAVEN_SORCERER,
            RAVEN_SORCERER,WOLF_HUNTER,RAVEN_ELDER,"Edda • Star reader",POLISHED_BLACKSTONE_BRICKS,AMETHYST_BLOCK,
            "The stolen spring feeds a ritual above the gorge. Silence a channeler to find the path across the crystal bridge."),
    WINTERTUSK(4096,-4096,408,128,.45,"Frozen Throne","Hrim the Last Champion",POLAR_WARRIOR,
            POLAR_WARRIOR,GRENDEL_BRUTE,POLAR_WARRIOR,"Kari • Envoy",PACKED_ICE,BLUE_ICE,
            "Hrim froze the spring to stop the eclipse. Break his vigil. Take the frost guard’s challenge and cross the ice.");

    final Regions region;
    public final String lair,boss,guide,clue;
    public final Kind champion,sentry,flank,friend;
    final Block wall,trim;
    Chapter(int x,int z,int radius,int y,double density,String lair,String boss,Kind champion,
            Kind sentry,Kind flank,Kind friend,String guide,Block wall,Block trim,String clue) {
        region=new Regions(id(),x,z,radius,y,density,"northguard");
        this.lair=lair; this.boss=boss; this.champion=champion; this.sentry=sentry; this.flank=flank;
        this.friend=friend; this.guide=guide; this.wall=wall; this.trim=trim; this.clue=clue;
    }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String title() { return switch(this) {
        case SAVARSTAAD_PASS -> "Savarstaad Pass";
        case VIGRID_ROUGHLAND -> "Vigrid Roughland";
        case MIRKHOLM_KEEP -> "Mirkholm Keep";
        case NIDAVELLIR -> "Nidavellir";
        case RAVENSCAR -> "Ravenscar";
        case WINTERTUSK -> "Wintertusk";
    }; }
    public static Chapter at(int x,int z) {
        for(var c:values()) if(Math.abs(x-c.region.x())<640 && Math.abs(z-c.region.z())<640) return c;
        return null;
    }
    public BlockPos pos(int u,int v) { return new BlockPos(region.x()+u,region.floor()+1,region.z()+v); }
    public BlockPos pad() {
        int i=ordinal();
        return new BlockPos(56+(i%3-1)*9,112,-30+(i<3?-1:1)*(i%3==1?10:5));
    }
    public boolean done(ServerPlayer p,String step) { return Stories.done(p,id()+"/"+step); }
    public void grant(ServerPlayer p,String step) { Stories.grant(p,id()+"/"+step); }
    public boolean unlocked(ServerPlayer p) {
        return ordinal()==0 ? Stories.done(p,"return") : values()[ordinal()-1].done(p,"report");
    }
}
