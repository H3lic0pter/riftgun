package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
abstract class ScorchedWeatherMixin {
    // Dimension weather can mirror the Overworld even in biomes without precipitation.
    // Thunder strength is also multiplied by this value.
    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float riftgun$drySky(float rain) {
        return ((Level) (Object) this).dimension().equals(ScorchedWorld.KEY) ? 0.0F : rain;
    }
}
