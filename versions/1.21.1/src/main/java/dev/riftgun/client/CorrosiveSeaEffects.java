package dev.riftgun.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class CorrosiveSeaEffects extends DimensionSpecialEffects {
    CorrosiveSeaEffects() {
        super(Float.NaN, false, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public float[] getSunriseColor(float time, float partialTick) {
        // Keep the twilight sky neutral even during the vanilla sunset window.
        return null;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken,
                                     float blockLightRedFlicker, float skyLight, int pixelX, int pixelY,
                                     Vector3f colors) {
        // Shader packs use the full sky channel. Keep vanilla close to the old twilight
        // by attenuating only the added sky contribution, leaving ambient and block light intact.
        if (pixelY == 0) return;
        float ambient = level.dimensionType().ambientLight() * (skyDarken * 0.95F + 0.05F);
        float reduction = Math.max(0.0F, skyLight - ambient) * 0.95F;
        // Match the red/green tint in LightTexture.updateLightTexture.
        float tinted = reduction * (skyDarken * 0.65F + 0.35F);
        colors.sub(tinted, tinted, reduction);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
