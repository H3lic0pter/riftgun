package dev.riftgun.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.riftgun.adventure.structure.Industry;
import net.minecraft.client.model.monster.zombie.DrownedModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="riftgun", value=Dist.CLIENT)
public final class AcidDrownedRenderer extends DrownedRenderer {
    private static final Identifier SKIN=texture(""), RAGS=texture("_outer");

    private static Identifier texture(String suffix) {
        return Identifier.parse("riftgun:textures/entity/acid_drowned"+suffix+".png");
    }

    private AcidDrownedRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer->layer instanceof DrownedOuterLayer);
        var outer=new DrownedModel(context.bakeLayer(ModelLayers.DROWNED_OUTER_LAYER));
        addLayer(new RenderLayer<ZombieRenderState, DrownedModel>(this) {
            @Override public void submit(PoseStack pose, SubmitNodeCollector buffers, int light, ZombieRenderState state,
                                         float yaw, float pitch) {
                coloredCutoutModelCopyLayerRender(outer, RAGS, pose, buffers, light, state, -1, 1);
            }
        });
        addLayer(new EyesLayer<ZombieRenderState, DrownedModel>(this) {
            private final RenderType eyes=RenderTypes.eyes(texture("_eyes"));
            @Override public RenderType renderType() { return eyes; }
        });
    }

    @Override public Identifier getTextureLocation(ZombieRenderState entity) { return SKIN; }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Industry.DROWNED.get(),AcidDrownedRenderer::new);
    }
}
