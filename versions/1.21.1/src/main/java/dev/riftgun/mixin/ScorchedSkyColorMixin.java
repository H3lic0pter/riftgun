package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
abstract class ScorchedSkyColorMixin {
    // Vanilla draws stars after the lunar quad, which would put them on top of the eclipse.
    @ModifyReturnValue(method = "getStarBrightness", at = @At("RETURN"))
    private float riftgun$stars(float original) {
        return ((ClientLevel) (Object) this).dimension().equals(ScorchedWorld.KEY) ? 0f : original;
    }

    @ModifyReturnValue(method = "getSkyDarken(F)F", at = @At("RETURN"))
    private float riftgun$factor(float original) {
        ClientLevel level = (ClientLevel) (Object) this;
        return level.dimension().equals(ScorchedWorld.KEY) ? SolarCycle.factor(level.getDayTime()) : original;
    }

    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 riftgun$color(Vec3 original) {
        ClientLevel level = (ClientLevel) (Object) this;
        return level.dimension().equals(ScorchedWorld.KEY) ? Vec3.fromRGB24(SolarCycle.color(level.getDayTime())) : original;
    }
}
