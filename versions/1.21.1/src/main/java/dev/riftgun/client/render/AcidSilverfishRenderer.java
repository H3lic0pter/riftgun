package dev.riftgun.client.render;

import dev.riftgun.adventure.structure.Industry;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Silverfish;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="riftgun", value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class AcidSilverfishRenderer extends SilverfishRenderer {
    private static final ResourceLocation SKIN=ResourceLocation.parse("riftgun:textures/entity/acid_silverfish.png");

    private AcidSilverfishRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new EyesLayer<Silverfish,SilverfishModel<Silverfish>>(this) {
            private final RenderType eyes=RenderType.eyes(ResourceLocation.parse("riftgun:textures/entity/acid_silverfish_eyes.png"));
            @Override public RenderType renderType() { return eyes; }
        });
    }

    @Override public ResourceLocation getTextureLocation(Silverfish entity) { return SKIN; }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Industry.FISH.get(),AcidSilverfishRenderer::new);
    }
}
