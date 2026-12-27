package dev.riftgun.client.render;

import dev.riftgun.adventure.structure.Industry;
import net.minecraft.client.model.monster.silverfish.SilverfishModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="riftgun", value=Dist.CLIENT)
public final class AcidSilverfishRenderer extends SilverfishRenderer {
    private static final Identifier SKIN=Identifier.parse("riftgun:textures/entity/acid_silverfish.png");

    private AcidSilverfishRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new RenderLayer<LivingEntityRenderState, SilverfishModel>(this) {
            private final RenderType eyes=RenderTypes.eyes(Identifier.parse("riftgun:textures/entity/acid_silverfish_eyes.png"));
            @Override public void submit(PoseStack pose, SubmitNodeCollector collector, int light,
                                         LivingEntityRenderState state, float yaw, float pitch) {
                collector.order(1).submitModel(getParentModel(), state, pose, eyes, light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, state.outlineColor, null);
            }
        });
    }

    @Override public Identifier getTextureLocation(LivingEntityRenderState entity) { return SKIN; }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Industry.FISH.get(),AcidSilverfishRenderer::new);
    }
}
