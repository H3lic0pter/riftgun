package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.client.render.SolarRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class SolarRendererMixin {
    // 26 removed the entity argument from shouldRenderOffScreen. Select the variant at
    // lookup so the client level and the section compiler always agree on ownership.
    @ModifyReturnValue(method = "getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;",
        at = @At("RETURN"))
    private BlockEntityRenderer<?, ?> riftgun$beamRenderer(BlockEntityRenderer<?, ?> renderer, BlockEntity entity) {
        return renderer instanceof SolarRenderer && SolarRenderer.projectsBeam(entity.getBlockState())
            ? SolarRenderer.BEAMS : renderer;
    }
}
