package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.relic.NightSky;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class ScorchedLightMixin {
    @org.spongepowered.asm.mixin.Unique private static final net.minecraft.world.level.MoonPhase[] RIFTGUN_PHASES=net.minecraft.world.level.MoonPhase.values();

    @ModifyReturnValue(method = "addDefaultLayers", at = @At("RETURN"))
    private EnvironmentAttributeSystem.Builder riftgun$light(EnvironmentAttributeSystem.Builder builder, Level level) {
        if (!level.dimension().equals(ScorchedWorld.KEY)) return builder;
        return builder.addTimeBasedLayer(EnvironmentAttributes.MOON_PHASE,
                (base,tick) -> RIFTGUN_PHASES[SolarCycle.phase(ScorchedWorld.time(level))])
            .addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_LEVEL,
                (base, tick) -> (float) SolarCycle.light(ScorchedWorld.time(level)))
            // 1.21.1 Mob.isSunBurnTick used Level.isDay (skyDarken < 4), including forced eclipses.
            .addTimeBasedLayer(EnvironmentAttributes.MONSTERS_BURN,
                (base, tick) -> SolarCycle.light(ScorchedWorld.time(level)) >= 12)
            .addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (base, tick) -> 0)
            .addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (base, tick) -> 0f)
            .addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR,
                (base, tick) -> NightSky.visualColor(level, SolarCycle::color))
            // Replace the overworld timeline's blue moonlight and near-black night fog.
            .addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_COLOR,
                (base, tick) -> NightSky.visualColor(level, SolarCycle::skyLightColor))
            .addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR,
                (base, tick) -> NightSky.visualColor(level, SolarCycle::fogColor))
            .addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR,
                (base, tick) -> NightSky.visualLight(level));
    }
}
