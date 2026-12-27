package dev.riftgun.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.riftgun.adventure.structure.Industry;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="riftgun", value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class AcidDrownedRenderer extends DrownedRenderer {
    private static final ResourceLocation SKIN=texture(""), RAGS=texture("_outer");

    private static ResourceLocation texture(String suffix) {
        return ResourceLocation.parse("riftgun:textures/entity/acid_drowned"+suffix+".png");
    }

    private AcidDrownedRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer->layer instanceof DrownedOuterLayer<?>);
        var outer=new DrownedModel<Drowned>(context.bakeLayer(ModelLayers.DROWNED_OUTER_LAYER));
        addLayer(new RenderLayer<Drowned,DrownedModel<Drowned>>(this) {
            @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Drowned entity,
                    float swing,float amount,float partial,float age,float yaw,float pitch) {
                coloredCutoutModelCopyLayerRender(getParentModel(),outer,RAGS,pose,buffers,light,
                    entity,swing,amount,age,yaw,pitch,partial,-1);
            }
        });
        addLayer(new EyesLayer<Drowned,DrownedModel<Drowned>>(this) {
            private final RenderType eyes=RenderType.eyes(texture("_eyes"));
            @Override public RenderType renderType() { return eyes; }
        });
    }

    @Override public ResourceLocation getTextureLocation(Zombie entity) { return SKIN; }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Industry.DROWNED.get(),AcidDrownedRenderer::new);
    }
}
