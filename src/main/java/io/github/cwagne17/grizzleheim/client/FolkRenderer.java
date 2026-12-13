package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.entity.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid="grizzleheim",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FolkRenderer extends GeoEntityRenderer<Folk> {
    private FolkRenderer(EntityRendererProvider.Context context,Kind kind) {
        super(context,new Model());
        withScale(kind.scale);
        shadowRadius=kind.width()*.55f;
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        ModEntities.FOLK.forEach((k,t)->event.registerEntityRenderer(t.get(),ctx->new FolkRenderer(ctx,k)));
        event.registerEntityRenderer(ModEntities.WISP.get(),ThrownItemRenderer::new);
    }
    private static final class Model extends GeoModel<Folk> {
        public ResourceLocation getModelResource(Folk f) {return new ResourceLocation("grizzleheim:geo/"+f.kind.geometry()+".geo.json");}
        public ResourceLocation getTextureResource(Folk f) {return new ResourceLocation("grizzleheim:textures/entity/"+f.kind.id()+".png");}
        public ResourceLocation getAnimationResource(Folk f) {return new ResourceLocation("grizzleheim:animations/"+f.kind.id()+".animation.json");}
    }
}
