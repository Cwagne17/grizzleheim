package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.Kind;
import io.github.cwagne17.grizzleheim.realm.RealmPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import java.util.*;

final class ReviewTour {
    private static final List<String> STEPS=new ArrayList<>(List.of("cast guard"));
    static {
        if(RealmPreview.MODE.equals("review")) {
            for(Kind k:Kind.values()) STEPS.add("cast view "+k.id());
            STEPS.addAll(List.of("cast town","cast check before","cast check hall","cast check chief",
                    "cast check square","cast check stalls","cast check shop","cast check road","cast check raid",
                    "cast check hall","cast check chief","cast check after","ftbquests open_book","cast guard"));
        }
    }
    private static int tick,index;
    private static boolean pause,hud;
    static void advance(Minecraft client) {
        if(index>=STEPS.size() || client.player==null || client.player.connection==null) return;
        String cmd=STEPS.get(index);
        boolean book=cmd.startsWith("ftb");
        if(client.screen!=null && !book) return;
        if(++tick==1 && index==0) {
            pause=client.options.pauseOnLostFocus;
            hud=client.options.hideGui;
            client.options.pauseOnLostFocus=false;
        }
        int duration=index==0?90:cmd.startsWith("cast view")?29:book?95:58;
        if(tick==(index==0?20:1)) {
            client.options.hideGui=cmd.startsWith("cast view") || cmd.equals("cast guard");
            client.player.connection.sendCommand(cmd);
        }
        if(tick==duration-4 && RealmPreview.MODE.equals("review")) {
            Screenshot.grab(client.gameDirectory,"rpg-"+index+"-"+cmd.replace(' ','-')+".png",
                    client.getMainRenderTarget(),message->{});
        }
        if(tick>=duration) {
            if(book && client.screen!=null) client.screen.onClose();
            tick=0;
            if(++index==STEPS.size()) {
                client.options.pauseOnLostFocus=pause;
                client.options.hideGui=hud;
            }
        }
    }
}
