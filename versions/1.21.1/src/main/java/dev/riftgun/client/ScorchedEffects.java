package dev.riftgun.client;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.relic.NightSky;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** ScorchedSkyColorMixin drives the lightmap. Applying the sea's twilight correction
 * here would erase most of the daylight-to-eclipse contrast. */
final class ScorchedEffects extends DimensionSpecialEffects {
    ScorchedEffects() {
        super(Float.NaN, false, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        var level = Minecraft.getInstance().level;
        if (level == null || !SolarCycle.eclipse(ScorchedWorld.time(level))) return color;
        return color.lerp(Vec3.fromRGB24(0x132141), NightSky.transition(level));
    }

    @Override
    public float[] getSunriseColor(float time, float partialTick) {
        return null;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
