package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.Kind;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import java.util.*;

final class ReviewTour {
    private static final List<String> STEPS=new ArrayList<>(List.of("cast guard"));
    private static final boolean AUDIT=RealmPreview.MODE.equals("audit");
    static {
        if(AUDIT) {
            STEPS.addAll(List.of("cast town","cast check before","cast check hall","cast check portrait",
                    "cast check stalls","cast check merchant"));
            for(int i=1;i<=6;i++) STEPS.add("ftbquests open_book 5"+i+"10000000000000");
            STEPS.add("highlands gateway");
        }
        if(RealmPreview.MODE.equals("review")) {
            for(Kind k:Kind.values()) STEPS.add("cast view "+k.id());
            STEPS.addAll(List.of("cast town","cast check before","cast check hall","cast check chief",
                    "cast check square","cast check stalls","cast check shop","cast check road","cast check raid",
                    "cast check hall","cast check chief","cast check stalls","cast check timber","cast check lookout",
                    "cast check after","ftbquests open_book","cast guard"));
            for(Kind k:Kind.values()) if(k.style!=Kind.Style.PEACE) {
                STEPS.add("cast view "+k.id());
                STEPS.add("cast pose "+k.id());
            }
            for(int i=0;i<6;i++) {
                for(String action:List.of("cross","sky","cart","village","talk","camp","fight","cache","gate",
                        "shrine","altar","hall","win","back","home","report"))
                    if(i==3 || !action.equals("shrine") && !action.equals("altar"))
                        STEPS.add(action.equals("home")?"cast check hall":"cast check "+i+"_"+action);
            }
            STEPS.add("cast guard");
        }
    }
    private static int tick,index;
    private static boolean pause,hud;
    static void advance(Minecraft client) {
        if(index>=STEPS.size() || client.player==null || client.player.connection==null) return;
        String cmd=STEPS.get(index);
        boolean book=cmd.startsWith("ftb");
        boolean dialogue=cmd.endsWith("portrait") || cmd.endsWith("merchant");
        if(client.screen!=null && !book && !dialogue) return;
        if(++tick==1 && index==0) {
            pause=client.options.pauseOnLostFocus;
            hud=client.options.hideGui;
            client.options.pauseOnLostFocus=false;
        }
        int duration=index==0?90:cmd.startsWith("cast view")?29:book?95:58;
        if(cmd.matches("cast check [0-5]_.*")) duration=cmd.endsWith("cross")?75:36;
        if(cmd.startsWith("cast pose")) {
            var k=Kind.valueOf(cmd.substring(10).toUpperCase(Locale.ROOT));
            duration=k.style.impact+4;
        }
        if(tick==(index==0?20:1)) {
            client.options.hideGui=cmd.startsWith("cast view") || cmd.startsWith("cast pose") || cmd.equals("cast guard");
            client.player.connection.sendCommand(cmd);
        }
        if(tick==duration-4 && (AUDIT || RealmPreview.MODE.equals("review"))) {
            Screenshot.grab(client.gameDirectory,"rpg-"+(index+(AUDIT?200:0))+"-"+cmd.replace(' ','-')+".png",
                    client.getMainRenderTarget(),message->{});
        }
        if(tick>=duration) {
            if((book || dialogue) && client.screen!=null) client.screen.onClose();
            tick=0;
            if(++index==STEPS.size()) {
                client.options.pauseOnLostFocus=pause;
                client.options.hideGui=hud;
            }
        }
    }
}
