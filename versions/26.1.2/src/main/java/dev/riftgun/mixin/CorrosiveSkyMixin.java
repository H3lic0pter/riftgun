package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosiveSea;
import dev.riftgun.client.CorrosiveFog;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class CorrosiveSkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void riftgun$filterSky(ClientLevel level, float partialTick, Camera camera,
                                   SkyRenderState state, CallbackInfo ci) {
        if (CorrosiveFog.insideAcid(camera)) {
            state.skybox = DimensionType.Skybox.NONE;
        } else if (level.dimension().equals(CorrosiveSea.KEY)) {
            // Only the sun and moon use rainBrightness for alpha. Stars have their own value.
            state.rainBrightness = 0.0F;
            state.sunriseAndSunsetColor = 0;
        }
    }
}
