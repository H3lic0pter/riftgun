package dev.riftgun.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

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
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
