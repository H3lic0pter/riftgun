package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.relic.NightSky;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LevelRenderer.class)
abstract class ScorchedSunMixin {
    @ModifyExpressionValue(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float riftgun$angle(float original) {
        return NightSky.skyAngle(Minecraft.getInstance().level,original);
    }

    @ModifyExpressionValue(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private int riftgun$eclipse(int original) {
        return NightSky.covered(Minecraft.getInstance().level)?4:original;
    }

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 20.0F), require = 1, allow = 1)
    private float riftgun$secondSunRadius(float radius) {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(ScorchedWorld.KEY) ? ScorchedWorld.SECONDARY_RADIUS : radius;
    }

    @ModifyExpressionValue(method = "renderSky", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;MOON_LOCATION:Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation riftgun$secondSun(ResourceLocation moon) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().equals(ScorchedWorld.KEY)) return moon;
        // Additive moon blending would make the occulting disc transparent.
        RenderSystem.defaultBlendFunc();
        return ResourceLocation.parse("riftgun:textures/environment/second_sun.png");
    }

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 30.0F), require = 1, allow = 1)
    private float riftgun$sunRadius(float radius) {
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != ScorchedWorld.KEY) return radius;
        // The oversized primary would otherwise remain visible below the horizon through the first minutes.
        float visibility = NightSky.covered(level) ? 1 - NightSky.transition(level) : 1;
        return radius * ScorchedWorld.SUN_SCALE * visibility;
    }
}
