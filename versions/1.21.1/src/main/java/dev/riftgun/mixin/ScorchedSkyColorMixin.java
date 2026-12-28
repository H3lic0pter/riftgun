package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.riftgun.scorched.relic.NightSky;
import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
abstract class ScorchedSkyColorMixin {
    @ModifyExpressionValue(method={"getSkyColor","getSkyDarken(F)F","getCloudColor","getStarBrightness"},
        at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float riftgun$visualAngle(float original) {
        return NightSky.skyAngle((ClientLevel)(Object)this,original);
    }

    // Vanilla draws stars after the lunar quad, which would put them on top of the eclipse.
    @ModifyReturnValue(method = "getStarBrightness", at = @At("RETURN"))
    private float riftgun$stars(float original) {
        return ((ClientLevel) (Object) this).dimension().equals(ScorchedWorld.KEY) ? 0f : original;
    }

    @ModifyReturnValue(method = "getSkyDarken(F)F", at = @At("RETURN"))
    private float riftgun$factor(float original) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (level.dimension()!=ScorchedWorld.KEY) return original;
        return net.minecraft.util.Mth.lerp(NightSky.transition(level),SolarCycle.factor(NightSky.priorTime(level)),
            SolarCycle.factor(ScorchedWorld.time(level)));
    }

    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 riftgun$color(Vec3 original) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (level.dimension()!=ScorchedWorld.KEY) return original;
        return Vec3.fromRGB24(SolarCycle.color(NightSky.priorTime(level))).lerp(
            Vec3.fromRGB24(SolarCycle.color(ScorchedWorld.time(level))),NightSky.transition(level));
    }
}
