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
        addRenderLayer(new software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer<Folk>(this) {
            @Override protected net.minecraft.world.item.ItemStack getStackForBone(
                    software.bernie.geckolib.cache.object.GeoBone bone,Folk actor) {
                if(bone.getName().equals("right_hand") && !actor.getMainHandItem().isEmpty())
                    return actor.getMainHandItem();
                if(bone.getName().equals("left_arm") && !actor.getOffhandItem().isEmpty())
                    return actor.getOffhandItem();
                return null;
            }
            @Override protected net.minecraft.world.item.ItemDisplayContext getTransformTypeForStack(
                    software.bernie.geckolib.cache.object.GeoBone b,net.minecraft.world.item.ItemStack stack,Folk actor) {
                return net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }
            @Override protected void renderStackForBone(com.mojang.blaze3d.vertex.PoseStack pose,
                    software.bernie.geckolib.cache.object.GeoBone bone,net.minecraft.world.item.ItemStack stack,
                    Folk actor,net.minecraft.client.renderer.MultiBufferSource buffers,float partial,int light,int overlay) {
                pose.pushPose();
                if(bone.getName().equals("left_arm")) pose.translate(-.14,-.78,0);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
                super.renderStackForBone(pose,bone,stack,actor,buffers,partial,light,overlay);
                pose.popPose();
            }
        });
        shadowRadius=kind.width()*.55f;
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        ModEntities.FOLK.forEach((k,t)->event.registerEntityRenderer(t.get(),ctx->new FolkRenderer(ctx,k)));
        event.registerEntityRenderer(ModEntities.WISP.get(),ThrownItemRenderer::new);
    }
    private static final class Model extends GeoModel<Folk> {
        @Override public void setCustomAnimations(Folk actor,long id,
                software.bernie.geckolib.core.animation.AnimationState<Folk> state) {
            super.setCustomAnimations(actor,id,state);
            getBone("weapon").ifPresent(b->b.setHidden(!actor.getMainHandItem().isEmpty()));
            getBone("body").ifPresent(b->{
                float scale=actor.role()>0?1.18f:1;
                b.setScaleX(scale); b.setScaleY(scale); b.setScaleZ(scale);
            });
        }
        public ResourceLocation getModelResource(Folk f) {return new ResourceLocation("grizzleheim:geo/"+f.kind.geometry()+".geo.json");}
        public ResourceLocation getTextureResource(Folk f) {return new ResourceLocation("grizzleheim:textures/entity/"+f.kind.id()+".png");}
        public ResourceLocation getAnimationResource(Folk f) {return new ResourceLocation("grizzleheim:animations/"+f.kind.id()+".animation.json");}
    }
}
