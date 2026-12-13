package io.github.cwagne17.grizzleheim.entity;

import java.util.Locale;
import static io.github.cwagne17.grizzleheim.entity.Kind.Faction.*;
import static io.github.cwagne17.grizzleheim.entity.Kind.Style.*;

public enum Kind {
    BEAR_CIVILIAN(TOWN,PEACE,26,0,.24,1),
    BEAR_MERCHANT(TOWN,PEACE,28,0,.22,1),
    BEAR_CHIEFTAIN(TOWN,AXE,56,8,.26,1.1),
    POLAR_WARRIOR(TOWN,AXE,44,7,.26,1.05),
    BOAR_BARBARIAN(RAIDER,BLADE,24,4,.25,1),
    BOAR_BERSERKER(RAIDER,RUSH,32,5,.32,1.04),
    WOLF_CIVILIAN(PACK,PEACE,22,0,.26,1.04),
    WOLF_WARRIOR(OUTCAST,BLADE,32,5,.29,1.10),
    WOLF_HUNTER(OUTCAST,BOW,26,4,.29,1.07),
    RAVEN_ELDER(TOWN,PEACE,26,0,.22,.9),
    RAVEN_SORCERER(OUTCAST,SPELL,32,6,.26,.95),
    GRENDEL_RUFFIAN(RAIDER,SLAM,44,8,.22,.99),
    GRENDEL_BRUTE(RAIDER,SLAM,64,11,.20,1.16),
    FOREST_TREANT(WILD,ROOT,48,7,.19,1),
    ANCIENT_TREANT(WILD,ROOT,84,11,.17,1.35),
    FOREST_SPIDER(BROOD,BITE,16,3,.31,.85),
    CAVE_SPIDER(BROOD,BITE,14,3,.33,.66);

    public enum Faction {
        TOWN, PACK, WILD, RAIDER, OUTCAST, BROOD;
        public boolean hostile() { return this==RAIDER || this==OUTCAST || this==BROOD; }
        public boolean friendly() { return this==TOWN || this==PACK; }
        public boolean allied(Faction other) { return this==other || friendly() && other.friendly(); }
    }

    public enum Style {
        PEACE(0,0,0), AXE(12,36,3), BLADE(12,35,3), RUSH(7,21,2.9),
        BOW(15,44,14), SPELL(15,52,15), SLAM(18,48,3.2), ROOT(18,56,4), BITE(7,26,2.1);
        public final int impact,cooldown;
        public final double reach;
        Style(int impact,int cooldown,double reach) {
            this.impact=impact;
            this.cooldown=cooldown;
            this.reach=reach;
        }
    }

    public final Faction faction;
    public final Style style;
    public final double health,damage,speed;
    public final float scale;
    Kind(Faction faction,Style style,double health,double damage,double speed,double scale) {
        this.faction=faction;
        this.style=style;
        this.health=health;
        this.damage=damage;
        this.speed=speed;
        this.scale=(float)scale;
    }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String geometry() { return this==CAVE_SPIDER ? FOREST_SPIDER.id() : id(); }
    public float width() { return (style==BITE ? 1.7f : 1f)*scale; }
    public float height() { return (style==BITE ? .98f : style==ROOT ? 2.7f : 2.25f)*scale; }
}
