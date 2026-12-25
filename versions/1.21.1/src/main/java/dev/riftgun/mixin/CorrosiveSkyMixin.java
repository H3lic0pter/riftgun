package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosiveSea;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
abstract class CorrosiveSkyMixin {
    @Shadow private ClientLevel level;

    // 1.21.1 shares a shader color for both celestial discs, then sets one for stars.
    @ModifyArg(method = "renderSky", index = 3, at = @At(value = "INVOKE", ordinal = 2,
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V", remap = false))
    private float riftgun$discAlpha(float alpha) {
        return level.dimension().equals(CorrosiveSea.KEY) ? 0.0F : alpha;
    }

    @ModifyArgs(method = "renderSky", at = @At(value = "INVOKE", ordinal = 3,
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V", remap = false))
    private void riftgun$starTint(Args args) {
        if (level.dimension().equals(CorrosiveSea.KEY)) args.setAll(0.14F, 0.32F, 0.18F, 0.22F);
    }
}
