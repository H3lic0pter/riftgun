package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
abstract class ScorchedLightMixin {
    @Shadow private int skyDarken;

    @Inject(method = "updateSkyBrightness", at = @At("TAIL"))
    private void riftgun$light(CallbackInfo ci) {
        Level level = (Level) (Object) this;
        if (level.dimension().equals(ScorchedWorld.KEY)) skyDarken = 15 - SolarCycle.light(ScorchedWorld.time(level));
    }
}
