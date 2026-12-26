package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class ScorchedLightMixin {
    @ModifyReturnValue(method = "addDefaultLayers", at = @At("RETURN"))
    private EnvironmentAttributeSystem.Builder riftgun$light(EnvironmentAttributeSystem.Builder builder, Level level) {
        if (!level.dimension().equals(ScorchedWorld.KEY)) return builder;
        return builder.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_LEVEL,
                (base, tick) -> (float) SolarCycle.light(level.getDefaultClockTime()))
            .addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (base, tick) -> 0f)
            .addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR,
                (base, tick) -> SolarCycle.color(level.getDefaultClockTime()))
            .addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR,
                (base, tick) -> SolarCycle.factor(level.getDefaultClockTime()));
    }
}
