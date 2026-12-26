package dev.riftgun.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.riftgun.RiftGun;
import dev.riftgun.network.BuildBoundsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = RiftGun.MOD_ID, value = Dist.CLIENT)
public final class BuildBoundsRenderer {
    private static BuildBoundsPayload bounds;

    public static void accept(BuildBoundsPayload packet) {
        bounds=packet.visible() ? packet : null;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { bounds=null; }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (bounds==null || event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc=Minecraft.getInstance();
        if (mc.level==null || mc.player==null || !mc.player.isCreative() ||
                !mc.level.dimension().location().toString().equals(bounds.dimension())) return;
        var box=AABB.encapsulatingFullBlocks(bounds.min(),bounds.max()).inflate(0.002);
        var eye=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        var lines=PortalRenderTypes.previewLines();
        var model=RenderSystem.getModelViewStack();
        model.pushMatrix().mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            LevelRenderer.renderLineBox(event.getPoseStack(),buffers.getBuffer(lines),
                box.move(-eye.x,-eye.y,-eye.z),0.25F,1F,0.75F,1F);
            buffers.endBatch(lines);
        } finally {
            model.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private BuildBoundsRenderer() {}
}
