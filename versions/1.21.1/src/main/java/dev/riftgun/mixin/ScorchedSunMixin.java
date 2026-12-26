package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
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
        return level != null && level.dimension().equals(ScorchedWorld.KEY) ? radius * ScorchedWorld.SUN_SCALE : radius;
    }
}
