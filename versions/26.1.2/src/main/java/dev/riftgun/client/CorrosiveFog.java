package dev.riftgun.client;

import dev.riftgun.RiftGun;
import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.CorrosiveSea;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = RiftGun.MOD_ID, value = Dist.CLIENT)
public final class CorrosiveFog {
    private CorrosiveFog() {}

    public static boolean insideAcid(Camera camera) {
        return cameraFluid(camera).getFluidType() == AcidContent.TYPE.get();
    }

    private static FluidState cameraFluid(Camera camera) {
        var level = camera.entity().level();
        var pos = camera.blockPosition();
        var fluid = level.getFluidState(pos);
        if (fluid.isEmpty() || camera.position().y < pos.getY() + fluid.getHeight(level, pos)) return fluid;
        return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();
    }

    @SubscribeEvent
    public static void renderFog(ViewportEvent.RenderFog event) {
        var camera = event.getCamera();
        if (!(event.getEnvironment() instanceof AtmosphericFogEnvironment)
                || !camera.entity().level().dimension().equals(CorrosiveSea.KEY)) return;

        // NeoForge runs fluid extensions before this event. Modded fluids can still
        // report an atmospheric environment, so leave submerged cameras alone.
        if (!cameraFluid(camera).isEmpty()) return;
        var fog = event.getFogData();
        fog.environmentalStart = fog.renderDistanceEnd * 0.5F;
        fog.environmentalEnd = fog.renderDistanceEnd;
    }
}
