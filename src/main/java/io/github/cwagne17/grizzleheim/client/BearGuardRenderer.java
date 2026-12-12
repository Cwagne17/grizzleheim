package io.github.cwagne17.grizzleheim.client;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import io.github.cwagne17.grizzleheim.entity.BearGuard;
import io.github.cwagne17.grizzleheim.entity.ModEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = Grizzleheim.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BearGuardRenderer extends GeoEntityRenderer<BearGuard> {
    public BearGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.6F;
    }

    @Override
    protected float getDeathMaxRotation(BearGuard entity) {
        return 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BEAR_GUARD.get(), BearGuardRenderer::new);
    }

    private static final class Model extends GeoModel<BearGuard> {
        @Override public ResourceLocation getModelResource(BearGuard entity) {
            return new ResourceLocation(Grizzleheim.MOD_ID, "geo/bear_guard.geo.json");
        }

        @Override public ResourceLocation getTextureResource(BearGuard entity) {
            return new ResourceLocation(Grizzleheim.MOD_ID, "textures/entity/bear_guard.png");
        }

        @Override public ResourceLocation getAnimationResource(BearGuard entity) {
            return new ResourceLocation(Grizzleheim.MOD_ID, "animations/bear_guard.animation.json");
        }
    }
}
