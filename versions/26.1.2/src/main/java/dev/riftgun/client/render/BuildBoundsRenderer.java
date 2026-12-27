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

    @SubscribeEvent public static void render(RenderLevelStageEvent.AfterLevel event) {
        if (bounds==null) return;
        Minecraft mc=Minecraft.getInstance();
        if (mc.level==null || mc.player==null || !mc.player.isCreative() ||
                !mc.level.dimension().identifier().toString().equals(bounds.dimension())) return;
        var box=AABB.encapsulatingFullBlocks(bounds.min(),bounds.max()).inflate(0.002);
        var eye=event.getLevelRenderState().cameraRenderState.pos;
        var buffers=mc.renderBuffers().bufferSource();
        var lines=PortalRenderTypes.previewLines();
        var model=RenderSystem.getModelViewStack();
        model.pushMatrix().mul(event.getModelViewMatrix());
        try {
            net.minecraft.client.renderer.ShapeRenderer.renderShape(event.getPoseStack(), buffers.getBuffer(lines),
                net.minecraft.world.phys.shapes.Shapes.create(box), -eye.x, -eye.y, -eye.z, 0xFF40FFBF, 2F);
            buffers.endBatch(lines);
        } finally {
            model.popMatrix();
        }
    }

    private BuildBoundsRenderer() {}
}
