package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LevelRenderer.class)
abstract class ScorchedSunMixin {
    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 30.0F), require = 1, allow = 1)
    private float riftgun$sunRadius(float radius) {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(ScorchedWorld.KEY) ? radius * ScorchedWorld.SUN_SCALE : radius;
    }
}
